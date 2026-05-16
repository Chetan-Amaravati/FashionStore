package com.fashionstore.dao;

import com.fashionstore.model.User;

public interface UserDAO {

    // Register user
    boolean registerUser(User user);

    // Login
    User loginUser(String email, String password);

    // Get user
    User getUserById(int userId);
    User getUserByEmail(String email);
    User getUserByPhone(String phone);

    // Update
    boolean updateUser(User user);
    boolean updatePassword(int userId, String newPassword);

    // Validation
    boolean emailExists(String email);
}