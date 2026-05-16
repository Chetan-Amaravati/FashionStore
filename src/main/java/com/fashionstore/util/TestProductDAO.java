package com.fashionstore.util;

import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.impl.ProductDAOImpl;
import com.fashionstore.model.Product;

import java.util.List;

public class TestProductDAO {

    public static void main(String[] args) {

        ProductDAO productDAO = new ProductDAOImpl();

        // ================== TEST 1: GET ALL PRODUCTS ==================
        System.out.println("---- ALL PRODUCTS ----");
        List<Product> allProducts = productDAO.getAllProducts();

        for (Product p : allProducts) {
            System.out.println(p.getProductId() + " | " + p.getName() + " | ₹" + p.getPrice());
        }

        // ================== TEST 2: GET PRODUCT BY ID ==================
        System.out.println("\n---- PRODUCT BY ID ----");
        Product product = productDAO.getProductById(1);

        if (product != null) {
            System.out.println(product.getName() + " | ₹" + product.getPrice());
        } else {
            System.out.println("Product not found");
        }

        // ================== TEST 3: SEARCH PRODUCT ==================
        System.out.println("\n---- SEARCH (shirt) ----");
        List<Product> searchList = productDAO.searchProducts("shirt");

        for (Product p : searchList) {
            System.out.println(p.getName());
        }

        // ================== TEST 4: FILTER PRODUCTS ==================
        System.out.println("\n---- FILTER PRODUCTS ----");

        Integer categoryId = 1;   // Men
        String size = "M";
        String color = null;
        Double minPrice = 500.0;
        Double maxPrice = 2000.0;

        List<Product> filtered = productDAO.filterProducts(
                categoryId, size, color, minPrice, maxPrice
        );

        for (Product p : filtered) {
            System.out.println(p.getName() + " | ₹" + p.getPrice());
        }
    }
}