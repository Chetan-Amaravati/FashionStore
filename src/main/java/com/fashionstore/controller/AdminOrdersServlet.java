package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Order;
import com.fashionstore.model.User;
import com.fashionstore.service.AdminService;
import com.fashionstore.service.AuditLogService;
import com.fashionstore.service.OrderService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@WebServlet("/admin/orders")
public class AdminOrdersServlet extends HttpServlet {

    private AdminService adminService;
    private OrderService orderService;
    private AuditLogService auditLogService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        adminService = reg.getAdminService();
        orderService = reg.getOrderService();
        auditLogService = reg.getAuditLogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String status = request.getParameter("status");
        String keyword = request.getParameter("keyword");

        if ("export".equalsIgnoreCase(request.getParameter("action"))) {
            String csv = adminService.exportOrdersCsv(status, keyword);
            byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
            response.setContentType("text/csv; charset=UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename=\"orders-export.csv\"");
            response.setContentLength(bytes.length);
            response.getOutputStream().write(bytes);
            return;
        }

        List<Order> orders = adminService.searchOrders(status, keyword, 100);
        request.setAttribute("orders", orders);
        request.setAttribute("selectedStatus", status != null ? status : "");
        request.setAttribute("keyword", keyword != null ? keyword : "");
        request.getRequestDispatcher("/WEB-INF/views/admin/orders.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User admin = (User) session.getAttribute("user");

        try {
            int orderId = Integer.parseInt(request.getParameter("orderId"));
            String newStatus = request.getParameter("status");
            String note = request.getParameter("note");
            Order updated = orderService.updateOrderStatusByAdmin(orderId, newStatus, note, admin.getUserId());
            auditLogService.record(admin, "UPDATE_ORDER_STATUS", "ORDER", String.valueOf(orderId),
                    "status=" + updated.getOrderStatus(), request.getRemoteAddr());
            session.setAttribute("flashSuccess", "Order #" + orderId + " updated to " + updated.getOrderStatus());
        } catch (Exception ex) {
            session.setAttribute("flashError", ex.getMessage());
        }
        response.sendRedirect(request.getContextPath() + "/admin/orders");
    }
}
