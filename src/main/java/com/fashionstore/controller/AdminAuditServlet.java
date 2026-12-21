package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.AdminAuditLog;
import com.fashionstore.service.AuditLogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet("/admin/audit")
public class AdminAuditServlet extends HttpServlet {

    private AuditLogService auditLogService;

    @Override
    public void init() {
        auditLogService = ServiceRegistry.from(getServletContext()).getAuditLogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String entityType = request.getParameter("entityType");
        List<AdminAuditLog> logs = auditLogService.getRecent(entityType, 200);
        request.setAttribute("auditLogs", logs);
        request.setAttribute("selectedEntityType", entityType != null ? entityType : "");
        request.getRequestDispatcher("/WEB-INF/views/admin/audit.jsp").forward(request, response);
    }
}
