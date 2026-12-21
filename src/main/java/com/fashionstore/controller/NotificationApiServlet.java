package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Notification;
import com.fashionstore.model.User;
import com.fashionstore.service.NotificationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/notifications/*")
public class NotificationApiServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private NotificationService notificationService;

    @Override
    public void init() {
        notificationService = ServiceRegistry.from(getServletContext()).getNotificationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        List<Notification> items = notificationService.getRecent(user.getUserId(), 15);
        int unreadCount = notificationService.getUnreadCount(user.getUserId());

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(response.getWriter(), Map.of(
                "notifications", items,
                "unreadCount", unreadCount
        ));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");
        String path = request.getPathInfo() != null ? request.getPathInfo() : "";

        if ("/read-all".equals(path)) {
            notificationService.markAllAsRead(user.getUserId());
        } else if ("/read".equals(path)) {
            JsonNode body = request.getContentType() != null && request.getContentType().contains("json")
                    ? MAPPER.readTree(request.getInputStream())
                    : null;
            long id = body != null && body.hasNonNull("notificationId")
                    ? body.get("notificationId").asLong(-1)
                    : parseLong(request.getParameter("notificationId"));
            if (id > 0) {
                notificationService.markAsRead(id, user.getUserId());
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(response.getWriter(), Map.of(
                "unreadCount", notificationService.getUnreadCount(user.getUserId())
        ));
    }

    private static long parseLong(String raw) {
        try {
            return raw != null ? Long.parseLong(raw.trim()) : -1L;
        } catch (NumberFormatException ex) {
            return -1L;
        }
    }
}
