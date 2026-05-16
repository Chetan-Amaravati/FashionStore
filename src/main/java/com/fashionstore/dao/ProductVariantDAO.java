package com.fashionstore.dao;

import com.fashionstore.model.ProductVariant;
import java.util.List;

public interface ProductVariantDAO {

    // Get all variants for a product
    List<ProductVariant> getVariantsByProduct(int productId);

    // Get specific variant (size + color)
    ProductVariant getVariant(int productId, int sizeId, int colorId);

    // Get variant by ID
    ProductVariant getVariantById(int variantId);

    // Check if variant is in stock
    boolean isInStock(int variantId);

    // Update stock after order
    boolean updateStock(int variantId, int quantity);

    // Get available sizes for a product
    List<Integer> getAvailableSizes(int productId);

    // Get available colors for a product
    List<Integer> getAvailableColors(int productId);
}