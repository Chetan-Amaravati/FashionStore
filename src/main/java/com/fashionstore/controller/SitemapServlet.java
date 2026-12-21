package com.fashionstore.controller;

import com.fashionstore.config.AppConfig;
import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Category;
import com.fashionstore.model.Product;
import com.fashionstore.service.CatalogService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;

/**
 * Generates an XML sitemap dynamically from active categories and products.
 */
@WebServlet("/sitemap.xml")
public class SitemapServlet extends HttpServlet {

    private CatalogService catalogService;

    @Override
    public void init() {
        catalogService = ServiceRegistry.from(getServletContext()).getCatalogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/xml; charset=UTF-8");
        String baseUrl = AppConfig.getAppBaseUrl().replaceAll("/+$", "");
        String today = LocalDate.now().toString();

        List<Category> categories = catalogService.getAllCategories();
        List<Product> products = catalogService.getAllProducts();

        PrintWriter w = response.getWriter();
        w.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        w.println("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
        writeUrl(w, baseUrl + "/home", today, "daily", "1.0");
        writeUrl(w, baseUrl + "/products", today, "daily", "0.9");
        for (Category c : categories) {
            writeUrl(w, baseUrl + "/products?category=" + escapeXml(c.getSlug()), today, "daily", "0.8");
        }
        for (Product p : products) {
            writeUrl(w, baseUrl + p.getSeoPath(), today, "weekly", "0.7");
        }
        w.println("</urlset>");
    }

    private static void writeUrl(PrintWriter w, String loc, String lastmod, String changefreq, String priority) {
        w.println("  <url>");
        w.println("    <loc>" + escapeXml(loc) + "</loc>");
        w.println("    <lastmod>" + lastmod + "</lastmod>");
        w.println("    <changefreq>" + changefreq + "</changefreq>");
        w.println("    <priority>" + priority + "</priority>");
        w.println("  </url>");
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
