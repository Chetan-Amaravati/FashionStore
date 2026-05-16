package com.fashionstore.dao.impl;

import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class ProductVariantDAOImpl implements ProductVariantDAO {

    private Connection conn;

    public ProductVariantDAOImpl() {
        conn = DBConnection.getConnection();
    }

    // ================== GET VARIANTS BY PRODUCT ==================
    @Override
    public List<ProductVariant> getVariantsByProduct(int productId) {
        List<ProductVariant> list = new ArrayList<>();

        try {
            String sql = "SELECT * FROM product_variants WHERE product_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, productId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                list.add(extractVariant(rs));
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    // ================== GET VARIANT ==================
    @Override
    public ProductVariant getVariant(int productId, int sizeId, int colorId) {
        ProductVariant variant = null;

        try {
            String sql = "SELECT * FROM product_variants WHERE product_id=? AND size_id=? AND color_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setInt(1, productId);
            ps.setInt(2, sizeId);
            ps.setInt(3, colorId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                variant = extractVariant(rs);
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return variant;
    }

    // ================== GET VARIANT BY ID ==================
    @Override
    public ProductVariant getVariantById(int variantId) {
        ProductVariant variant = null;

        try {
            String sql = "SELECT * FROM product_variants WHERE variant_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, variantId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                variant = extractVariant(rs);
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return variant;
    }

    // ================== CHECK STOCK ==================
    @Override
    public boolean isInStock(int variantId) {
        boolean inStock = false;

        try {
            String sql = "SELECT stock_quantity FROM product_variants WHERE variant_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, variantId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                inStock = rs.getInt("stock_quantity") > 0;
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return inStock;
    }

    // ================== UPDATE STOCK ==================
    @Override
    public boolean updateStock(int variantId, int quantity) {
        boolean status = false;

        try {
            String sql = "UPDATE product_variants SET stock_quantity = stock_quantity - ? WHERE variant_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);

            ps.setInt(1, quantity);
            ps.setInt(2, variantId);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                status = true;
            }

            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return status;
    }

    // ================== GET AVAILABLE SIZES ==================
    @Override
    public List<Integer> getAvailableSizes(int productId) {
        List<Integer> list = new ArrayList<>();

        try {
            String sql = "SELECT DISTINCT size_id FROM product_variants WHERE product_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, productId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                list.add(rs.getInt("size_id"));
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    // ================== GET AVAILABLE COLORS ==================
    @Override
    public List<Integer> getAvailableColors(int productId) {
        List<Integer> list = new ArrayList<>();

        try {
            String sql = "SELECT DISTINCT color_id FROM product_variants WHERE product_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, productId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                list.add(rs.getInt("color_id"));
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    // ================== HELPER ==================
    private ProductVariant extractVariant(ResultSet rs) throws Exception {
        ProductVariant v = new ProductVariant();

        v.setVariantId(rs.getInt("variant_id"));
        v.setProductId(rs.getInt("product_id"));
        v.setSizeId(rs.getInt("size_id"));
        v.setColorId(rs.getInt("color_id"));
        v.setStockQuantity(rs.getInt("stock_quantity"));

        return v;
    }
}