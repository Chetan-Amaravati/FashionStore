package com.fashionstore.websocket;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.User;
import jakarta.servlet.AsyncContext;
import jakarta.servlet.AsyncEvent;
import jakarta.servlet.AsyncListener;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashSet;
import java.util.Set;

/**
 * Server-Sent Events (SSE) async fallback stream for real-time updates when WebSockets are unavailable.
 */
@WebServlet(urlPatterns = "/api/realtime/stream", asyncSupported = true)
public class RealtimeSseServlet extends HttpServlet {

    private RealtimeHub realtimeHub;

    @Override
    public void init() {
        realtimeHub = ServiceRegistry.from(getServletContext()).getRealtimeHub();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/event-stream");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Connection", "keep-alive");

        HttpSession session = request.getSession(true);
        User user = (User) session.getAttribute("user");

        Set<String> channels = new HashSet<>();
        String[] channelParams = request.getParameterValues("channel");
        if (channelParams != null) {
            for (String c : channelParams) {
                if (c != null && !c.isBlank()) {
                    channels.add(c.trim());
                }
            }
        }

        AsyncContext asyncContext = request.startAsync();
        asyncContext.setTimeout(0L);
        String clientId = realtimeHub.registerSse(asyncContext, user, session.getId(), channels);

        PrintWriter writer = response.getWriter();
        writer.write("event: CONNECTED\n");
        writer.write("data: {\"serverTimeMs\":" + System.currentTimeMillis() + "}\n\n");
        writer.flush();

        asyncContext.addListener(new AsyncListener() {
            @Override
            public void onComplete(AsyncEvent event) {
                realtimeHub.unregister(clientId);
            }

            @Override
            public void onTimeout(AsyncEvent event) {
                realtimeHub.unregister(clientId);
                asyncContext.complete();
            }

            @Override
            public void onError(AsyncEvent event) {
                realtimeHub.unregister(clientId);
            }

            @Override
            public void onStartAsync(AsyncEvent event) {
                // No-op
            }
        });
    }
}
