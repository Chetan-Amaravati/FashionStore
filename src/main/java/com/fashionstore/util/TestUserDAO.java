package com.fashionstore.util;

import com.fashionstore.dao.UserDAO;
import com.fashionstore.dao.impl.UserDAOImpl;
import com.fashionstore.model.User;

public class TestUserDAO {

    public static void main(String[] args) {

        UserDAO userDAO = new UserDAOImpl();

        // REGISTER
        User user = new User();
        user.setName("Test User");
        user.setEmail("testuser@gmail.com");
        user.setPassword("1234");
        user.setPhone("9999999999");
        user.setAddress("India");

        boolean reg = userDAO.registerUser(user);
        System.out.println("Register: " + reg);

        // LOGIN
        User loginUser = userDAO.loginUser("testuser@gmail.com", "1234");

        if (loginUser != null) {
            System.out.println("Login Success: " + loginUser.getName());
        } else {
            System.out.println("Login Failed");
        }
    }
}