package com.fashionstore.dao;

import com.fashionstore.model.User;

import java.sql.Timestamp;
import java.util.List;

public interface UserDAO {

    boolean registerUser(User user);

    User getUserById(int userId);

    User getUserByEmail(String email);

    User getUserByPhone(String phone);

    boolean updateUser(User user);

    boolean updatePassword(int userId, String passwordHash);

    boolean upgradePasswordHash(int userId, String bcryptHash);

    boolean markEmailVerified(int userId);

    void recordFailedLogin(int userId, int attempts, Timestamp lockedUntil);

    void resetFailedLogins(int userId);

    boolean emailExists(String email);

    List<User> listAllUsers(String keyword, int limit);

    boolean updateRoleAndStatus(int userId, String role, boolean enabled);
}
