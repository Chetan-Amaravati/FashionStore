package com.fashionstore.service;

import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.model.ProductVariant;

import java.sql.Connection;
import java.util.List;
import java.util.Objects;

/**
 * Manages product variants and stock validation/updates.
 */
public class InventoryService {

    private final ProductVariantDAO variantDAO;

    public InventoryService(ProductVariantDAO variantDAO) {
        this.variantDAO = Objects.requireNonNull(variantDAO, "variantDAO must not be null");
    }

    public List<ProductVariant> getVariantsByProduct(int productId) {
        return variantDAO.getVariantsByProduct(productId);
    }

    public ProductVariant getVariantById(int variantId) {
        return variantDAO.getVariantById(variantId);
    }

    public ProductVariant getDefaultAvailableVariant(int productId) {
        return variantDAO.getDefaultAvailableVariant(productId);
    }

    public int getTotalStockForProduct(int productId) {
        return variantDAO.getTotalStockForProduct(productId);
    }

    public boolean hasAvailableStock(int productId, int requestedQuantity) {
        return variantDAO.getTotalStockForProduct(productId) >= requestedQuantity;
    }

    public void decrementStock(Connection conn, int variantId, int quantity) {
        boolean updated = variantDAO.decrementStockInTransaction(conn, variantId, quantity);
        if (!updated) {
            throw new ConflictException("Insufficient stock for variant " + variantId);
        }
    }
}
