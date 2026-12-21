package com.fashionstore.model;

public class ProductVariant {

    private int variantId;
    private int productId;
    private int sizeId;
    private int colorId;
    private int stockQuantity;
    private String sizeName;
    private String colorName;
    private String colorHex = "#1C1C1C";

    public ProductVariant() {
    }

    public ProductVariant(int variantId, int productId, int sizeId, int colorId, int stockQuantity) {
        this.variantId = variantId;
        this.productId = productId;
        this.sizeId = sizeId;
        this.colorId = colorId;
        this.stockQuantity = stockQuantity;
    }

    public int getVariantId() {
        return variantId;
    }

    public void setVariantId(int variantId) {
        this.variantId = variantId;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public int getSizeId() {
        return sizeId;
    }

    public void setSizeId(int sizeId) {
        this.sizeId = sizeId;
    }

    public int getColorId() {
        return colorId;
    }

    public void setColorId(int colorId) {
        this.colorId = colorId;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public String getSizeName() {
        return sizeName;
    }

    public void setSizeName(String sizeName) {
        this.sizeName = sizeName;
    }

    public String getColorName() {
        return colorName;
    }

    public void setColorName(String colorName) {
        this.colorName = colorName;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }
}
