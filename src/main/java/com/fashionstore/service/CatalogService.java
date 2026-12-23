package com.fashionstore.service;

import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.dao.ColorDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.SizeDAO;
import com.fashionstore.dto.PagedResult;
import com.fashionstore.model.Category;
import com.fashionstore.model.Color;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductImage;
import com.fashionstore.model.Size;
import com.fashionstore.util.ValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * Business logic for catalog browsing, pagination, sorting, multi-filter search, and product detail views.
 */
public class CatalogService {

    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);

    private final ProductDAO productDAO;
    private final CategoryDAO categoryDAO;
    private final SizeDAO sizeDAO;
    private final ColorDAO colorDAO;
    private final CacheService cacheService;

    public CatalogService(ProductDAO productDAO, CategoryDAO categoryDAO, SizeDAO sizeDAO, ColorDAO colorDAO) {
        this(productDAO, categoryDAO, sizeDAO, colorDAO, null);
    }

    public CatalogService(ProductDAO productDAO,
                          CategoryDAO categoryDAO,
                          SizeDAO sizeDAO,
                          ColorDAO colorDAO,
                          CacheService cacheService) {
        this.productDAO = Objects.requireNonNull(productDAO, "productDAO must not be null");
        this.categoryDAO = Objects.requireNonNull(categoryDAO, "categoryDAO must not be null");
        this.sizeDAO = Objects.requireNonNull(sizeDAO, "sizeDAO must not be null");
        this.colorDAO = Objects.requireNonNull(colorDAO, "colorDAO must not be null");
        this.cacheService = cacheService;
    }

    public List<Product> getAllProducts() {
        return productDAO.getAllProducts();
    }

    public List<Product> getFeaturedProducts(int limit) {
        return cacheService != null
                ? cacheService.getOrLoadFeatured(limit, () -> productDAO.getFeaturedProducts(limit))
                : productDAO.getFeaturedProducts(limit);
    }

    public Product getProductById(int productId) {
        return cacheService != null
                ? cacheService.getOrLoadProduct(productId, () -> productDAO.getProductById(productId))
                : productDAO.getProductById(productId);
    }

    public List<ProductImage> getProductImages(int productId) {
        return cacheService != null
                ? cacheService.getOrLoadProductImages(productId, () -> productDAO.getProductImages(productId))
                : productDAO.getProductImages(productId);
    }

    public List<Product> getRelatedProducts(int productId, int categoryId, int limit) {
        return cacheService != null
                ? cacheService.getOrLoadRelatedProducts(productId, categoryId, limit,
                        () -> productDAO.getRelatedProducts(productId, categoryId, limit))
                : productDAO.getRelatedProducts(productId, categoryId, limit);
    }

    public List<Category> getAllCategories() {
        return cacheService != null
                ? cacheService.getOrLoadCategories(categoryDAO::getAllCategories)
                : categoryDAO.getAllCategories();
    }

    public List<Size> getAllSizes() {
        return cacheService != null
                ? cacheService.getOrLoadSizes(sizeDAO::getAllSizes)
                : sizeDAO.getAllSizes();
    }

    public List<Color> getAllColors() {
        return cacheService != null
                ? cacheService.getOrLoadColors(colorDAO::getAllColors)
                : colorDAO.getAllColors();
    }

    public List<Product> browseProducts(String keyword, String categoryName, String categoryIdParam,
                                        String size, String color, String minPriceParam, String maxPriceParam) {
        return browseCatalog(keyword, categoryName, categoryIdParam, size, color,
                minPriceParam, maxPriceParam, false, "default", 1, 200).items();
    }

    public PagedResult<Product> browseCatalog(String keyword, String categoryName, String categoryIdParam,
                                              String size, String color, String minPriceParam, String maxPriceParam,
                                              boolean inStockOnly, String sortBy, int page, int pageSize) {
        Integer categoryId = parsePositiveInt(categoryIdParam);
        if (categoryId == null && categoryName != null && !categoryName.isBlank()) {
            if (cacheService != null) {
                String needle = categoryName.trim().toLowerCase();
                categoryId = getAllCategories().stream()
                        .filter(c -> needle.equalsIgnoreCase(c.getCategoryName()) || needle.equalsIgnoreCase(c.getSlug()))
                        .map(Category::getCategoryId)
                        .findFirst()
                        .orElse(-1);
            } else {
                categoryId = categoryDAO.getCategoryByName(categoryName.trim())
                        .map(Category::getCategoryId)
                        .orElse(-1);
            }
        }

        Double minPrice = parseNonNegativeDouble(minPriceParam);
        Double maxPrice = parseNonNegativeDouble(maxPriceParam);
        ValidationUtil.validatePriceBounds(minPrice, maxPrice);

        String cleanKeyword = trimToNull(keyword);
        String cleanSize = trimToNull(size);
        String cleanColor = trimToNull(color);
        String cleanSort = sortBy != null ? sortBy.trim() : "default";
        final Integer resolvedCatId = categoryId;

        if (cacheService != null) {
            String key = String.join("|",
                    String.valueOf(cleanKeyword),
                    String.valueOf(resolvedCatId),
                    String.valueOf(cleanSize),
                    String.valueOf(cleanColor),
                    String.valueOf(minPrice),
                    String.valueOf(maxPrice),
                    String.valueOf(inStockOnly),
                    cleanSort,
                    String.valueOf(page),
                    String.valueOf(pageSize));
            return cacheService.getOrLoadBrowse(key, () -> productDAO.browseProducts(
                    cleanKeyword, resolvedCatId, cleanSize, cleanColor,
                    minPrice, maxPrice, inStockOnly, cleanSort, page, pageSize
            ));
        }

        return productDAO.browseProducts(
                cleanKeyword, resolvedCatId, cleanSize, cleanColor,
                minPrice, maxPrice, inStockOnly, cleanSort, page, pageSize
        );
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
