package com.fashionstore.dao.impl;

import com.fashionstore.dao.ProductDAO;
import com.fashionstore.model.Product;
import com.fashionstore.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class ProductDAOImpl implements ProductDAO {

    private Connection conn;

    public ProductDAOImpl() {
        conn = DBConnection.getConnection();
    }

    // ================== GET ALL PRODUCTS ==================
    @Override
    public List<Product> getAllProducts() {
        List<Product> list = new ArrayList<>();

        try {
            String sql = "SELECT * FROM products";
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                list.add(extractProduct(rs));
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    // ================== GET PRODUCT BY ID ==================
    @Override
    public Product getProductById(int productId) {
        Product product = null;

        try {
            String sql = "SELECT * FROM products WHERE product_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, productId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                product = extractProduct(rs);
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return product;
    }

    // ================== GET PRODUCTS BY CATEGORY ==================
    @Override
    public List<Product> getProductsByCategory(int categoryId) {
        List<Product> list = new ArrayList<>();

        try {
            String sql = "SELECT * FROM products WHERE category_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, categoryId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                list.add(extractProduct(rs));
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    // ================== SEARCH PRODUCTS ==================
    @Override
    public List<Product> searchProducts(String keyword) {
        List<Product> list = new ArrayList<>();

        try {
            // FIXED: product_name → name
            String sql = "SELECT * FROM products WHERE name LIKE ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, "%" + keyword + "%");

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                list.add(extractProduct(rs));
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    // ================== FILTER PRODUCTS ==================
    @Override
    public List<Product> filterProducts(Integer categoryId, String size, String color, Double minPrice, Double maxPrice) {

        List<Product> list = new ArrayList<>();

        try {
            // FIXED: proper joins
            StringBuilder sql = new StringBuilder(
                "SELECT DISTINCT p.* FROM products p " +
                "JOIN product_variants pv ON p.product_id = pv.product_id " +
                "JOIN sizes s ON pv.size_id = s.size_id " +
                "JOIN colors c ON pv.color_id = c.color_id WHERE 1=1"
            );

            if (categoryId != null) {
                sql.append(" AND p.category_id=?");
            }

            if (size != null && !size.isEmpty()) {
                sql.append(" AND s.size_name=?");
            }

            if (color != null && !color.isEmpty()) {
                sql.append(" AND c.color_name=?");
            }

            if (minPrice != null) {
                sql.append(" AND p.price >= ?");
            }

            if (maxPrice != null) {
                sql.append(" AND p.price <= ?");
            }

            PreparedStatement ps = conn.prepareStatement(sql.toString());

            int i = 1;

            if (categoryId != null) {
                ps.setInt(i++, categoryId);
            }

            if (size != null && !size.isEmpty()) {
                ps.setString(i++, size);
            }

            if (color != null && !color.isEmpty()) {
                ps.setString(i++, color);
            }

            if (minPrice != null) {
                ps.setDouble(i++, minPrice);
            }

            if (maxPrice != null) {
                ps.setDouble(i++, maxPrice);
            }

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                list.add(extractProduct(rs));
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    // ================== CHECK PRODUCT EXISTS ==================
    @Override
    public boolean productExists(int productId) {
        boolean exists = false;

        try {
            String sql = "SELECT 1 FROM products WHERE product_id=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setInt(1, productId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                exists = true;
            }

            rs.close();
            ps.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return exists;
    }

    // ================== HELPER METHOD ==================
    private Product extractProduct(ResultSet rs) throws Exception {
        Product p = new Product();

        p.setProductId(rs.getInt("product_id"));

        // FIXED: product_name → name
        p.setName(rs.getString("name"));

        p.setDescription(rs.getString("description"));
        p.setPrice(rs.getDouble("price"));
        p.setCategoryId(rs.getInt("category_id"));
        p.setImageUrl(rs.getString("image_url"));

        return p;
    }
}