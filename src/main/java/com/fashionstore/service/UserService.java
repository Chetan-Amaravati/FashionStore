package com.fashionstore.service;

import com.fashionstore.dao.UserDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * Business logic for user registration, lookup, and profile management.
 */
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private final UserDAO userDAO;

    public UserService(UserDAO userDAO) {
        this.userDAO = Objects.requireNonNull(userDAO, "userDAO must not be null");
    }

    public boolean register(User user) {
        if (user == null) {
            throw new ValidationException("User details are required");
        }
        String name = trimToNull(user.getName());
        String email = trimToNull(user.getEmail());
        String password = user.getPassword();
        String phone = trimToNull(user.getPhone());
        String address = trimToNull(user.getAddress());

        if (name == null || email == null || password == null || password.isBlank() || address == null) {
            throw new ValidationException("Name, email, password, and address are required");
        }
        if (phone == null) {
            phone = "";
        }

        String normalizedEmail = email.toLowerCase();
        if (userDAO.emailExists(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        user.setName(name);
        user.setEmail(normalizedEmail);
        user.setPhone(phone);
        user.setAddress(address);

        boolean created = userDAO.registerUser(user);
        if (created) {
            log.info("Registered user userId={} email={}", user.getUserId(), normalizedEmail);
        }
        return created;
    }

    public User login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return null;
        }
        return userDAO.loginUser(email.trim().toLowerCase(), password);
    }

    public User getById(int userId) {
        return userDAO.getUserById(userId);
    }

    public User getByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return userDAO.getUserByEmail(email.trim().toLowerCase());
    }

    public boolean updateProfile(User user) {
        if (user == null || user.getUserId() <= 0) {
            throw new ValidationException("Invalid user");
        }
        return userDAO.updateUser(user);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
