package com.fashionstore.controller;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.impl.CartDAOImpl;
import com.fashionstore.model.User;
import com.fashionstore.model.Cart;

import java.util.List;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.*;

import java.io.IOException;

@WebServlet("/cart")
public class CartServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private CartDAO cartDAO;

    @Override
    public void init() {

        cartDAO = new CartDAOImpl();
    }

    // ================= ADD TO CART =================

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws IOException {

        HttpSession session =
        request.getSession();

        User user =
        (User) session.getAttribute("user");

        if(user == null) {

            response.sendRedirect(
            request.getContextPath() + "/login");

            return;
        }

        int productId =
        Integer.parseInt(
        request.getParameter("productId"));

        boolean status =
        cartDAO.addToCart(
        user.getUserId(),
        productId,
        1
        );

        response.sendRedirect(
        request.getContextPath() + "/cart");
    }

    // ================= VIEW CART =================

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session =
        request.getSession();

        User user =
        (User) session.getAttribute("user");

        if(user == null) {

            response.sendRedirect(
            request.getContextPath() + "/login");

            return;
        }

        List<Cart> cartItems =
        cartDAO.getCartByUser(
        user.getUserId());

        request.setAttribute(
        "cartItems",
        cartItems);

        RequestDispatcher rd =
        request.getRequestDispatcher(
        "/WEB-INF/views/cart.jsp");

        rd.forward(request, response);
    }
}