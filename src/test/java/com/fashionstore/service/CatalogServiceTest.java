package com.fashionstore.service;

import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.dao.ColorDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.SizeDAO;
import com.fashionstore.dto.PagedResult;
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
    void browseWithoutFiltersReturnsPagedProducts() {
        Product p = new Product(1, "Oxford Shirt", "Cotton", 1899.0, 1, "men-shirt.jpg");
        when(productDAO.browseProducts(null, null, null, null, null, null, false, "default", 1, 12))
                .thenReturn(new PagedResult<>(List.of(p), 1, 12, 1, 1));

        PagedResult<Product> result = catalogService.browseCatalog(
                null, null, null, null, null, null, null, false, "default", 1, 12);
        assertEquals(1, result.items().size());
    }

    @Test
    void browseByCategoryNameResolvesCategoryIdSafely() {
        when(categoryDAO.getCategoryByName("men")).thenReturn(Optional.of(new Category(1, "Men")));
        when(productDAO.browseProducts("shirt", 1, "M", null, 500.0, 2500.0, true, "price_asc", 1, 12))
                .thenReturn(new PagedResult<>(
                        List.of(new Product(1, "Oxford Shirt", "Cotton", 1899.0, 1, "men-shirt.jpg")),
                        1, 12, 1, 1));

        PagedResult<Product> result = catalogService.browseCatalog(
                "shirt", "men", null, "M", null, "500", "2500", true, "price_asc", 1, 12);
        assertEquals(1, result.items().size());
        assertEquals("Oxford Shirt", result.items().get(0).getName());
    }

    @Test
    void browseIgnoresMalformedPriceStringsInsteadOfThrowing() {
        when(productDAO.browseProducts(null, null, null, null, null, null, false, "default", 1, 200))
                .thenReturn(new PagedResult<>(List.of(), 1, 200, 0, 1));

        List<Product> result = catalogService.browseProducts("", "", "", "", "", "not-a-number", "-50");
        assertTrue(result.isEmpty());
    }
}
