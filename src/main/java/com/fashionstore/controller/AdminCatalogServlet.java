package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.User;
import com.fashionstore.service.AdminService;
import com.fashionstore.service.CatalogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/admin/catalog")
public class AdminCatalogServlet extends HttpServlet {

    private AdminService adminService;
    private CatalogService catalogService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        adminService = reg.getAdminService();
        catalogService = reg.getCatalogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("categories", catalogService.getAllCategories());
        request.setAttribute("sizes", catalogService.getAllSizes());
        request.setAttribute("colors", catalogService.getAllColors());
        request.setAttribute("coupons", adminService.listCoupons());
        request.getRequestDispatcher("/WEB-INF/views/admin/catalog.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User admin = (User) session.getAttribute("user");
        String action = request.getParameter("action");
        String ip = request.getRemoteAddr();

        try {
            switch (action != null ? action : "") {
                case "create_category" -> {
                    adminService.createCategory(admin, request.getParameter("categoryName"), ip);
                    session.setAttribute("flashSuccess", "Category created");
                }
                case "delete_category" -> {
                    adminService.deleteCategory(admin, parseInt(request.getParameter("categoryId")), ip);
                    session.setAttribute("flashSuccess", "Category deleted");
                }
                case "create_size" -> {
                    adminService.createSize(admin, request.getParameter("sizeName"), ip);
                    session.setAttribute("flashSuccess", "Size added");
                }
                case "delete_size" -> {
                    adminService.deleteSize(admin, parseInt(request.getParameter("sizeId")), ip);
                    session.setAttribute("flashSuccess", "Size deleted");
                }
                case "create_color" -> {
                    adminService.createColor(admin, request.getParameter("colorName"), request.getParameter("hexCode"), ip);
                    session.setAttribute("flashSuccess", "Color added");
                }
                case "delete_color" -> {
                    adminService.deleteColor(admin, parseInt(request.getParameter("colorId")), ip);
                    session.setAttribute("flashSuccess", "Color deleted");
                }
                case "create_coupon" -> {
                    adminService.createCoupon(
                            admin,
                            request.getParameter("code"),
                            request.getParameter("discountType"),
                            parseDouble(request.getParameter("discountValue"), 0),
                            parseDouble(request.getParameter("minOrderAmount"), 0),
                            parseNullableDouble(request.getParameter("maxDiscount")),
                            parseNullableInt(request.getParameter("usageLimit")),
                            ip
                    );
                    session.setAttribute("flashSuccess", "Coupon created");
                }
                case "toggle_coupon" -> {
                    adminService.toggleCoupon(admin, parseInt(request.getParameter("couponId")),
                            Boolean.parseBoolean(request.getParameter("active")), ip);
                    session.setAttribute("flashSuccess", "Coupon updated");
                }
                case "delete_coupon" -> {
                    adminService.deleteCoupon(admin, parseInt(request.getParameter("couponId")), ip);
                    session.setAttribute("flashSuccess", "Coupon deleted");
                }
                default -> session.setAttribute("flashError", "Unknown catalog action");
            }
        } catch (RuntimeException ex) {
            session.setAttribute("flashError", ex.getMessage());
        }
        response.sendRedirect(request.getContextPath() + "/admin/catalog");
    }

    private static int parseInt(String s) {
        try {
            return s != null ? Integer.parseInt(s.trim()) : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private static double parseDouble(String s, double def) {
        try {
            return (s != null && !s.isBlank()) ? Double.parseDouble(s.trim()) : def;
        } catch (NumberFormatException ex) {
            return def;
        }
    }

    private static Double parseNullableDouble(String s) {
        try {
            return (s != null && !s.isBlank()) ? Double.parseDouble(s.trim()) : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Integer parseNullableInt(String s) {
        try {
            return (s != null && !s.isBlank()) ? Integer.parseInt(s.trim()) : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
