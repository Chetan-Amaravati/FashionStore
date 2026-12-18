package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/reset-password")
public class ResetPasswordServlet extends HttpServlet {

    private UserService userService;

    @Override
    public void init() {
        userService = ServiceRegistry.from(getServletContext()).getUserService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String token = request.getParameter("token");
        boolean valid = userService.isValidPasswordResetToken(token);
        request.setAttribute("token", token);
        request.setAttribute("tokenValid", valid);
        if (!valid) {
            request.setAttribute("error", "This password reset link is invalid or has expired.");
        }
        request.getRequestDispatcher("/WEB-INF/views/reset-password.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String token = request.getParameter("token");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");

        try {
            if (confirmPassword == null || !confirmPassword.equals(password)) {
                throw new ValidationException("Passwords do not match");
            }
            userService.completePasswordReset(token, password);
            request.getSession(true).setAttribute("flashSuccess",
                    "Your password has been updated. Sign in with your new password.");
            response.sendRedirect(request.getContextPath() + "/login");
        } catch (ValidationException ex) {
            request.setAttribute("token", token);
            request.setAttribute("tokenValid", userService.isValidPasswordResetToken(token));
            request.setAttribute("error", ex.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/reset-password.jsp").forward(request, response);
        }
    }
}
