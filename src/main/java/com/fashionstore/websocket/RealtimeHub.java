package com.fashionstore.websocket;

import com.fashionstore.model.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.AsyncContext;
import jakarta.websocket.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Manages active WebSocket and SSE client connections, channel subscriptions,
 * live visitor/product-viewer presence, and event fan-out from {@link RealtimeEventService}.
 */
public final class RealtimeHub {

    private static final Logger log = LoggerFactory.getLogger(RealtimeHub.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RealtimeEventService eventService;
    private final Map<String, ClientConnection> clients = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> channelSubscribers = new ConcurrentHashMap<>();

    public RealtimeHub(RealtimeEventService eventService) {
        this.eventService = eventService;
        this.eventService.subscribe(this::onEvent);
    }

    public void registerWebSocket(Session wsSession, User user, String httpSessionId) {
        String id = "ws:" + wsSession.getId();
        ClientConnection conn = new ClientConnection(id, wsSession, null, user, httpSessionId);
        clients.put(id, conn);
        subscribeClient(id, "global");
        if (user != null) {
            subscribeClient(id, "user:" + user.getUserId());
            if (user.isAdmin()) {
                subscribeClient(id, "admin");
            }
        }
        broadcastVisitorCount();
    }

    public String registerSse(AsyncContext asyncContext, User user, String httpSessionId, Set<String> initialChannels) {
        String id = "sse:" + System.nanoTime() + ":" + Math.abs(asyncContext.hashCode());
        ClientConnection conn = new ClientConnection(id, null, asyncContext, user, httpSessionId);
        clients.put(id, conn);
        subscribeClient(id, "global");
        if (user != null) {
            subscribeClient(id, "user:" + user.getUserId());
            if (user.isAdmin()) {
                subscribeClient(id, "admin");
            }
        }
        if (initialChannels != null) {
            for (String ch : initialChannels) {
                subscribeClient(id, ch);
            }
        }
        broadcastVisitorCount();
        return id;
    }

    public void unregister(String clientId) {
        ClientConnection removed = clients.remove(clientId);
        if (removed == null) {
            return;
        }
        Set<Integer> affectedProducts = ConcurrentHashMap.newKeySet();
        for (String channel : removed.channels) {
            Set<String> subs = channelSubscribers.get(channel);
            if (subs != null) {
                subs.remove(clientId);
                if (subs.isEmpty()) {
                    channelSubscribers.remove(channel);
                }
            }
            if (channel.startsWith("product:")) {
                parseTrailingInt(channel.substring("product:".length())).ifPresent(affectedProducts::add);
            }
        }
        for (Integer pid : affectedProducts) {
            broadcastProductPresence(pid);
        }
        broadcastVisitorCount();
    }

    public void subscribeClient(String clientId, String channel) {
        ClientConnection conn = clients.get(clientId);
        if (conn == null || channel == null || channel.isBlank()) {
            return;
        }
        if (!isChannelPermitted(conn, channel)) {
            return;
        }
        conn.channels.add(channel);
        channelSubscribers.computeIfAbsent(channel, k -> new CopyOnWriteArraySet<>()).add(clientId);
        if (channel.startsWith("product:")) {
            parseTrailingInt(channel.substring("product:".length())).ifPresent(this::broadcastProductPresence);
        }
    }

    public void unsubscribeClient(String clientId, String channel) {
        ClientConnection conn = clients.get(clientId);
        if (conn == null || channel == null) {
            return;
        }
        conn.channels.remove(channel);
        Set<String> subs = channelSubscribers.get(channel);
        if (subs != null) {
            subs.remove(clientId);
        }
        if (channel.startsWith("product:")) {
            parseTrailingInt(channel.substring("product:".length())).ifPresent(this::broadcastProductPresence);
        }
    }

    public int getActiveVisitorCount() {
        return Math.max(clients.size(), 0);
    }

    public int getProductViewerCount(int productId) {
        Set<String> subs = channelSubscribers.get("product:" + productId);
        return subs != null ? subs.size() : 0;
    }

    public User getClientUser(String clientId) {
        ClientConnection conn = clients.get(clientId);
        return conn != null ? conn.user : null;
    }

    public String getClientHttpSessionId(String clientId) {
        ClientConnection conn = clients.get(clientId);
        return conn != null ? conn.httpSessionId : null;
    }

    public void sendDirect(Session wsSession, Object payload) {
        if (wsSession == null || !wsSession.isOpen()) {
            return;
        }
        try {
            String json = MAPPER.writeValueAsString(payload);
            synchronized (wsSession) {
                if (wsSession.isOpen()) {
                    wsSession.getBasicRemote().sendText(json);
                }
            }
        } catch (IOException ex) {
            log.debug("Failed sending WebSocket frame", ex);
        }
    }

    private void onEvent(RealtimeEvent event) {
        Set<String> targets = channelSubscribers.get(event.channel());
        if (targets == null || targets.isEmpty()) {
            return;
        }
        String json;
        try {
            json = MAPPER.writeValueAsString(event);
        } catch (Exception ex) {
            log.error("Failed serializing RealtimeEvent type={}", event.type(), ex);
            return;
        }

        for (String clientId : targets) {
            ClientConnection conn = clients.get(clientId);
            if (conn == null) {
                continue;
            }
            if (conn.wsSession != null) {
                deliverWebSocket(conn, json);
            } else if (conn.sseContext != null) {
                deliverSse(conn, event.type(), json);
            }
        }
    }

    private void deliverWebSocket(ClientConnection conn, String json) {
        if (!conn.wsSession.isOpen()) {
            unregister(conn.clientId);
            return;
        }
        try {
            synchronized (conn.wsSession) {
                if (conn.wsSession.isOpen()) {
                    conn.wsSession.getBasicRemote().sendText(json);
                }
            }
        } catch (IOException ex) {
            log.debug("Closing stale WebSocket client {}", conn.clientId);
            unregister(conn.clientId);
        }
    }

    private void deliverSse(ClientConnection conn, String eventType, String json) {
        try {
            synchronized (conn.sseContext) {
                PrintWriter writer = conn.sseContext.getResponse().getWriter();
                writer.write("event: " + eventType + "\n");
                writer.write("data: " + json + "\n\n");
                writer.flush();
                if (writer.checkError()) {
                    unregister(conn.clientId);
                    conn.sseContext.complete();
                }
            }
        } catch (Exception ex) {
            unregister(conn.clientId);
        }
    }

    private void broadcastProductPresence(int productId) {
        int viewers = getProductViewerCount(productId);
        eventService.publish(RealtimeEvent.of("PRODUCT_PRESENCE", "product:" + productId, Map.of(
                "productId", productId,
                "activeViewers", viewers
        )));
    }

    private void broadcastVisitorCount() {
        eventService.publish(RealtimeEvent.of("ADMIN_VISITOR_COUNT", "admin", Map.of(
                "activeVisitors", getActiveVisitorCount()
        )));
    }

    private static boolean isChannelPermitted(ClientConnection conn, String channel) {
        if ("global".equals(channel) || channel.startsWith("product:")) {
            return true;
        }
        if ("admin".equals(channel)) {
            return conn.user != null && conn.user.isAdmin();
        }
        if (channel.startsWith("user:")) {
            return conn.user != null && (channel.equals("user:" + conn.user.getUserId()) || conn.user.isAdmin());
        }
        if (channel.startsWith("order:")) {
            return conn.user != null;
        }
        if (channel.startsWith("chat:")) {
            return conn.user != null || conn.httpSessionId != null;
        }
        return false;
    }

    private static java.util.Optional<Integer> parseTrailingInt(String s) {
        try {
            return java.util.Optional.of(Integer.parseInt(s.trim()));
        } catch (NumberFormatException ex) {
            return java.util.Optional.empty();
        }
    }

    private static final class ClientConnection {
        final String clientId;
        final Session wsSession;
        final AsyncContext sseContext;
        final User user;
        final String httpSessionId;
        final Set<String> channels = ConcurrentHashMap.newKeySet();

        ClientConnection(String clientId, Session wsSession, AsyncContext sseContext, User user, String httpSessionId) {
            this.clientId = clientId;
            this.wsSession = wsSession;
            this.sseContext = sseContext;
            this.user = user;
            this.httpSessionId = httpSessionId;
        }
    }
}
