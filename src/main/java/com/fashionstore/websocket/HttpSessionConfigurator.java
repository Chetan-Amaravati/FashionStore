package com.fashionstore.websocket;

import com.fashionstore.config.ServiceRegistry;
import jakarta.servlet.http.HttpSession;
import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;

/**
 * Transfers the authenticated HTTP session, user principal, and ServiceRegistry into WebSocket userProperties.
 */
public class HttpSessionConfigurator extends ServerEndpointConfig.Configurator {

    public static final String PROP_USER = "fs.user";
    public static final String PROP_HTTP_SESSION_ID = "fs.httpSessionId";
    public static final String PROP_REGISTRY = "fs.registry";

    @Override
    public void modifyHandshake(ServerEndpointConfig sec, HandshakeRequest request, HandshakeResponse response) {
        HttpSession httpSession = (HttpSession) request.getHttpSession();
        if (httpSession != null) {
            sec.getUserProperties().put(PROP_HTTP_SESSION_ID, httpSession.getId());
            Object user = httpSession.getAttribute("user");
            if (user != null) {
                sec.getUserProperties().put(PROP_USER, user);
            }
            Object registry = httpSession.getServletContext().getAttribute(ServiceRegistry.CONTEXT_KEY);
            if (registry != null) {
                sec.getUserProperties().put(PROP_REGISTRY, registry);
            }
        }
    }
}
