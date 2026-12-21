package com.fashionstore.service;

import com.fashionstore.dao.NotificationDAO;
import com.fashionstore.model.Notification;
import com.fashionstore.websocket.RealtimeEvent;
import com.fashionstore.websocket.RealtimeEventService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Persists and broadcasts real-time user notifications.
 */
public class NotificationService {

    private final NotificationDAO notificationDAO;
    private final RealtimeEventService eventService;

    public NotificationService(NotificationDAO notificationDAO, RealtimeEventService eventService) {
        this.notificationDAO = Objects.requireNonNull(notificationDAO, "notificationDAO must not be null");
        this.eventService = Objects.requireNonNull(eventService, "eventService must not be null");
    }

    public Notification notifyUser(int userId, String type, String title, String message, String linkUrl) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setLinkUrl(linkUrl);
        Notification saved = notificationDAO.create(n);
        int unreadCount = notificationDAO.countUnread(userId);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("notificationId", saved.getNotificationId());
        payload.put("type", saved.getType());
        payload.put("title", saved.getTitle());
        payload.put("message", saved.getMessage());
        payload.put("linkUrl", saved.getLinkUrl());
        payload.put("unreadCount", unreadCount);
        payload.put("createdAtMs", System.currentTimeMillis());

        eventService.publish(RealtimeEvent.of("NOTIFICATION", "user:" + userId, payload));
        return saved;
    }

    public List<Notification> getRecent(int userId, int limit) {
        return notificationDAO.getRecentForUser(userId, limit);
    }

    public int getUnreadCount(int userId) {
        return notificationDAO.countUnread(userId);
    }

    public void markAsRead(long notificationId, int userId) {
        notificationDAO.markAsRead(notificationId, userId);
    }

    public void markAllAsRead(int userId) {
        notificationDAO.markAllAsRead(userId);
    }
}
