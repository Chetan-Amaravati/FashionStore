package com.fashionstore.dao.impl;

import com.fashionstore.dao.UserDAO;
import com.fashionstore.model.User;
import com.fashionstore.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class UserDAOImpl implements UserDAO {

    private Connection conn;

    public UserDAOImpl() {
        conn = DBConnection.getConnection();
    }

    // ================== REGISTER USER ==================
    @Override
    public boolean registerUser(User user) {
        boolean status = false;

        try {
            String sql = "INSERT INTO users(name, email, password, phone, address) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getAddress());

            int rows = ps.executeUpdate();

            if (rows > 0) {
                status = true;
            }

            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return status;
    }

    // ================== LOGIN USER ==================
    @Override
    public User loginUser(String email, String password) {
        User user = null;

        try {
            String sql = "SELECT * FROM users WHERE email=? AND password=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, email);
            ps.setString(2, password);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                user = extractUser(rs);
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return user;
    }

    // ================== GET USER BY ID ==================
    @Override
    public User getUserById(int userId) {
        User user = null;

        try {
            String sql = "SELECT * FROM users WHERE user_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setInt(1, userId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                user = extractUser(rs);
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return user;
    }

    // ================== GET USER BY EMAIL ==================
    @Override
    public User getUserByEmail(String email) {
        User user = null;

        try {
            String sql = "SELECT * FROM users WHERE email=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, email);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                user = extractUser(rs);
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return user;
    }

    // ================== GET USER BY PHONE ==================
    @Override
    public User getUserByPhone(String phone) {
        User user = null;

        try {
            String sql = "SELECT * FROM users WHERE phone=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, phone);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                user = extractUser(rs);
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return user;
    }

    // ================== UPDATE USER ==================
    @Override
    public boolean updateUser(User user) {
        boolean status = false;

        try {
            String sql = "UPDATE users SET name=?, email=?, phone=?, address=? WHERE user_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPhone());
            ps.setString(4, user.getAddress());
            ps.setInt(5, user.getUserId());

            int rows = ps.executeUpdate();

            if (rows > 0) {
                status = true;
            }

            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return status;
    }

    // ================== UPDATE PASSWORD ==================
    @Override
    public boolean updatePassword(int userId, String newPassword) {
        boolean status = false;

        try {
            String sql = "UPDATE users SET password=? WHERE user_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, newPassword);
            ps.setInt(2, userId);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                status = true;
            }

            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return status;
    }

    // ================== CHECK EMAIL EXISTS ==================
    @Override
    public boolean emailExists(String email) {
        boolean exists = false;

        try {
            String sql = "SELECT 1 FROM users WHERE email=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setString(1, email);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                exists = true;
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return exists;
    }

    // ================== HELPER METHOD ==================
    private User extractUser(ResultSet rs) throws Exception {
        User user = new User();

        user.setUserId(rs.getInt("user_id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        user.setPhone(rs.getString("phone"));
        user.setAddress(rs.getString("address"));

        return user;
    }
}