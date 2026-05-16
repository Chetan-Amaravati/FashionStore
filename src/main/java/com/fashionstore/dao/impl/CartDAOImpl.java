package com.fashionstore.dao.impl;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.model.Cart;
import com.fashionstore.util.DBConnection;

import java.sql.*;
import java.util.*;

public class CartDAOImpl implements CartDAO {

    // ================= GET CART ITEMS =================

    @Override
    public List<Cart> getCartByUser(int userId) {

        List<Cart> cartList = new ArrayList<>();

        String sql =
        "SELECT c.cart_id, c.user_id, c.product_id, c.quantity, " +
        "p.name, p.price " +
        "FROM cart c " +
        "JOIN products p ON c.product_id = p.product_id " +
        "WHERE c.user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            ResultSet rs = ps.executeQuery();

            while(rs.next()) {

                Cart cart = new Cart();

                cart.setCartId(rs.getInt("cart_id"));
                cart.setUserId(rs.getInt("user_id"));
                cart.setProductId(rs.getInt("product_id"));
                cart.setQuantity(rs.getInt("quantity"));

                cart.setProductName(rs.getString("name"));
                cart.setPrice(rs.getDouble("price"));

                cartList.add(cart);
            }

        } catch(Exception e) {
            e.printStackTrace();
        }

        return cartList;
    }

    // ================= ADD TO CART =================

    @Override
    public boolean addToCart(int userId,
                             int productId,
                             int quantity) {

        String sql =
        "INSERT INTO cart(user_id, product_id, quantity) VALUES (?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setInt(3, quantity);

            return ps.executeUpdate() > 0;

        } catch(Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    // ================= REMOVE ITEM =================

    @Override
    public boolean removeFromCart(int cartId) {

        String sql =
        "DELETE FROM cart WHERE cart_id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, cartId);

            return ps.executeUpdate() > 0;

        } catch(Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    // ================= GET SINGLE ITEM =================

    @Override
    public Cart getCartItem(int userId,
                            int productId) {

        String sql =
        "SELECT * FROM cart WHERE user_id=? AND product_id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, productId);

            ResultSet rs = ps.executeQuery();

            if(rs.next()) {

                Cart cart = new Cart();

                cart.setCartId(rs.getInt("cart_id"));
                cart.setUserId(rs.getInt("user_id"));
                cart.setProductId(rs.getInt("product_id"));
                cart.setQuantity(rs.getInt("quantity"));

                return cart;
            }

        } catch(Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    // ================= UPDATE QUANTITY =================

    @Override
    public boolean updateCartQuantity(int cartId,
                                      int quantity) {

        String sql =
        "UPDATE cart SET quantity=? WHERE cart_id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, quantity);
            ps.setInt(2, cartId);

            return ps.executeUpdate() > 0;

        } catch(Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    // ================= CLEAR CART =================

    @Override
    public boolean clearCart(int userId) {

        String sql =
        "DELETE FROM cart WHERE user_id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            return ps.executeUpdate() > 0;

        } catch(Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    // ================= CHECK ITEM EXISTS =================

    @Override
    public boolean itemExistsInCart(int userId,
                                    int productId) {

        String sql =
        "SELECT * FROM cart WHERE user_id=? AND product_id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, productId);

            ResultSet rs = ps.executeQuery();

            return rs.next();

        } catch(Exception e) {
            e.printStackTrace();
        }

        return false;
    }
}