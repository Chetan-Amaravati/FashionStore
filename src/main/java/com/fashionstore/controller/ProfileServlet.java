package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Address;
import com.fashionstore.model.Order;
import com.fashionstore.model.User;
import com.fashionstore.service.AddressService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.UserService;
import com.fashionstore.service.WishlistService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

@WebServlet("/profile")
public class ProfileServlet extends HttpServlet {

    private OrderService orderService;
    private UserService userService;
    private AddressService addressService;
    private WishlistService wishlistService;

    @Override
    public void init() {
        ServiceRegistry registry = ServiceRegistry.from(getServletContext());
        orderService = registry.getOrderService();
        userService = registry.getUserService();
        addressService = registry.getAddressService();
        wishlistService = registry.getWishlistService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User sessionUser = (User) session.getAttribute("user");

        User freshUser = userService.getById(sessionUser.getUserId());
        if (freshUser != null) {
            session.setAttribute("user", freshUser);
            request.setAttribute("profileUser", freshUser);
        } else {
            request.setAttribute("profileUser", sessionUser);
        }

        List<Order> orders = orderService.getOrdersByUser(sessionUser.getUserId());
        List<Address> addresses = addressService.getAddressesForUser(sessionUser.getUserId());
        int wishlistCount = wishlistService.getWishlist(sessionUser.getUserId()).size();

        request.setAttribute("orders", orders);
        request.setAttribute("addresses", addresses);
        request.setAttribute("wishlistCount", wishlistCount);

        request.getRequestDispatcher("/WEB-INF/views/profile.jsp").forward(request, response);
    }
}
