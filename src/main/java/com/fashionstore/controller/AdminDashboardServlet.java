package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.Product;
import com.fashionstore.service.CatalogService;
import com.fashionstore.service.ChatService;
import com.fashionstore.service.FlashSaleService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.OrderService;
import com.fashionstore.websocket.RealtimeHub;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet(urlPatterns = {"/admin", "/admin/dashboard"})
public class AdminDashboardServlet extends HttpServlet {

    private CatalogService catalogService;
    private OrderService orderService;
    private InventoryService inventoryService;
    private FlashSaleService flashSaleService;
    private ChatService chatService;
    private RealtimeHub realtimeHub;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        catalogService = reg.getCatalogService();
        orderService = reg.getOrderService();
        inventoryService = reg.getInventoryService();
        flashSaleService = reg.getFlashSaleService();
        chatService = reg.getChatService();
        realtimeHub = reg.getRealtimeHub();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<Product> allProducts = catalogService.getAllProducts();
        Map<Integer, String> productNames = new LinkedHashMap<>();
        for (Product p : allProducts) {
            productNames.put(p.getProductId(), p.getName());
        }

        request.setAttribute("productCount", allProducts.size());
        request.setAttribute("categoryCount", catalogService.getAllCategories().size());
        request.setAttribute("allProducts", allProducts);
        request.setAttribute("productNames", productNames);
        request.setAttribute("ordersToday", orderService.getOrdersTodayCount());
        request.setAttribute("revenueToday", orderService.getRevenueToday());
        request.setAttribute("lowStockCount", inventoryService.countLowStockVariants(5));
        request.setAttribute("lowStockVariants", inventoryService.getLowStockVariants(5, 12));
        request.setAttribute("recentOrders", orderService.getRecentOrders(12));
        request.setAttribute("activeVisitors", realtimeHub.getActiveVisitorCount());
        request.setAttribute("activeFlashSales", flashSaleService.getActiveSales());
        request.setAttribute("conversations", chatService.listAdminConversations());
        request.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp").forward(request, response);
    }
}
