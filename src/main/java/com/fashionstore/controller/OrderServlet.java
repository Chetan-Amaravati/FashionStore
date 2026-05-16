package com.fashionstore.controller;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.impl.CartDAOImpl;
import com.fashionstore.dao.impl.OrderDAOImpl;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderItem;
import com.fashionstore.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.WebServlet;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/order")
public class OrderServlet extends HttpServlet {

    private OrderDAO orderDAO;
    private CartDAO cartDAO;

    @Override
    public void init() {

        orderDAO = new OrderDAOImpl();
        cartDAO = new CartDAOImpl();

    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session =
        request.getSession(false);

        if(session == null ||
           session.getAttribute("user") == null) {

            response.sendRedirect(
            request.getContextPath() + "/login");

            return;
        }

        User user =
        (User) session.getAttribute("user");

        String action =
        request.getParameter("action");

        // ================= CHECKOUT =================

        if("checkout".equals(action)) {

            List<Cart> cartList =
            cartDAO.getCartByUser(
            user.getUserId());

            if(cartList == null ||
               cartList.isEmpty()) {

                response.sendRedirect(
                request.getContextPath() + "/cart");

                return;
            }

            Order order =
            new Order();

            order.setUserId(
            user.getUserId());

            order.setOrderStatus(
            "Placed");

            double totalAmount = 0;

            List<OrderItem> items =
            new ArrayList<>();

            for(Cart c : cartList) {

                OrderItem item =
                new OrderItem();

                item.setProductId(
                c.getProductId());

                item.setQuantity(
                c.getQuantity());

                item.setPrice(
                c.getPrice());

                totalAmount +=
                c.getPrice() *
                c.getQuantity();

                items.add(item);
            }

            order.setTotalAmount(
            totalAmount);

            int orderId =
            orderDAO.placeOrder(
            order,
            items);

            if(orderId > 0) {

                cartDAO.clearCart(
                user.getUserId());

                response.sendRedirect(
                request.getContextPath()
                + "/order-success.jsp");

            } else {

                response.sendRedirect(
                request.getContextPath()
                + "/cart");
            }

        } else {

            response.sendRedirect(
            request.getContextPath()
            + "/cart");
        }
    }
}