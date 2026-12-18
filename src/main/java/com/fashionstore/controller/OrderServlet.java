package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.User;
import com.fashionstore.service.OrderService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

@WebServlet("/order")
public class OrderServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(OrderServlet.class);
    private OrderService orderService;

    @Override
    public void init() {
        orderService = ServiceRegistry.from(getServletContext()).getOrderService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        processOrderAction(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        processOrderAction(request, response);
    }

    private void processOrderAction(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String action = request.getParameter("action");
        if (!"checkout".equals(action)) {
            response.sendRedirect(request.getContextPath() + "/cart");
            return;
        }

        try {
            int orderId = orderService.checkoutFromCart(user.getUserId());
            session.setAttribute("lastOrderId", orderId);
            response.sendRedirect(request.getContextPath() + "/order-success.jsp");
        } catch (ValidationException | ConflictException ex) {
            log.warn("Checkout blocked userId={} reason={}", user.getUserId(), ex.getMessage());
            session.setAttribute("flashError", ex.getMessage());
            response.sendRedirect(request.getContextPath() + "/cart");
        }
    }
}
