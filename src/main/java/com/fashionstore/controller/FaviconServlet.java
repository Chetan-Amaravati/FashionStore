package com.fashionstore.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Serves /favicon.ico cleanly by forwarding to the vector favicon SVG.
 */
@WebServlet("/favicon.ico")
public class FaviconServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "public, max-age=86400");
        request.getRequestDispatcher("/assets/images/favicon.svg").forward(request, response);
    }
}
