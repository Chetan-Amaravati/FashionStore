package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.User;
import com.fashionstore.service.AdminService;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.util.ImageStorageUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

@WebServlet("/admin/products")
@MultipartConfig(
        fileSizeThreshold = 64 * 1024,
        maxFileSize = 5 * 1024 * 1024,
        maxRequestSize = 10 * 1024 * 1024
)
public class AdminProductsServlet extends HttpServlet {

    private AdminService adminService;
    private CatalogService catalogService;
    private InventoryService inventoryService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        adminService = reg.getAdminService();
        catalogService = reg.getCatalogService();
        inventoryService = reg.getInventoryService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("template".equalsIgnoreCase(request.getParameter("action"))) {
            response.setContentType("text/csv; charset=UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename=\"products-import-template.csv\"");
            PrintWriter w = response.getWriter();
            w.println("name,description,price,category,image_url,size,color,stock,featured");
            w.println("\"Merino Atelier Sweater\",\"Fine merino crewneck sweater\",3499.00,\"Men\",\"men-shirt.jpg\",\"M\",\"Navy\",14,true");
            w.println("\"Merino Atelier Sweater\",\"Fine merino crewneck sweater\",3499.00,\"Men\",\"men-shirt.jpg\",\"L\",\"Black\",9,true");
            return;
        }

        List<Product> products = adminService.listProductsForAdmin();
        request.setAttribute("products", products);
        request.setAttribute("categories", catalogService.getAllCategories());
        request.setAttribute("sizes", catalogService.getAllSizes());
        request.setAttribute("colors", catalogService.getAllColors());

        int editId = parseInt(request.getParameter("editId"));
        if (editId > 0) {
            Product editProduct = catalogService.getProductById(editId);
            if (editProduct != null) {
                List<ProductVariant> variants = inventoryService.getVariantsByProduct(editId);
                request.setAttribute("editProduct", editProduct);
                request.setAttribute("editVariants", variants);
            }
        }

        request.getRequestDispatcher("/WEB-INF/views/admin/products.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User admin = (User) session.getAttribute("user");
        String action = param(request, "action");
        String redirect = request.getContextPath() + "/admin/products";

        try {
            switch (action) {
                case "create_product" -> {
                    String uploadedUrl = extractUploadedImage(request);
                    String fallbackImg = param(request, "imageUrl");
                    String imgUrl = uploadedUrl != null ? uploadedUrl : fallbackImg;
                    Product created = adminService.createProduct(
                            admin,
                            param(request, "name"),
                            param(request, "description"),
                            parseDouble(param(request, "price")),
                            parseInt(param(request, "categoryId")),
                            imgUrl,
                            "on".equalsIgnoreCase(param(request, "featured")) || "true".equalsIgnoreCase(param(request, "featured")),
                            true,
                            request.getRemoteAddr()
                    );
                    int initSizeId = parseInt(param(request, "sizeId"));
                    int initColorId = parseInt(param(request, "colorId"));
                    int initStock = Math.max(0, parseInt(param(request, "initialStock")));
                    if (initSizeId > 0 && initColorId > 0) {
                        adminService.saveVariant(admin, created.getProductId(), initSizeId, initColorId, initStock, request.getRemoteAddr());
                    }
                    session.setAttribute("flashSuccess", "Created product #" + created.getProductId() + ": " + created.getName());
                    redirect += "?editId=" + created.getProductId();
                }
                case "update_product" -> {
                    int productId = parseInt(param(request, "productId"));
                    String uploadedUrl = extractUploadedImage(request);
                    String textImg = param(request, "imageUrl");
                    String finalImg = uploadedUrl != null ? uploadedUrl : textImg;
                    Product updated = adminService.updateProduct(
                            admin,
                            productId,
                            param(request, "name"),
                            param(request, "description"),
                            parseDouble(param(request, "price")),
                            parseInt(param(request, "categoryId")),
                            finalImg,
                            "on".equalsIgnoreCase(param(request, "featured")) || "true".equalsIgnoreCase(param(request, "featured")),
                            "on".equalsIgnoreCase(param(request, "active")) || "true".equalsIgnoreCase(param(request, "active")),
                            request.getRemoteAddr()
                    );
                    session.setAttribute("flashSuccess", "Updated product #" + updated.getProductId());
                    redirect += "?editId=" + updated.getProductId();
                }
                case "toggle_active" -> {
                    int productId = parseInt(param(request, "productId"));
                    boolean active = Boolean.parseBoolean(param(request, "active"));
                    adminService.setProductActive(admin, productId, active, request.getRemoteAddr());
                    session.setAttribute("flashSuccess", "Product #" + productId + (active ? " activated" : " archived"));
                }
                case "save_variant" -> {
                    int productId = parseInt(param(request, "productId"));
                    int sizeId = parseInt(param(request, "sizeId"));
                    int colorId = parseInt(param(request, "colorId"));
                    int stock = parseInt(param(request, "stockQuantity"));
                    adminService.saveVariant(admin, productId, sizeId, colorId, stock, request.getRemoteAddr());
                    session.setAttribute("flashSuccess", "Variant stock saved for product #" + productId);
                    redirect += "?editId=" + productId;
                }
                case "delete_variant" -> {
                    int productId = parseInt(param(request, "productId"));
                    int variantId = parseInt(param(request, "variantId"));
                    adminService.deleteVariant(admin, variantId, request.getRemoteAddr());
                    session.setAttribute("flashSuccess", "Variant removed");
                    redirect += "?editId=" + productId;
                }
                case "import_csv" -> {
                    Part csvPart = request.getPart("csvFile");
                    if (csvPart == null || csvPart.getSize() == 0) {
                        throw new com.fashionstore.exception.ValidationException("Please select a CSV file to import");
                    }
                    AdminService.CsvImportResult res = adminService.importProductsCsv(
                            admin, csvPart.getInputStream(), request.getRemoteAddr());
                    String msg = "CSV import finished: " + res.productsCreated() + " product(s), "
                            + res.variantsUpserted() + " variant(s)";
                    if (!res.errors().isEmpty()) {
                        msg += " (" + res.errors().size() + " row error(s): " + res.errors().get(0) + ")";
                    }
                    session.setAttribute("flashSuccess", msg);
                }
                default -> session.setAttribute("flashError", "Unknown action");
            }
        } catch (RuntimeException ex) {
            session.setAttribute("flashError", ex.getMessage());
        }
        response.sendRedirect(redirect);
    }

    private String extractUploadedImage(HttpServletRequest request) throws IOException, ServletException {
        String ct = request.getContentType();
        if (ct == null || !ct.toLowerCase().startsWith("multipart/form-data")) {
            return null;
        }
        Part filePart = request.getPart("imageFile");
        if (filePart == null || filePart.getSize() <= 0) {
            return null;
        }
        ImageStorageUtil.StoredImage stored = ImageStorageUtil.storeUploadedImage(
                filePart.getInputStream(), filePart.getContentType(), filePart.getSize());
        return stored.primaryUrl();
    }

    private static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v != null ? v.trim() : "";
    }

    private static int parseInt(String raw) {
        try {
            return (raw != null && !raw.isBlank()) ? Integer.parseInt(raw.trim()) : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private static double parseDouble(String raw) {
        try {
            return (raw != null && !raw.isBlank()) ? Double.parseDouble(raw.trim()) : -1.0;
        } catch (NumberFormatException ex) {
            return -1.0;
        }
    }
}
