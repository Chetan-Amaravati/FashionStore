package com.fashionstore.dao.impl;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.Cart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CartDAOImpl implements CartDAO {

    private static final Logger log = LoggerFactory.getLogger(CartDAOImpl.class);
    private final DataSource dataSource;

    public CartDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<Cart> getCartByUser(int userId) {
        String sql = "SELECT c.cart_id, c.user_id, c.product_id, c.quantity, "
                   + "p.name, p.price, p.image_url "
                   + "FROM cart c "
                   + "JOIN products p ON c.product_id = p.product_id "
                   + "WHERE c.user_id = ? "
                   + "ORDER BY c.cart_id ASC";
        List<Cart> cartList = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Cart cart = new Cart();
                    cart.setCartId(rs.getInt("cart_id"));
                    cart.setUserId(rs.getInt("user_id"));
                    cart.setProductId(rs.getInt("product_id"));
                    cart.setQuantity(rs.getInt("quantity"));
                    cart.setProductName(rs.getString("name"));
                    cart.setPrice(rs.getDouble("price"));
                    cart.setImageUrl(rs.getString("image_url"));
                    cartList.add(cart);
                }
            }
            return cartList;
        } catch (SQLException e) {
            log.error("Failed to load cart for userId={}", userId, e);
            throw new DataAccessException("Failed to load cart items", e);
        }
    }

    @Override
    public boolean addToCart(int userId, int productId, int quantity) {
        String sql = "INSERT INTO cart(user_id, product_id, quantity) VALUES (?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setInt(3, quantity);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to add productId={} to cart for userId={}", productId, userId, e);
            throw new DataAccessException("Failed to add item to cart", e);
        }
    }

    @Override
    public boolean removeFromCart(int cartId) {
        String sql = "DELETE FROM cart WHERE cart_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cartId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to remove cartId={}", cartId, e);
            throw new DataAccessException("Failed to remove cart item", e);
        }
    }

    @Override
    public boolean removeFromCart(int userId, int cartId) {
        String sql = "DELETE FROM cart WHERE cart_id = ? AND user_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cartId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to remove cartId={} for userId={}", cartId, userId, e);
            throw new DataAccessException("Failed to remove cart item", e);
        }
    }

    @Override
    public Cart getCartItem(int userId, int productId) {
        String sql = "SELECT cart_id, user_id, product_id, quantity FROM cart WHERE user_id = ? AND product_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Cart cart = new Cart();
                    cart.setCartId(rs.getInt("cart_id"));
                    cart.setUserId(rs.getInt("user_id"));
                    cart.setProductId(rs.getInt("product_id"));
                    cart.setQuantity(rs.getInt("quantity"));
                    return cart;
                }
                return null;
            }
        } catch (SQLException e) {
            log.error("Failed to load cart item userId={} productId={}", userId, productId, e);
            throw new DataAccessException("Failed to load cart item", e);
        }
    }

    @Override
    public boolean updateCartQuantity(int cartId, int quantity) {
        String sql = "UPDATE cart SET quantity = ? WHERE cart_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, cartId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to update quantity cartId={}", cartId, e);
            throw new DataAccessException("Failed to update cart quantity", e);
        }
    }

    @Override
    public boolean clearCart(int userId) {
        try (Connection conn = dataSource.getConnection()) {
            return clearCartInTransaction(conn, userId);
        } catch (SQLException e) {
            log.error("Failed to clear cart for userId={}", userId, e);
            throw new DataAccessException("Failed to clear cart", e);
        }
    }

    @Override
    public boolean clearCartInTransaction(Connection conn, int userId) {
        String sql = "DELETE FROM cart WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() >= 0;
        } catch (SQLException e) {
            log.error("Failed to clear cart in transaction for userId={}", userId, e);
            throw new DataAccessException("Failed to clear cart", e);
        }
    }

    @Override
    public boolean itemExistsInCart(int userId, int productId) {
        String sql = "SELECT 1 FROM cart WHERE user_id = ? AND product_id = ? LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("Failed to check cart item userId={} productId={}", userId, productId, e);
            throw new DataAccessException("Failed to check cart item", e);
        }
    }
}
