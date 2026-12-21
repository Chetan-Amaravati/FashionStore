package com.fashionstore.service;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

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
        assertThrows(ValidationException.class, () -> cartService.addVariantToCart(1, 1, 10, 0));
        assertThrows(ValidationException.class, () -> cartService.addVariantToCart(1, 1, 10, -3));
    }

    @Test
    void addToCartThrowsNotFoundWhenVariantMissing() {
        when(inventoryService.getVariantById(999)).thenReturn(null);
        assertThrows(NotFoundException.class, () -> cartService.addVariantToCart(1, null, 999, 1));
    }

    @Test
    void addToCartRejectsWhenInsufficientVariantStock() {
        Product p = new Product(1, "Blazer", "Wool", 6499.0, 1, "men.jpg");
        p.setActive(true);
        ProductVariant pv = new ProductVariant(10, 1, 3, 1, 2);
        pv.setSizeName("M");
        pv.setColorName("Black");

        when(inventoryService.getVariantById(10)).thenReturn(pv);
        when(productDAO.getProductById(1)).thenReturn(p);
        when(cartDAO.getCartItemByVariant(1, 10)).thenReturn(null);

        assertThrows(ConflictException.class, () -> cartService.addVariantToCart(1, 1, 10, 3));
    }

    @Test
    void addToCartIncrementsExistingVariantLineItem() {
        Product p = new Product(1, "Shirt", "Cotton", 1899.0, 1, "men-shirt.jpg");
        p.setActive(true);
        ProductVariant pv = new ProductVariant(10, 1, 3, 1, 10);
        Cart existing = new Cart();
        existing.setCartId(55);
        existing.setUserId(1);
        existing.setProductId(1);
        existing.setVariantId(10);
        existing.setQuantity(2);

        when(inventoryService.getVariantById(10)).thenReturn(pv);
        when(productDAO.getProductById(1)).thenReturn(p);
        when(cartDAO.getCartItemByVariant(1, 10)).thenReturn(existing);

        cartService.addVariantToCart(1, 1, 10, 1);
        verify(cartDAO).updateCartQuantity(55, 3);
    }

    @Test
    void updateQuantityRemoveAndClearOperateCleanly() {
        Cart item = new Cart();
        item.setCartId(12);
        item.setUserId(1);
        item.setVariantId(10);
        item.setProductName("Oxford Shirt");
        item.setQuantity(2);

        when(cartDAO.getCartByUser(1)).thenReturn(List.of(item));
        when(inventoryService.getVariantById(10)).thenReturn(new ProductVariant(10, 1, 2, 1, 6));
        cartService.updateQuantity(1, 12, 4);
        verify(cartDAO).updateCartQuantity(12, 4);

        assertThrows(ConflictException.class, () -> cartService.updateQuantity(1, 12, 9));

        when(cartDAO.removeFromCart(1, 12)).thenReturn(true);
        cartService.updateQuantity(1, 12, 0);
        verify(cartDAO).removeFromCart(1, 12);

        when(cartDAO.clearCart(1)).thenReturn(true);
        assertTrue(cartService.clearCart(1));
        assertEquals(2, cartService.getTotalItemCount(1));
    }
}
