package com.fashionstore.dao;

import com.fashionstore.dto.PagedResult;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductImage;

import java.util.List;

public interface ProductDAO {

    List<Product> getAllProducts();

    List<Product> getFeaturedProducts(int limit);

    Product getProductById(int productId);

    List<Product> getProductsByCategory(int categoryId);

    List<Product> getRelatedProducts(int productId, int categoryId, int limit);

    List<ProductImage> getProductImages(int productId);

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

    PagedResult<Product> browseProducts(
            String keyword,
            Integer categoryId,
            String size,
            String color,
            Double minPrice,
            Double maxPrice,
            boolean inStockOnly,
            String sortBy,
            int page,
            int pageSize
    );

    List<Product> suggestProducts(String query, int limit);

    boolean productExists(int productId);

    List<Product> getAllProductsForAdmin();

    Product createProduct(Product product);

    boolean updateProduct(Product product);

    boolean setProductActive(int productId, boolean active);

    void replacePrimaryImage(int productId, String imageUrl, String altText);
}
