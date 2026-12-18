package com.fashionstore.service;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartAndOrderServiceTest {

    @Mock
    private CartDAO cartDAO;
    @Mock
    private ProductDAO productDAO;
    @Mock
    private InventoryService inventoryService;

    @InjectMocks
    private CartService cartService;

    @Test
    void addToCartRejectsNonPositiveQuantity() {
        assertThrows(ValidationException.class, () -> cartService.addToCart(1, 1, 0));
        assertThrows(ValidationException.class, () -> cartService.addToCart(1, 1, -3));
    }

    @Test
    void addToCartThrowsNotFoundWhenProductMissing() {
        when(productDAO.getProductById(999)).thenReturn(null);
        assertThrows(NotFoundException.class, () -> cartService.addToCart(1, 999, 1));
    }

    @Test
    void addToCartRejectsWhenInsufficientStock() {
        Product p = new Product(1, "Blazer", "Wool", 6499.0, 1, "men.jpg");
        when(productDAO.getProductById(1)).thenReturn(p);
        when(cartDAO.getCartItem(1, 1)).thenReturn(null);
        when(inventoryService.hasAvailableStock(1, 3)).thenReturn(false);

        assertThrows(ConflictException.class, () -> cartService.addToCart(1, 1, 3));
    }

    @Test
    void addToCartIncrementsExistingLineItem() {
        Product p = new Product(1, "Shirt", "Cotton", 1899.0, 1, "men-shirt.jpg");
        Cart existing = new Cart();
        existing.setCartId(10);
        existing.setUserId(1);
        existing.setProductId(1);
        existing.setQuantity(2);

        when(productDAO.getProductById(1)).thenReturn(p);
        when(cartDAO.getCartItem(1, 1)).thenReturn(existing);
        when(inventoryService.hasAvailableStock(1, 3)).thenReturn(true);

        cartService.addToCart(1, 1, 1);
        verify(cartDAO).updateCartQuantity(10, 3);
    }
}
