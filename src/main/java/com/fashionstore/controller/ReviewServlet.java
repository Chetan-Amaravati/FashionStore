package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Product;
import com.fashionstore.model.User;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.ReviewService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/reviews")
public class ReviewServlet extends HttpServlet {

    private ReviewService reviewService;
    private CatalogService catalogService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        reviewService = reg.getReviewService();
        catalogService = reg.getCatalogService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        int productId;
        int rating;
        try {
            productId = Integer.parseInt(request.getParameter("productId"));
            rating = Integer.parseInt(request.getParameter("rating"));
        } catch (Exception ex) {
            session.setAttribute("flashError", "Invalid review submission.");
            response.sendRedirect(request.getContextPath() + "/products");
            return;
        }

        Product product = catalogService.getProductById(productId);
        String redirectTarget = product != null
                ? request.getContextPath() + product.getSeoPath()
                : request.getContextPath() + "/products";

        try {
            reviewService.submitReview(
                    user.getUserId(),
                    productId,
                    rating,
                    request.getParameter("title"),
                    request.getParameter("comment")
            );
            session.setAttribute("flashSuccess", "Thank you! Your verified review has been published.");
        } catch (ValidationException | ConflictException | UnauthorizedException ex) {
            session.setAttribute("flashError", ex.getMessage());
        }
        response.sendRedirect(redirectTarget);
    }
}
