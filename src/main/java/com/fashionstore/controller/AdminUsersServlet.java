package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.User;
import com.fashionstore.service.AdminService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

@WebServlet("/admin/users")
public class AdminUsersServlet extends HttpServlet {

    private AdminService adminService;

    @Override
    public void init() {
        adminService = ServiceRegistry.from(getServletContext()).getAdminService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String keyword = request.getParameter("keyword");
        List<User> users = adminService.listUsers(keyword, 150);
        request.setAttribute("users", users);
        request.setAttribute("keyword", keyword != null ? keyword : "");
        request.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User actingAdmin = (User) session.getAttribute("user");

        try {
            int userId = Integer.parseInt(request.getParameter("userId"));
            String role = request.getParameter("role");
            boolean enabled = Boolean.parseBoolean(request.getParameter("enabled"));
            adminService.updateUserAccess(actingAdmin, userId, role, enabled, request.getRemoteAddr());
            session.setAttribute("flashSuccess", "Updated access for user #" + userId);
        } catch (Exception ex) {
            session.setAttribute("flashError", ex.getMessage());
        }
        response.sendRedirect(request.getContextPath() + "/admin/users");
    }
}
