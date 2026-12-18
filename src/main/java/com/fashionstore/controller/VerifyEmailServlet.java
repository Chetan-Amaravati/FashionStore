package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.User;
import com.fashionstore.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/verify-email")
public class VerifyEmailServlet extends HttpServlet {

    private UserService userService;

    @Override
    public void init() {
        userService = ServiceRegistry.from(getServletContext()).getUserService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String token = request.getParameter("token");
        boolean verified = userService.verifyEmailToken(token);
        if (verified) {
            HttpSession session = request.getSession(false);
            User sessionUser = session != null ? (User) session.getAttribute("user") : null;
            if (sessionUser != null) {
                User refreshed = userService.getById(sessionUser.getUserId());
                if (refreshed != null) {
                    session.setAttribute("user", refreshed);
                }
            }
        }
        request.setAttribute("verified", verified);
        request.getRequestDispatcher("/WEB-INF/views/verify-email.jsp").forward(request, response);
    }
}
