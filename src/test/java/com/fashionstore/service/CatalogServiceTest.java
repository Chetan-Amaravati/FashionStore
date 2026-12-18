package com.fashionstore.service;

import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.dao.ColorDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.SizeDAO;
import com.fashionstore.model.Category;
import com.fashionstore.model.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private ProductDAO productDAO;
    @Mock
    private CategoryDAO categoryDAO;
    @Mock
    private SizeDAO sizeDAO;
    @Mock
    private ColorDAO colorDAO;

    @InjectMocks
    private CatalogService catalogService;

    @Test
    void browseWithoutFiltersReturnsAllProducts() {
        Product p = new Product(1, "Oxford Shirt", "Cotton", 1899.0, 1, "men-shirt.jpg");
        when(productDAO.getAllProducts()).thenReturn(List.of(p));

        List<Product> result = catalogService.browseProducts(null, null, null, null, null, null, null);
        assertEquals(1, result.size());
        verify(productDAO).getAllProducts();
    }

    @Test
    void browseByCategoryNameResolvesCategoryIdSafely() {
        when(categoryDAO.getCategoryByName("men")).thenReturn(Optional.of(new Category(1, "Men")));
        when(productDAO.filterProducts("shirt", 1, "M", null, 500.0, 2500.0))
                .thenReturn(List.of(new Product(1, "Oxford Shirt", "Cotton", 1899.0, 1, "men-shirt.jpg")));

        List<Product> result = catalogService.browseProducts("shirt", "men", null, "M", null, "500", "2500");
        assertEquals(1, result.size());
        assertEquals("Oxford Shirt", result.get(0).getName());
    }

    @Test
    void browseIgnoresMalformedPriceStringsInsteadOfThrowing() {
        when(productDAO.getAllProducts()).thenReturn(List.of());

        List<Product> result = catalogService.browseProducts("", "", "", "", "", "not-a-number", "-50");
        assertTrue(result.isEmpty());
        verify(productDAO).getAllProducts();
    }
}
