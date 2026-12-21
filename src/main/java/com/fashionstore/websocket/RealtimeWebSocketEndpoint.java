package com.fashionstore.websocket;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Order;
import com.fashionstore.model.User;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.websocket.CloseReason;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Jakarta WebSocket endpoint (/ws/realtime) supporting session-authenticated channels,
 * heartbeats with server time synchronization, live subscriptions, and chat typing indicators.
 */
@ServerEndpoint(value = "/ws/realtime", configurator = HttpSessionConfigurator.class)
public class RealtimeWebSocketEndpoint {

    private static final Logger log = LoggerFactory.getLogger(RealtimeWebSocketEndpoint.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @OnOpen
    public void onOpen(Session session, EndpointConfig config) {
        ServiceRegistry registry = (ServiceRegistry) config.getUserProperties().get(HttpSessionConfigurator.PROP_REGISTRY);
        if (registry == null) {
            closeQuietly(session);
            return;
        }
        User user = (User) config.getUserProperties().get(HttpSessionConfigurator.PROP_USER);
        String httpSessionId = (String) config.getUserProperties().get(HttpSessionConfigurator.PROP_HTTP_SESSION_ID);

        session.setMaxIdleTimeout(90_000L);
        session.getUserProperties().put(HttpSessionConfigurator.PROP_REGISTRY, registry);
        if (user != null) {
            session.getUserProperties().put(HttpSessionConfigurator.PROP_USER, user);
        }
        if (httpSessionId != null) {
            session.getUserProperties().put(HttpSessionConfigurator.PROP_HTTP_SESSION_ID, httpSessionId);
        }

        RealtimeHub hub = registry.getRealtimeHub();
        hub.registerWebSocket(session, user, httpSessionId);
        hub.sendDirect(session, Map.of(
                "type", "CONNECTED",
                "authenticated", user != null,
                "role", user != null ? user.getRole() : "GUEST",
                "serverTimeMs", System.currentTimeMillis()
        ));
    }

    @OnMessage
    public void onMessage(Session session, String rawMessage) {
        ServiceRegistry registry = (ServiceRegistry) session.getUserProperties().get(HttpSessionConfigurator.PROP_REGISTRY);
        if (registry == null || rawMessage == null || rawMessage.isBlank()) {
            return;
        }
        RealtimeHub hub = registry.getRealtimeHub();
        String clientId = "ws:" + session.getId();
        User user = (User) session.getUserProperties().get(HttpSessionConfigurator.PROP_USER);
        String httpSessionId = (String) session.getUserProperties().get(HttpSessionConfigurator.PROP_HTTP_SESSION_ID);

        try {
            JsonNode root = MAPPER.readTree(rawMessage);
            String type = root.path("type").asText("");
            String channel = root.path("channel").asText("");

            switch (type) {
                case "PING" -> hub.sendDirect(session, Map.of(
                        "type", "PONG",
                        "serverTimeMs", System.currentTimeMillis()
                ));
                case "SUBSCRIBE" -> {
                    if (channel.startsWith("order:")) {
                        if (!canAccessOrderChannel(registry, user, channel)) {
                            return;
                        }
                    }
                    hub.subscribeClient(clientId, channel);
                }
                case "UNSUBSCRIBE" -> hub.unsubscribeClient(clientId, channel);
                case "CHAT_TYPING" -> {
                    int convId = root.path("conversationId").asInt(-1);
                    boolean typing = root.path("typing").asBoolean(false);
                    if (convId > 0) {
                        registry.getChatService().broadcastTyping(convId, user, httpSessionId, typing);
                    }
                }
                default -> log.debug("Ignored unknown WS message type={}", type);
            }
        } catch (Exception ex) {
            log.debug("Invalid WebSocket message from client={}: {}", clientId, ex.getMessage());
        }
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        ServiceRegistry registry = (ServiceRegistry) session.getUserProperties().get(HttpSessionConfigurator.PROP_REGISTRY);
        if (registry != null) {
            registry.getRealtimeHub().unregister("ws:" + session.getId());
        }
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        log.debug("WebSocket error on session={}: {}", session.getId(), throwable.getMessage());
        ServiceRegistry registry = (ServiceRegistry) session.getUserProperties().get(HttpSessionConfigurator.PROP_REGISTRY);
        if (registry != null) {
            registry.getRealtimeHub().unregister("ws:" + session.getId());
        }
    }

    private static boolean canAccessOrderChannel(ServiceRegistry registry, User user, String channel) {
        if (user == null) {
            return false;
        }
        if (user.isAdmin()) {
            return true;
        }
        try {
            int orderId = Integer.parseInt(channel.substring("order:".length()));
            Order order = registry.getOrderService().getOrderById(orderId);
            return order != null && order.getUserId() == user.getUserId();
        } catch (Exception ex) {
            return false;
        }
    }

    private static void closeQuietly(Session session) {
        try {
            session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Service unavailable"));
        } catch (Exception ignored) {
            // No-op
        }
    }
}
