package com.fashionstore.service;

import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.dao.ColorDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.SizeDAO;
import com.fashionstore.model.Category;
import com.fashionstore.model.Color;
import com.fashionstore.model.Product;
import com.fashionstore.model.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * Business logic for catalog browsing, search, category/size/color filtering, and featured products.
 */
public class CatalogService {

    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);

    private final ProductDAO productDAO;
    private final CategoryDAO categoryDAO;
    private final SizeDAO sizeDAO;
    private final ColorDAO colorDAO;

    public CatalogService(ProductDAO productDAO, CategoryDAO categoryDAO, SizeDAO sizeDAO, ColorDAO colorDAO) {
        this.productDAO = Objects.requireNonNull(productDAO, "productDAO must not be null");
        this.categoryDAO = Objects.requireNonNull(categoryDAO, "categoryDAO must not be null");
        this.sizeDAO = Objects.requireNonNull(sizeDAO, "sizeDAO must not be null");
        this.colorDAO = Objects.requireNonNull(colorDAO, "colorDAO must not be null");
    }

    public List<Product> getAllProducts() {
        return productDAO.getAllProducts();
    }

    public List<Product> getFeaturedProducts(int limit) {
        return productDAO.getFeaturedProducts(limit);
    }

    public Product getProductById(int productId) {
        return productDAO.getProductById(productId);
    }

    public List<Category> getAllCategories() {
        return categoryDAO.getAllCategories();
    }

    public List<Size> getAllSizes() {
        return sizeDAO.getAllSizes();
    }

    public List<Color> getAllColors() {
        return colorDAO.getAllColors();
    }

    public List<Product> browseProducts(String keyword, String categoryName, String categoryIdParam,
                                        String size, String color, String minPriceParam, String maxPriceParam) {
        Integer categoryId = parsePositiveInt(categoryIdParam);
        if (categoryId == null && categoryName != null && !categoryName.isBlank()) {
            categoryId = categoryDAO.getCategoryByName(categoryName.trim())
                    .map(Category::getCategoryId)
                    .orElse(-1);
        }

        Double minPrice = parseNonNegativeDouble(minPriceParam);
        Double maxPrice = parseNonNegativeDouble(maxPriceParam);

        String cleanKeyword = trimToNull(keyword);
        String cleanSize = trimToNull(size);
        String cleanColor = trimToNull(color);

        if (cleanKeyword == null && categoryId == null && cleanSize == null
                && cleanColor == null && minPrice == null && maxPrice == null) {
            return productDAO.getAllProducts();
        }
        return productDAO.filterProducts(cleanKeyword, categoryId, cleanSize, cleanColor, minPrice, maxPrice);
    }

    private static Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException ex) {
            log.debug("Ignoring invalid integer filter value: {}", raw);
            return null;
        }
    }

    private static Double parseNonNegativeDouble(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            double val = Double.parseDouble(raw.trim());
            return val >= 0 ? val : null;
        } catch (NumberFormatException ex) {
            log.debug("Ignoring invalid numeric filter value: {}", raw);
            return null;
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
