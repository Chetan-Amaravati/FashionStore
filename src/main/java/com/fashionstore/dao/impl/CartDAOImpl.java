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
    private static final String CART_QUERY =
            "SELECT c.cart_id, c.user_id, c.product_id, c.variant_id, c.quantity, "
          + "p.name, p.slug, p.price, p.image_url, "
          + "pv.size_id, s.size_name, pv.color_id, clr.color_name, clr.hex_code, pv.stock_quantity "
          + "FROM cart c "
          + "JOIN products p ON c.product_id = p.product_id "
          + "JOIN product_variants pv ON c.variant_id = pv.variant_id "
          + "JOIN sizes s ON pv.size_id = s.size_id "
          + "JOIN colors clr ON pv.color_id = clr.color_id "
          + "WHERE c.user_id = ? "
          + "ORDER BY c.cart_id ASC";

    private final DataSource dataSource;

    public CartDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<Cart> getCartByUser(int userId) {
        try (Connection conn = dataSource.getConnection()) {
            return getCartByUserInTransaction(conn, userId);
        } catch (SQLException e) {
            log.error("Failed to load cart for userId={}", userId, e);
            throw new DataAccessException("Failed to load cart items", e);
        }
    }

    @Override
    public List<Cart> getCartByUserInTransaction(Connection conn, int userId) {
        List<Cart> cartList = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(CART_QUERY)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cartList.add(extractCart(rs));
                }
            }
            return cartList;
        } catch (SQLException e) {
            log.error("Failed to load cart in transaction for userId={}", userId, e);
            throw new DataAccessException("Failed to load cart items", e);
        }
    }

    @Override
    public boolean addToCart(int userId, int productId, int quantity) {
        String findDefaultSql = "SELECT variant_id FROM product_variants WHERE product_id = ? "
                              + "ORDER BY stock_quantity DESC, variant_id ASC LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(findDefaultSql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                return addVariantToCart(userId, productId, rs.getInt("variant_id"), quantity);
            }
        } catch (SQLException e) {
            log.error("Failed to add productId={} to cart for userId={}", productId, userId, e);
            throw new DataAccessException("Failed to add item to cart", e);
        }
    }

    @Override
    public boolean addVariantToCart(int userId, int productId, int variantId, int quantity) {
        String sql = "INSERT INTO cart(user_id, product_id, variant_id, quantity) VALUES (?, ?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, productId);
            ps.setInt(3, variantId);
            ps.setInt(4, quantity);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to add variantId={} to cart for userId={}", variantId, userId, e);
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
        String sql = "SELECT cart_id, user_id, product_id, variant_id, quantity "
                   + "FROM cart WHERE user_id = ? AND product_id = ? LIMIT 1";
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
                    cart.setVariantId(rs.getInt("variant_id"));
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
    public Cart getCartItemByVariant(int userId, int variantId) {
        String sql = "SELECT cart_id, user_id, product_id, variant_id, quantity "
                   + "FROM cart WHERE user_id = ? AND variant_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, variantId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Cart cart = new Cart();
                    cart.setCartId(rs.getInt("cart_id"));
                    cart.setUserId(rs.getInt("user_id"));
                    cart.setProductId(rs.getInt("product_id"));
                    cart.setVariantId(rs.getInt("variant_id"));
                    cart.setQuantity(rs.getInt("quantity"));
                    return cart;
                }
                return null;
            }
        } catch (SQLException e) {
            log.error("Failed to load cart item userId={} variantId={}", userId, variantId, e);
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

    @Override
    public List<Integer> findUserIdsHoldingVariant(int variantId) {
        String sql = "SELECT DISTINCT user_id FROM cart WHERE variant_id = ?";
        List<Integer> users = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, variantId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(rs.getInt(1));
                }
            }
            return users;
        } catch (SQLException e) {
            log.error("Failed to find cart users for variantId={}", variantId, e);
            throw new DataAccessException("Failed to query cart users", e);
        }
    }

    @Override
    public List<Integer> findUserIdsHoldingProduct(int productId) {
        String sql = "SELECT DISTINCT user_id FROM cart WHERE product_id = ?";
        List<Integer> users = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(rs.getInt(1));
                }
            }
            return users;
        } catch (SQLException e) {
            log.error("Failed to find cart users for productId={}", productId, e);
            throw new DataAccessException("Failed to query cart users", e);
        }
    }

    private Cart extractCart(ResultSet rs) throws SQLException {
        Cart cart = new Cart();
        cart.setCartId(rs.getInt("cart_id"));
        cart.setUserId(rs.getInt("user_id"));
        cart.setProductId(rs.getInt("product_id"));
        cart.setVariantId(rs.getInt("variant_id"));
        cart.setQuantity(rs.getInt("quantity"));
        cart.setProductName(rs.getString("name"));
        cart.setProductSlug(rs.getString("slug"));
        cart.setPrice(rs.getDouble("price"));
        cart.setImageUrl(rs.getString("image_url"));
        cart.setSizeId(rs.getInt("size_id"));
        cart.setSizeName(rs.getString("size_name"));
        cart.setColorId(rs.getInt("color_id"));
        cart.setColorName(rs.getString("color_name"));
        cart.setColorHex(rs.getString("hex_code"));
        cart.setAvailableStock(rs.getInt("stock_quantity"));
        return cart;
    }
}
