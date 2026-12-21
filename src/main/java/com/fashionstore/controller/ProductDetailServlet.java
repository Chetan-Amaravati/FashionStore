package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.FlashSale;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductImage;
import com.fashionstore.model.ProductReview;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.User;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.FlashSaleService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.RecentlyViewedService;
import com.fashionstore.service.ReviewService;
import com.fashionstore.service.WishlistService;
import com.fashionstore.websocket.RealtimeHub;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

@WebServlet("/product/*")
public class ProductDetailServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private CatalogService catalogService;
    private InventoryService inventoryService;
    private OrderService orderService;
    private FlashSaleService flashSaleService;
    private RealtimeHub realtimeHub;
    private ReviewService reviewService;
    private WishlistService wishlistService;
    private RecentlyViewedService recentlyViewedService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        catalogService = reg.getCatalogService();
        inventoryService = reg.getInventoryService();
        orderService = reg.getOrderService();
        flashSaleService = reg.getFlashSaleService();
        realtimeHub = reg.getRealtimeHub();
        reviewService = reg.getReviewService();
        wishlistService = reg.getWishlistService();
        recentlyViewedService = reg.getRecentlyViewedService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int productId = parseProductId(request.getPathInfo(), request.getParameter("id"));
        if (productId <= 0) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Product product = catalogService.getProductById(productId);
        if (product == null || !product.isActive()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        List<ProductImage> images = catalogService.getProductImages(productId);
        List<ProductVariant> variants = inventoryService.getVariantsByProduct(productId);
        List<Product> related = catalogService.getRelatedProducts(productId, product.getCategoryId(), 4);
        List<ProductReview> reviews = reviewService.getReviews(productId);
        int bought24h = orderService.getBoughtLast24Hours(productId);
        int activeViewers = Math.max(1, realtimeHub.getProductViewerCount(productId));
        FlashSale activeFlashSale = flashSaleService.getActiveSaleForProduct(productId).orElse(null);

        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        boolean inWishlist = false;
        boolean canReview = false;
        List<Product> recentlyViewed = List.of();
        if (user != null) {
            recentlyViewedService.recordView(user.getUserId(), productId);
            inWishlist = wishlistService.isInWishlist(user.getUserId(), productId);
            canReview = reviewService.canUserReview(user.getUserId(), productId);
            recentlyViewed = recentlyViewedService.getRecentlyViewed(user.getUserId(), productId, 4);
        }

        request.setAttribute("product", product);
        request.setAttribute("images", images);
        request.setAttribute("variants", variants);
        request.setAttribute("variantsJson", MAPPER.writeValueAsString(variants));
        request.setAttribute("relatedProducts", related);
        request.setAttribute("reviews", reviews);
        request.setAttribute("bought24h", bought24h);
        request.setAttribute("activeViewers", activeViewers);
        request.setAttribute("activeFlashSale", activeFlashSale);
        request.setAttribute("inWishlist", inWishlist);
        request.setAttribute("canReview", canReview);
        request.setAttribute("recentlyViewed", recentlyViewed);

        request.getRequestDispatcher("/WEB-INF/views/product-detail.jsp").forward(request, response);
    }

    private static int parseProductId(String pathInfo, String queryId) {
        if (pathInfo != null && pathInfo.length() > 1) {
            String segment = pathInfo.substring(1);
            int slash = segment.indexOf('/');
            if (slash >= 0) {
                segment = segment.substring(0, slash);
            }
            int dash = segment.indexOf('-');
            String idPart = dash > 0 ? segment.substring(0, dash) : segment;
            try {
                return Integer.parseInt(idPart);
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }
        if (queryId != null && !queryId.isBlank()) {
            try {
                return Integer.parseInt(queryId.trim());
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }
        return -1;
    }
}
