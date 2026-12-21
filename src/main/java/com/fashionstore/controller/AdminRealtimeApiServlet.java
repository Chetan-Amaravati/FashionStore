package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.ChatMessage;
import com.fashionstore.model.FlashSale;
import com.fashionstore.model.Order;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.model.User;
import com.fashionstore.service.AuditLogService;
import com.fashionstore.service.ChatService;
import com.fashionstore.service.FlashSaleService;
import com.fashionstore.service.InventoryService;
import com.fashionstore.service.OrderService;
import com.fashionstore.websocket.RealtimeHub;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/api/admin/live/*")
public class AdminRealtimeApiServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private OrderService orderService;
    private InventoryService inventoryService;
    private FlashSaleService flashSaleService;
    private ChatService chatService;
    private AuditLogService auditLogService;
    private RealtimeHub realtimeHub;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        orderService = reg.getOrderService();
        inventoryService = reg.getInventoryService();
        flashSaleService = reg.getFlashSaleService();
        chatService = reg.getChatService();
        auditLogService = reg.getAuditLogService();
        realtimeHub = reg.getRealtimeHub();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getPathInfo() != null ? request.getPathInfo() : "";
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        if ("/summary".equals(path)) {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("ordersToday", orderService.getOrdersTodayCount());
            out.put("revenueToday", orderService.getRevenueToday());
            out.put("lowStockCount", inventoryService.countLowStockVariants(5));
            out.put("activeVisitors", realtimeHub.getActiveVisitorCount());
            out.put("recentOrders", orderService.getRecentOrders(10));
            out.put("lowStockVariants", inventoryService.getLowStockVariants(5, 10));
            out.put("conversations", chatService.listAdminConversations());
            MAPPER.writeValue(response.getWriter(), out);
        } else if ("/chat-messages".equals(path)) {
            HttpSession session = request.getSession(false);
            User admin = (User) session.getAttribute("user");
            int convId = parseInt(request.getParameter("conversationId"));
            chatService.markRead(convId, admin, session.getId());
            MAPPER.writeValue(response.getWriter(), Map.of(
                    "messages", chatService.getMessages(convId, admin, session.getId())
            ));
        } else {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            MAPPER.writeValue(response.getWriter(), Map.of("error", "Unknown admin live endpoint"));
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User admin = (User) session.getAttribute("user");
        String path = request.getPathInfo() != null ? request.getPathInfo() : "";

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            JsonNode body = MAPPER.readTree(request.getInputStream());
            switch (path) {
                case "/order-status" -> {
                    int orderId = body.path("orderId").asInt(-1);
                    String status = body.path("status").asText("");
                    String note = body.path("note").asText("");
                    Order updated = orderService.updateOrderStatusByAdmin(orderId, status, note, admin.getUserId());
                    auditLogService.record(admin, "UPDATE_ORDER_STATUS", "ORDER", String.valueOf(orderId),
                            "status=" + updated.getOrderStatus(), request.getRemoteAddr());
                    MAPPER.writeValue(response.getWriter(), Map.of("order", updated));
                }
                case "/variant-stock" -> {
                    int variantId = body.path("variantId").asInt(-1);
                    int stockQuantity = body.path("stockQuantity").asInt(0);
                    ProductVariant updated = inventoryService.updateVariantStockByAdmin(variantId, stockQuantity);
                    auditLogService.record(admin, "UPDATE_VARIANT_STOCK", "VARIANT", String.valueOf(variantId),
                            "stockQuantity=" + updated.getStockQuantity(), request.getRemoteAddr());
                    MAPPER.writeValue(response.getWriter(), Map.of("variant", updated));
                }
                case "/flash-sale" -> {
                    String action = body.path("action").asText("start");
                    if ("end".equalsIgnoreCase(action)) {
                        int flashSaleId = body.path("flashSaleId").asInt(-1);
                        flashSaleService.endFlashSale(flashSaleId);
                        auditLogService.record(admin, "END_FLASH_SALE", "FLASH_SALE", String.valueOf(flashSaleId),
                                "Ended flash sale", request.getRemoteAddr());
                        MAPPER.writeValue(response.getWriter(), Map.of("ended", true));
                    } else {
                        String title = body.path("title").asText("");
                        Integer productId = body.hasNonNull("productId") && body.get("productId").asInt(0) > 0
                                ? body.get("productId").asInt() : null;
                        double discount = body.path("discountPercent").asDouble(15.0);
                        int duration = body.path("durationMinutes").asInt(60);
                        FlashSale created = flashSaleService.startFlashSale(title, productId, discount, duration);
                        auditLogService.record(admin, "START_FLASH_SALE", "FLASH_SALE", String.valueOf(created.getFlashSaleId()),
                                title + " (-" + discount + "%)", request.getRemoteAddr());
                        MAPPER.writeValue(response.getWriter(), Map.of("flashSale", created));
                    }
                }
                case "/chat-reply" -> {
                    int convId = body.path("conversationId").asInt(-1);
                    String msg = body.path("body").asText("");
                    ChatMessage saved = chatService.sendMessage(convId, admin, session.getId(), msg);
                    MAPPER.writeValue(response.getWriter(), Map.of("message", saved));
                }
                default -> writeError(response, HttpServletResponse.SC_NOT_FOUND, "Unknown admin live endpoint");
            }
        } catch (ValidationException ex) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (NotFoundException ex) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, ex.getMessage());
        }
    }

    private static void writeError(HttpServletResponse response, int status, String msg) throws IOException {
        response.setStatus(status);
        MAPPER.writeValue(response.getWriter(), Map.of("error", msg));
    }

    private static int parseInt(String raw) {
        try {
            return raw != null ? Integer.parseInt(raw.trim()) : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
