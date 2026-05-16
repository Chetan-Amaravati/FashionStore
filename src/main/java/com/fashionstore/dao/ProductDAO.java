package com.fashionstore.dao;

import com.fashionstore.model.Product;
import java.util.List;

public interface ProductDAO {

    // Get all products
    List<Product> getAllProducts();

    // Get product by ID
    Product getProductById(int productId);

    // Get products by category
    List<Product> getProductsByCategory(int categoryId);

    // Search products by name/keyword
    List<Product> searchProducts(String keyword);

    // Advanced filtering (CORE FEATURE)
    List<Product> filterProducts(
            Integer categoryId,
            String size,
            String color,
            Double minPrice,
            Double maxPrice
    );

    // Check if product exists
    boolean productExists(int productId);
}