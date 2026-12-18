package com.fashionstore.dao;

import com.fashionstore.model.Product;
import java.util.List;

public interface ProductDAO {

    List<Product> getAllProducts();

    List<Product> getFeaturedProducts(int limit);

    Product getProductById(int productId);

    List<Product> getProductsByCategory(int categoryId);

    List<Product> searchProducts(String keyword);

    List<Product> filterProducts(
            Integer categoryId,
            String size,
            String color,
            Double minPrice,
            Double maxPrice
    );

    List<Product> filterProducts(
            String keyword,
            Integer categoryId,
            String size,
            String color,
            Double minPrice,
            Double maxPrice
    );

    boolean productExists(int productId);
}
