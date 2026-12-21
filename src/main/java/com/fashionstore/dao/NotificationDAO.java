package com.fashionstore.dao;

import com.fashionstore.model.Notification;

import java.util.List;

public interface NotificationDAO {

    Notification create(Notification notification);

    List<Notification> getRecentForUser(int userId, int limit);

    int countUnread(int userId);

    boolean markAsRead(long notificationId, int userId);

    void markAllAsRead(int userId);
}
