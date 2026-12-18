package com.fashionstore.dao;

import com.fashionstore.model.ProductVariant;

import java.sql.Connection;
import java.util.List;

public interface ProductVariantDAO {

    List<ProductVariant> getVariantsByProduct(int productId);

    ProductVariant getVariant(int productId, int sizeId, int colorId);

    ProductVariant getVariantById(int variantId);

    ProductVariant getDefaultAvailableVariant(int productId);

    boolean isInStock(int variantId);

    boolean updateStock(int variantId, int quantity);

    boolean decrementStockInTransaction(Connection conn, int variantId, int quantity);

    int getTotalStockForProduct(int productId);

    List<Integer> getAvailableSizes(int productId);

    List<Integer> getAvailableColors(int productId);
}
