package com.fashionstore.service;

import com.fashionstore.dao.AdminAuditLogDAO;
import com.fashionstore.dao.CategoryDAO;
import com.fashionstore.dao.ColorDAO;
import com.fashionstore.dao.CouponDAO;
import com.fashionstore.dao.OrderDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.dao.SizeDAO;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.Category;
import com.fashionstore.model.Color;
import com.fashionstore.model.Coupon;
import com.fashionstore.model.Order;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.Size;
import com.fashionstore.model.User;
import com.fashionstore.util.ImageStorageUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private ProductDAO productDAO;
    @Mock private ProductVariantDAO variantDAO;
    @Mock private CategoryDAO categoryDAO;
    @Mock private SizeDAO sizeDAO;
    @Mock private ColorDAO colorDAO;
    @Mock private CouponDAO couponDAO;
    @Mock private UserDAO userDAO;
    @Mock private OrderDAO orderDAO;
    @Mock private InventoryService inventoryService;
    @Mock private AdminAuditLogDAO auditLogDAO;

    private AuditLogService auditLogService;
    private AdminService adminService;
    private User admin;

    @BeforeEach
    void setUp() {
        auditLogService = new AuditLogService(auditLogDAO);
        adminService = new AdminService(
                productDAO, variantDAO, categoryDAO, sizeDAO, colorDAO, couponDAO,
                userDAO, orderDAO, inventoryService, auditLogService);
        admin = new User();
        admin.setUserId(1);
        admin.setEmail("admin@fashionstore.local");
        admin.setRole("ADMIN");
    }

    @Test
    void createProductValidatesCategoryAndLogsAudit() {
        Category cat = new Category();
        cat.setCategoryId(2);
        cat.setCategoryName("Women");
        when(categoryDAO.getCategoryById(2)).thenReturn(Optional.of(cat));
        when(productDAO.createProduct(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setProductId(55);
            return p;
        });

        Product created = adminService.createProduct(admin, "Cashmere Stole", "Soft weave", 2999.0, 2,
                "/uploads/prod_123.jpg", true, true, "127.0.0.1");

        assertEquals(55, created.getProductId());
        assertEquals("cashmere-stole", created.getSlug());
        verify(auditLogDAO).record(argThat(a ->
                "CREATE_PRODUCT".equals(a.getAction()) && "55".equals(a.getEntityId())));
    }

    @Test
    void preventsAdminSelfLockout() {
        when(userDAO.getUserById(1)).thenReturn(admin);
        assertThrows(ConflictException.class,
                () -> adminService.updateUserAccess(admin, 1, "ADMIN", false, "127.0.0.1"));
        assertThrows(ConflictException.class,
                () -> adminService.updateUserAccess(admin, 1, "CUSTOMER", true, "127.0.0.1"));
    }

    @Test
    void bulkCsvImportCreatesProductAndVariants() throws IOException {
        String csv = "\uFEFFname,description,price,category,image_url,size,color,stock,featured\n"
                   + "Alpine Wool Coat,Winter tailoring,5499,Men,men.jpg,L,Charcoal,8,true\n"
                   + "Alpine Wool Coat,Winter tailoring,5499,Men,men.jpg,M,Navy,6,true\n";

        Category men = new Category();
        men.setCategoryId(1);
        men.setCategoryName("Men");
        when(categoryDAO.getCategoryByName("Men")).thenReturn(Optional.of(men));
        when(productDAO.createProduct(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setProductId(77);
            return p;
        });
        when(sizeDAO.getSizeByName("L")).thenReturn(Optional.of(new Size(3, "L")));
        when(sizeDAO.getSizeByName("M")).thenReturn(Optional.of(new Size(2, "M")));
        when(colorDAO.getColorByName("Charcoal")).thenReturn(Optional.of(new Color(6, "Charcoal", "#36454F")));
        when(colorDAO.getColorByName("Navy")).thenReturn(Optional.of(new Color(2, "Navy", "#1E3A5F")));
        when(variantDAO.upsertVariant(anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(new ProductVariant());

        AdminService.CsvImportResult result = adminService.importProductsCsv(
                admin, new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)), "127.0.0.1");

        assertEquals(1, result.productsCreated());
        assertEquals(2, result.variantsUpserted());
        assertTrue(result.errors().isEmpty());
        verify(auditLogDAO).record(argThat(a -> "IMPORT_CSV".equals(a.getAction())));
    }

    @Test
    void exportOrdersCsvSanitizesFormulaPrefixes() throws IOException {
        Order o = new Order();
        o.setOrderId(9);
        o.setUserId(4);
        o.setShippingName("=CMD('calc')");
        o.setShippingPhone("+919999999999");
        o.setOrderStatus("PLACED");
        o.setPaymentMethod("COD");
        o.setPaymentStatus("PENDING");
        o.setTotalAmount(1999.0);
        when(orderDAO.searchOrdersForAdmin(null, null, 500)).thenReturn(List.of(o));

        String csv = adminService.exportOrdersCsv(null, null);
        assertTrue(csv.contains("'=CMD('calc')"));
        assertTrue(csv.contains("'+919999999999"));
    }

    @Test
    void rejectsFakeImageUploadBytes() {
        byte[] malicious = "<svg><script>alert(1)</script></svg>".getBytes(StandardCharsets.UTF_8);
        assertThrows(ValidationException.class, () -> ImageStorageUtil.storeUploadedImage(
                new ByteArrayInputStream(malicious), "image/jpeg", malicious.length));
    }

    @Test
    void createCouponValidatesCodeAndPersists() {
        when(couponDAO.create(any(Coupon.class))).thenAnswer(inv -> {
            Coupon c = inv.getArgument(0);
            c.setCouponId(4);
            return c;
        });
        Coupon saved = adminService.createCoupon(admin, "diwali25", "PERCENT", 25, 1500, 800.0, 50, "127.0.0.1");
        assertEquals("DIWALI25", saved.getCode());
        assertEquals("PERCENT", saved.getDiscountType());
    }

    @Test
    void adminManagesProductsCategoriesSizesColorsAndUsers() {
        Product existing = new Product(12, "Linen Jacket", "Light", 3200.0, 1, "men.jpg");
        Category cat = new Category(1, "Men");
        when(productDAO.getProductById(12)).thenReturn(existing);
        when(categoryDAO.getCategoryById(1)).thenReturn(Optional.of(cat));
        when(productDAO.setProductActive(12, false)).thenReturn(true);
        when(variantDAO.deleteVariant(40)).thenReturn(true);
        when(categoryDAO.create("Resort", "resort")).thenReturn(new Category(9, "Resort"));
        when(sizeDAO.create("4XL")).thenReturn(new Size(8, "4XL"));
        when(colorDAO.create("Moss", "#4A5D23")).thenReturn(new Color(9, "Moss", "#4A5D23"));
        when(couponDAO.setActive(4, false)).thenReturn(true);
        when(couponDAO.delete(4)).thenReturn(true);

        User customer = new User();
        customer.setUserId(8);
        customer.setEmail("c@example.com");
        customer.setRole("CUSTOMER");
        when(userDAO.getUserById(8)).thenReturn(customer);

        adminService.updateProduct(admin, 12, "Updated Jacket", "Refreshed", 3500.0, 1, "men.jpg", true, true, "127.0.0.1");
        adminService.setProductActive(admin, 12, false, "127.0.0.1");
        adminService.deleteVariant(admin, 40, "127.0.0.1");
        assertEquals("Resort", adminService.createCategory(admin, "Resort", "127.0.0.1").getCategoryName());
        assertEquals("4XL", adminService.createSize(admin, "4xl", "127.0.0.1").getSizeName());
        assertEquals("#4A5D23", adminService.createColor(admin, "Moss", "#4a5d23", "127.0.0.1").getHexCode());
        adminService.toggleCoupon(admin, 4, false, "127.0.0.1");
        adminService.deleteCoupon(admin, 4, "127.0.0.1");
        adminService.updateUserAccess(admin, 8, "ADMIN", true, "127.0.0.1");

        verify(userDAO).updateRoleAndStatus(8, "ADMIN", true);
    }
}
