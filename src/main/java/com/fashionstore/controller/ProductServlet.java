package com.fashionstore.controller;

import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.impl.ProductDAOImpl;
import com.fashionstore.model.Product;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet("/products")
public class ProductServlet extends HttpServlet {

    private ProductDAO productDAO;

    @Override
    public void init() {
        productDAO = new ProductDAOImpl();
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        String keyword = request.getParameter("keyword");
        String categoryIdStr = request.getParameter("categoryId");
        String size = request.getParameter("size");
        String minPriceStr = request.getParameter("minPrice");
        String maxPriceStr = request.getParameter("maxPrice");

        List<Product> products;

        // ================= SEARCH =================

        if (keyword != null && !keyword.trim().isEmpty()) {

            products = productDAO.searchProducts(keyword.trim());

        }

        // ================= FILTER =================

        else if ((categoryIdStr != null && !categoryIdStr.isEmpty())
                || (size != null && !size.isEmpty())
                || (minPriceStr != null && !minPriceStr.isEmpty())
                || (maxPriceStr != null && !maxPriceStr.isEmpty())) {

            Integer categoryId = null;
            Double minPrice = null;
            Double maxPrice = null;

            try {

                if (categoryIdStr != null
                        && !categoryIdStr.isEmpty()) {

                    categoryId =
                            Integer.parseInt(categoryIdStr);
                }

                if (minPriceStr != null
                        && !minPriceStr.isEmpty()) {

                    minPrice =
                            Double.parseDouble(minPriceStr);
                }

                if (maxPriceStr != null
                        && !maxPriceStr.isEmpty()) {

                    maxPrice =
                            Double.parseDouble(maxPriceStr);
                }

            } catch (Exception e) {

                e.printStackTrace();
            }

            products = productDAO.filterProducts(
                    categoryId,
                    size,
                    null,
                    minPrice,
                    maxPrice
            );

        }

        // ================= DEFAULT =================

        else {

            products = productDAO.getAllProducts();
        }

        // ================= SEND DATA =================

        request.setAttribute("productList", products);

        // ================= OPEN PRODUCTS PAGE =================

        RequestDispatcher rd =
                request.getRequestDispatcher(
                        "/WEB-INF/views/products.jsp"
                );

        rd.forward(request, response);
    }
}