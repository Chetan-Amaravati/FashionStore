package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.fashionstore.model.OrderStatusHistory;
import com.fashionstore.model.User;
import com.fashionstore.service.InvoicePdfService;
import com.fashionstore.service.OrderService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/orders", "/orders/*"})
public class OrderHistoryServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(OrderHistoryServlet.class);
    private OrderService orderService;
    private InvoicePdfService invoicePdfService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        orderService = reg.getOrderService();
        invoicePdfService = reg.getInvoicePdfService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");
        String pathInfo = request.getPathInfo();

        if (pathInfo == null || "/".equals(pathInfo)) {
            List<Order> orders = orderService.getOrdersByUser(user.getUserId());
            request.setAttribute("orders", orders);
            request.getRequestDispatcher("/WEB-INF/views/orders.jsp").forward(request, response);
            return;
        }

        String[] parts = pathInfo.substring(1).split("/");
        int orderId = parseOrderId(parts[0]);
        if (orderId <= 0) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        try {
            Order order = orderService.getOrderForUser(orderId, user.getUserId());
            List<OrderItem> items = orderService.getOrderItems(orderId);

            if (parts.length >= 2 && "invoice".equals(parts[1])) {
                byte[] pdf = invoicePdfService.generateInvoicePdf(order, items);
                response.setContentType("application/pdf");
                response.setHeader("Content-Disposition",
                        "attachment; filename=\"FashionStore-Invoice-" + orderId + ".pdf\"");
                response.setContentLength(pdf.length);
                response.getOutputStream().write(pdf);
                return;
            }

            List<OrderStatusHistory> history = orderService.getStatusHistory(orderId);
            request.setAttribute("order", order);
            request.setAttribute("items", items);
            request.setAttribute("history", history);
            request.getRequestDispatcher("/WEB-INF/views/order-detail.jsp").forward(request, response);
        } catch (NotFoundException ex) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (UnauthorizedException ex) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");
        String pathInfo = request.getPathInfo();

        if (pathInfo == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length >= 2 && "cancel".equals(parts[1])) {
            int orderId = parseOrderId(parts[0]);
            if (orderId <= 0) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
            try {
                orderService.cancelOrderByCustomer(orderId, user.getUserId(), request.getParameter("reason"));
                session.setAttribute("flashSuccess", "Order #" + orderId + " was cancelled and stock has been restored.");
            } catch (ConflictException | NotFoundException ex) {
                log.warn("Cancel blocked for orderId={} userId={}: {}", orderId, user.getUserId(), ex.getMessage());
                session.setAttribute("flashError", ex.getMessage());
            } catch (UnauthorizedException ex) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/orders/" + orderId);
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST);
    }

    private static int parseOrderId(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
