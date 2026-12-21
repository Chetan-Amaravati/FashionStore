package com.fashionstore.service;

import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.dao.ColorDAO;
import com.fashionstore.dao.CouponDAO;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.dao.SizeDAO;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Category;
import com.fashionstore.model.Color;
import com.fashionstore.model.Coupon;
import com.fashionstore.model.Order;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.Size;
import com.fashionstore.model.User;
import com.fashionstore.util.ValidationUtil;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Administrative business service covering catalog CRUD, image-backed products, bulk CSV import,
 * coupon management, user role/status governance, order search/CSV export, and audit logging.
 */
public class AdminService {

    private static final Set<String> VALID_ROLES = Set.of("CUSTOMER", "ADMIN");

    public record CsvImportResult(int productsCreated, int variantsUpserted, List<String> errors) {
    }

    private final ProductDAO productDAO;
    private final ProductVariantDAO variantDAO;
    private final CategoryDAO categoryDAO;
    private final SizeDAO sizeDAO;
    private final ColorDAO colorDAO;
    private final CouponDAO couponDAO;
    private final UserDAO userDAO;
    private final OrderDAO orderDAO;
    private final InventoryService inventoryService;
    private final AuditLogService auditLogService;
    private final CacheService cacheService;

    public AdminService(ProductDAO productDAO,
                        ProductVariantDAO variantDAO,
                        CategoryDAO categoryDAO,
                        SizeDAO sizeDAO,
                        ColorDAO colorDAO,
                        CouponDAO couponDAO,
                        UserDAO userDAO,
                        OrderDAO orderDAO,
                        InventoryService inventoryService,
                        AuditLogService auditLogService) {
        this(productDAO, variantDAO, categoryDAO, sizeDAO, colorDAO, couponDAO,
                userDAO, orderDAO, inventoryService, auditLogService, null);
    }

    public AdminService(ProductDAO productDAO,
                        ProductVariantDAO variantDAO,
                        CategoryDAO categoryDAO,
                        SizeDAO sizeDAO,
                        ColorDAO colorDAO,
                        CouponDAO couponDAO,
                        UserDAO userDAO,
                        OrderDAO orderDAO,
                        InventoryService inventoryService,
                        AuditLogService auditLogService,
                        CacheService cacheService) {
        this.productDAO = Objects.requireNonNull(productDAO);
        this.variantDAO = Objects.requireNonNull(variantDAO);
        this.categoryDAO = Objects.requireNonNull(categoryDAO);
        this.sizeDAO = Objects.requireNonNull(sizeDAO);
        this.colorDAO = Objects.requireNonNull(colorDAO);
        this.couponDAO = Objects.requireNonNull(couponDAO);
        this.userDAO = Objects.requireNonNull(userDAO);
        this.orderDAO = Objects.requireNonNull(orderDAO);
        this.inventoryService = Objects.requireNonNull(inventoryService);
        this.auditLogService = Objects.requireNonNull(auditLogService);
        this.cacheService = cacheService;
    }

    /* ---------------- Products & Variants ---------------- */

    public List<Product> listProductsForAdmin() {
        return productDAO.getAllProductsForAdmin();
    }

    public Product createProduct(User admin,
                                 String name,
                                 String description,
                                 double price,
                                 int categoryId,
                                 String imageUrl,
                                 boolean featured,
                                 boolean active,
                                 String ip) {
        String cleanName = validateProductName(name);
        if (price <= 0 || price > 1_000_000) {
            throw new ValidationException("Price must be between 0.01 and 1,000,000");
        }
        categoryDAO.getCategoryById(categoryId)
                .orElseThrow(() -> new ValidationException("Selected category does not exist"));

        Product p = new Product();
        p.setName(cleanName);
        p.setSlug(toSlug(cleanName));
        p.setDescription(description != null ? description.trim() : "");
        p.setPrice(Math.round(price * 100.0) / 100.0);
        p.setCategoryId(categoryId);
        p.setImageUrl((imageUrl != null && !imageUrl.isBlank()) ? imageUrl.trim() : "men.jpg");
        p.setFeatured(featured);
        p.setActive(active);

        Product created = productDAO.createProduct(p);
        invalidateCatalogCache();
        auditLogService.record(admin, "CREATE_PRODUCT", "PRODUCT", String.valueOf(created.getProductId()),
                "Created '" + created.getName() + "' (₹" + created.getPrice() + ")", ip);
        return created;
    }

    public Product updateProduct(User admin,
                                 int productId,
                                 String name,
                                 String description,
                                 double price,
                                 int categoryId,
                                 String newImageUrl,
                                 boolean featured,
                                 boolean active,
                                 String ip) {
        Product existing = productDAO.getProductById(productId);
        if (existing == null) {
            throw new NotFoundException("Product not found");
        }
        String cleanName = validateProductName(name);
        if (price <= 0 || price > 1_000_000) {
            throw new ValidationException("Price must be between 0.01 and 1,000,000");
        }
        categoryDAO.getCategoryById(categoryId)
                .orElseThrow(() -> new ValidationException("Selected category does not exist"));

        existing.setName(cleanName);
        existing.setSlug(toSlug(cleanName));
        existing.setDescription(description != null ? description.trim() : "");
        existing.setPrice(Math.round(price * 100.0) / 100.0);
        existing.setCategoryId(categoryId);
        if (newImageUrl != null && !newImageUrl.isBlank()) {
            existing.setImageUrl(newImageUrl.trim());
            productDAO.replacePrimaryImage(productId, existing.getImageUrl(), cleanName);
        }
        existing.setFeatured(featured);
        existing.setActive(active);
        productDAO.updateProduct(existing);
        invalidateProductCache(productId);

        auditLogService.record(admin, "UPDATE_PRODUCT", "PRODUCT", String.valueOf(productId),
                "Updated '" + cleanName + "' (₹" + existing.getPrice() + ", active=" + active + ")", ip);
        return productDAO.getProductById(productId);
    }

    public void setProductActive(User admin, int productId, boolean active, String ip) {
        if (!productDAO.setProductActive(productId, active)) {
            throw new NotFoundException("Product not found");
        }
        invalidateProductCache(productId);
        auditLogService.record(admin, active ? "ACTIVATE_PRODUCT" : "DEACTIVATE_PRODUCT",
                "PRODUCT", String.valueOf(productId), "active=" + active, ip);
    }

    public ProductVariant saveVariant(User admin, int productId, int sizeId, int colorId, int stockQuantity, String ip) {
        if (!productDAO.productExists(productId)) {
            throw new NotFoundException("Product not found");
        }
        sizeDAO.getSizeById(sizeId).orElseThrow(() -> new ValidationException("Invalid size"));
        colorDAO.getColorById(colorId).orElseThrow(() -> new ValidationException("Invalid color"));
        if (stockQuantity < 0 || stockQuantity > 100_000) {
            throw new ValidationException("Stock quantity must be between 0 and 100,000");
        }

        ProductVariant existing = variantDAO.getVariant(productId, sizeId, colorId);
        ProductVariant saved;
        if (existing != null) {
            saved = inventoryService.updateVariantStockByAdmin(existing.getVariantId(), stockQuantity);
        } else {
            saved = variantDAO.upsertVariant(productId, sizeId, colorId, stockQuantity);
            inventoryService.publishStockChange(productId, saved.getVariantId(), stockQuantity);
        }
        auditLogService.record(admin, "UPSERT_VARIANT", "VARIANT", String.valueOf(saved.getVariantId()),
                "productId=" + productId + " stock=" + stockQuantity, ip);
        return saved;
    }

    public void deleteVariant(User admin, int variantId, String ip) {
        if (!variantDAO.deleteVariant(variantId)) {
            throw new NotFoundException("Variant not found");
        }
        auditLogService.record(admin, "DELETE_VARIANT", "VARIANT", String.valueOf(variantId),
                "Deleted variant", ip);
    }

    /* ---------------- Bulk CSV Import ---------------- */

    public CsvImportResult importProductsCsv(User admin, InputStream csvStream, String ip) throws IOException {
        if (csvStream == null) {
            throw new ValidationException("CSV file is required");
        }
        int productsCreated = 0;
        int variantsUpserted = 0;
        List<String> errors = new ArrayList<>();
        Map<String, Product> createdByKey = new HashMap<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(csvStream, StandardCharsets.UTF_8))) {
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }
            try (CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreHeaderCase(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {

            for (CSVRecord rec : parser) {
                try {
                    String name = rec.get("name");
                    String priceRaw = rec.get("price");
                    String categoryName = rec.get("category");
                    if (name == null || name.isBlank() || priceRaw == null || priceRaw.isBlank()
                            || categoryName == null || categoryName.isBlank()) {
                        throw new ValidationException("Missing required columns (name, price, category)");
                    }

                    double price = Double.parseDouble(priceRaw.trim());
                    if (price <= 0) {
                        throw new ValidationException("Price must be positive");
                    }
                    String catSlug = toSlug(categoryName);
                    Category cat = categoryDAO.getCategoryByName(categoryName.trim())
                            .orElseGet(() -> categoryDAO.create(categoryName.trim(), catSlug));

                    String key = (name.trim().toLowerCase() + "|" + cat.getCategoryId());
                    Product product = createdByKey.get(key);
                    if (product == null) {
                        String desc = rec.isMapped("description") ? rec.get("description") : "";
                        String image = (rec.isMapped("image_url") && !rec.get("image_url").isBlank())
                                ? rec.get("image_url") : "men.jpg";
                        boolean featured = rec.isMapped("featured") && Boolean.parseBoolean(rec.get("featured"));
                        Product p = new Product();
                        p.setName(name.trim());
                        p.setSlug(toSlug(name.trim()));
                        p.setDescription(desc != null ? desc.trim() : "");
                        p.setPrice(Math.round(price * 100.0) / 100.0);
                        p.setCategoryId(cat.getCategoryId());
                        p.setImageUrl(image.trim());
                        p.setFeatured(featured);
                        p.setActive(true);
                        product = productDAO.createProduct(p);
                        createdByKey.put(key, product);
                        productsCreated++;
                    }

                    String sizeName = rec.isMapped("size") && !rec.get("size").isBlank() ? rec.get("size").trim() : "M";
                    String colorName = rec.isMapped("color") && !rec.get("color").isBlank() ? rec.get("color").trim() : "Black";
                    int stock = (rec.isMapped("stock") && !rec.get("stock").isBlank())
                            ? Math.max(0, Integer.parseInt(rec.get("stock").trim())) : 10;

                    Size size = sizeDAO.getSizeByName(sizeName)
                            .orElseGet(() -> sizeDAO.create(sizeName.toUpperCase()));
                    Color color = colorDAO.getColorByName(colorName)
                            .orElseGet(() -> colorDAO.create(colorName, "#1C1C1C"));
                    variantDAO.upsertVariant(product.getProductId(), size.getSizeId(), color.getColorId(), stock);
                    variantsUpserted++;
                } catch (Exception rowEx) {
                    errors.add("Row " + rec.getRecordNumber() + ": " + rowEx.getMessage());
                }
            }
            }
        }

        auditLogService.record(admin, "IMPORT_CSV", "PRODUCT", "BULK",
                "productsCreated=" + productsCreated + ", variantsUpserted=" + variantsUpserted + ", errors=" + errors.size(),
                ip);
        invalidateCatalogCache();
        return new CsvImportResult(productsCreated, variantsUpserted, errors);
    }

    /* ---------------- Categories, Sizes, Colors, Coupons ---------------- */

    public Category createCategory(User admin, String name, String ip) {
        String clean = ValidationUtil.trimToNull(name);
        if (clean == null || clean.length() > 80) {
            throw new ValidationException("Category name must be 1 to 80 characters");
        }
        Category created = categoryDAO.create(clean, toSlug(clean));
        invalidateCatalogCache();
        auditLogService.record(admin, "CREATE_CATEGORY", "CATEGORY", String.valueOf(created.getCategoryId()), clean, ip);
        return created;
    }

    public void deleteCategory(User admin, int categoryId, String ip) {
        if (!categoryDAO.delete(categoryId)) {
            throw new NotFoundException("Category not found");
        }
        invalidateCatalogCache();
        auditLogService.record(admin, "DELETE_CATEGORY", "CATEGORY", String.valueOf(categoryId), "Deleted", ip);
    }

    public Size createSize(User admin, String sizeName, String ip) {
        String clean = ValidationUtil.trimToNull(sizeName);
        if (clean == null || clean.length() > 20) {
            throw new ValidationException("Size name must be 1 to 20 characters");
        }
        Size created = sizeDAO.create(clean.toUpperCase());
        invalidateCatalogCache();
        auditLogService.record(admin, "CREATE_SIZE", "SIZE", String.valueOf(created.getSizeId()), created.getSizeName(), ip);
        return created;
    }

    public void deleteSize(User admin, int sizeId, String ip) {
        if (!sizeDAO.delete(sizeId)) {
            throw new NotFoundException("Size not found");
        }
        invalidateCatalogCache();
        auditLogService.record(admin, "DELETE_SIZE", "SIZE", String.valueOf(sizeId), "Deleted", ip);
    }

    public Color createColor(User admin, String colorName, String hexCode, String ip) {
        String clean = ValidationUtil.trimToNull(colorName);
        if (clean == null || clean.length() > 50) {
            throw new ValidationException("Color name must be 1 to 50 characters");
        }
        String hex = (hexCode != null && hexCode.trim().matches("^#[0-9a-fA-F]{6}$"))
                ? hexCode.trim().toUpperCase() : "#1C1C1C";
        Color created = colorDAO.create(clean, hex);
        invalidateCatalogCache();
        auditLogService.record(admin, "CREATE_COLOR", "COLOR", String.valueOf(created.getColorId()),
                clean + " (" + hex + ")", ip);
        return created;
    }

    public void deleteColor(User admin, int colorId, String ip) {
        if (!colorDAO.delete(colorId)) {
            throw new NotFoundException("Color not found");
        }
        invalidateCatalogCache();
        auditLogService.record(admin, "DELETE_COLOR", "COLOR", String.valueOf(colorId), "Deleted", ip);
    }

    public List<Coupon> listCoupons() {
        return couponDAO.getAllCoupons();
    }

    public Coupon createCoupon(User admin,
                               String code,
                               String discountType,
                               double discountValue,
                               double minOrderAmount,
                               Double maxDiscount,
                               Integer usageLimit,
                               String ip) {
        String cleanCode = ValidationUtil.trimToNull(code);
        if (cleanCode == null || !cleanCode.matches("^[A-Za-z0-9_-]{3,32}$")) {
            throw new ValidationException("Coupon code must be 3-32 alphanumeric characters");
        }
        String type = "PERCENT".equalsIgnoreCase(discountType) ? "PERCENT" : "FIXED";
        if (discountValue <= 0 || ("PERCENT".equals(type) && discountValue > 90)) {
            throw new ValidationException("Invalid discount value for type " + type);
        }

        Coupon c = new Coupon();
        c.setCode(cleanCode.toUpperCase());
        c.setDiscountType(type);
        c.setDiscountValue(Math.round(discountValue * 100.0) / 100.0);
        c.setMinOrderAmount(Math.max(0.0, minOrderAmount));
        c.setMaxDiscount(maxDiscount != null && maxDiscount > 0 ? maxDiscount : null);
        c.setUsageLimit(usageLimit != null && usageLimit > 0 ? usageLimit : null);
        c.setActive(true);

        Coupon created = couponDAO.create(c);
        auditLogService.record(admin, "CREATE_COUPON", "COUPON", String.valueOf(created.getCouponId()),
                created.getCode() + " (" + type + " " + discountValue + ")", ip);
        return created;
    }

    public void toggleCoupon(User admin, int couponId, boolean active, String ip) {
        if (!couponDAO.setActive(couponId, active)) {
            throw new NotFoundException("Coupon not found");
        }
        auditLogService.record(admin, active ? "ACTIVATE_COUPON" : "DISABLE_COUPON",
                "COUPON", String.valueOf(couponId), "active=" + active, ip);
    }

    public void deleteCoupon(User admin, int couponId, String ip) {
        if (!couponDAO.delete(couponId)) {
            throw new NotFoundException("Coupon not found");
        }
        auditLogService.record(admin, "DELETE_COUPON", "COUPON", String.valueOf(couponId), "Deleted", ip);
    }

    /* ---------------- Orders & CSV Export ---------------- */

    public List<Order> searchOrders(String status, String keyword, int limit) {
        return orderDAO.searchOrdersForAdmin(status, keyword, limit);
    }

    public String exportOrdersCsv(String status, String keyword) throws IOException {
        List<Order> orders = orderDAO.searchOrdersForAdmin(status, keyword, 500);
        StringWriter out = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT.builder()
                .setHeader("Order ID", "User ID", "Customer", "Phone", "Status",
                        "Payment Method", "Payment Status", "Subtotal", "Discount", "Tax",
                        "Shipping", "Total", "Coupon", "Created At")
                .build())) {
            for (Order o : orders) {
                printer.printRecord(
                        o.getOrderId(),
                        o.getUserId(),
                        csvSafe(o.getShippingName()),
                        csvSafe(o.getShippingPhone()),
                        o.getOrderStatus(),
                        o.getPaymentMethod(),
                        o.getPaymentStatus(),
                        String.format("%.2f", o.getSubtotalAmount()),
                        String.format("%.2f", o.getDiscountAmount()),
                        String.format("%.2f", o.getTaxAmount()),
                        String.format("%.2f", o.getShippingAmount()),
                        String.format("%.2f", o.getTotalAmount()),
                        csvSafe(o.getCouponCode()),
                        o.getCreatedAt() != null ? o.getCreatedAt().toString() : ""
                );
            }
        }
        return out.toString();
    }

    /* ---------------- Users Management ---------------- */

    public List<User> listUsers(String keyword, int limit) {
        return userDAO.listAllUsers(keyword, limit);
    }

    public void updateUserAccess(User actingAdmin, int targetUserId, String role, boolean enabled, String ip) {
        User target = userDAO.getUserById(targetUserId);
        if (target == null) {
            throw new NotFoundException("User not found");
        }
        String normalizedRole = role != null ? role.trim().toUpperCase() : "";
        if (!VALID_ROLES.contains(normalizedRole)) {
            throw new ValidationException("Invalid role: " + role);
        }
        if (actingAdmin != null && actingAdmin.getUserId() == targetUserId
                && (!enabled || !"ADMIN".equals(normalizedRole))) {
            throw new ConflictException("You cannot disable or demote your own administrator account");
        }
        userDAO.updateRoleAndStatus(targetUserId, normalizedRole, enabled);
        auditLogService.record(actingAdmin, "UPDATE_USER_ACCESS", "USER", String.valueOf(targetUserId),
                target.getEmail() + " -> role=" + normalizedRole + ", enabled=" + enabled, ip);
    }

    /* ---------------- Helpers ---------------- */

    private void invalidateCatalogCache() {
        if (cacheService != null) {
            cacheService.invalidateAllCatalog();
        }
    }

    private void invalidateProductCache(int productId) {
        if (cacheService != null) {
            cacheService.invalidateProduct(productId);
        }
    }

    private static String validateProductName(String name) {
        String clean = ValidationUtil.trimToNull(name);
        if (clean == null || clean.length() < 2 || clean.length() > 150) {
            throw new ValidationException("Product name must be between 2 and 150 characters");
        }
        return clean;
    }

    private static String toSlug(String input) {
        String base = input.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return base.isEmpty() ? "item" : base;
    }

    private static String csvSafe(String val) {
        if (val == null) {
            return "";
        }
        String trimmed = val.trim();
        if (!trimmed.isEmpty()) {
            char first = trimmed.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                return "'" + trimmed;
            }
        }
        return trimmed;
    }
}
