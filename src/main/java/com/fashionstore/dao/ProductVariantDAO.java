package com.fashionstore.dao;

import com.fashionstore.model.ProductVariant;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

public interface ProductVariantDAO {

    List<ProductVariant> getVariantsByProduct(int productId);

    ProductVariant getVariant(int productId, int sizeId, int colorId);

    ProductVariant getVariantById(int variantId);

    ProductVariant getDefaultAvailableVariant(int productId);

    boolean isInStock(int variantId);

    boolean updateStock(int variantId, int quantity);

    boolean decrementStockInTransaction(Connection conn, int variantId, int quantity);

    boolean restoreStockInTransaction(Connection conn, int variantId, int quantity);

    Map<Integer, ProductVariant> lockVariantsForUpdate(Connection conn, List<Integer> variantIds);

    int getTotalStockForProduct(int productId);

    int countLowStockVariants(int threshold);

    List<ProductVariant> getLowStockVariants(int threshold, int limit);

    boolean setStockQuantity(int variantId, int newQuantity);

    List<Integer> getAvailableSizes(int productId);

    List<Integer> getAvailableColors(int productId);

    ProductVariant upsertVariant(int productId, int sizeId, int colorId, int stockQuantity);

    boolean deleteVariant(int variantId);
}
