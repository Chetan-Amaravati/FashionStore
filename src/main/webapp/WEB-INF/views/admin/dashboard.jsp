<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <meta name="csrf-token" content="${fn:escapeXml(_csrfToken)}" />
    <title>Admin Live Dashboard — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}"
      data-auth="${not empty sessionScope.user}"
      data-admin="${not empty sessionScope.user and sessionScope.user.admin}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<main class="container admin-live-page" id="admin-live-root">
    <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;margin-bottom:24px;">
        <div>
            <h2>Admin Live Control Center</h2>
            <p style="color:#6b7280;font-size:14px;">
                Signed in as <c:out value="${sessionScope.user.email}" /> · Real-time telemetry &amp; operations
            </p>
        </div>
        <div style="display:flex;gap:10px;flex-wrap:wrap;">
            <a href="${pageContext.request.contextPath}/products" class="btn btn-gold btn-sm">View Storefront</a>
        </div>
    </div>

    <!-- KPI Cards -->
    <div class="admin-kpi-grid">
        <div class="admin-kpi-card">
            <span>Orders Today</span>
            <h3 id="kpi-orders-today"><c:out value="${ordersToday}" /></h3>
        </div>
        <div class="admin-kpi-card">
            <span>Revenue Today</span>
            <h3 id="kpi-revenue-today">₹ <fmt:formatNumber value="${revenueToday}" minFractionDigits="2" maxFractionDigits="2" /></h3>
        </div>
        <div class="admin-kpi-card">
            <span>Low-Stock Variants (&le;5)</span>
            <h3 id="kpi-low-stock"><c:out value="${lowStockCount}" /></h3>
        </div>
        <div class="admin-kpi-card">
            <span>Live Visitors Online</span>
            <h3 id="kpi-active-visitors"><c:out value="${activeVisitors}" /></h3>
        </div>
        <div class="admin-kpi-card">
            <span>Catalog Products</span>
            <h3><c:out value="${productCount}" /></h3>
        </div>
        <div class="admin-kpi-card">
            <span>Categories</span>
            <h3><c:out value="${categoryCount}" /></h3>
        </div>
    </div>

    <!-- Live Revenue Chart + Flash Sale Launcher -->
    <div class="admin-grid-2">
        <div class="admin-panel-card">
            <h3 style="margin-bottom:14px;">Live Order Value Stream</h3>
            <canvas id="admin-live-chart" aria-label="Live order revenue chart"></canvas>
        </div>

        <div class="admin-panel-card">
            <h3 style="margin-bottom:14px;">Flash Sale Studio</h3>
            <form id="admin-flash-sale-form" style="display:grid;gap:10px;">
                <input type="text" name="title" placeholder="Flash Sale Title (e.g. Evening Velvet Drop)" required
                       style="padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;" />
                <div style="display:grid;grid-template-columns:1fr 110px 110px;gap:8px;">
                    <select name="productId" style="padding:9px 10px;border:1px solid var(--border-light);border-radius:8px;">
                        <option value="">All Store Products</option>
                        <c:forEach var="prod" items="${allProducts}">
                            <option value="${prod.productId}"><c:out value="${prod.name}" /></option>
                        </c:forEach>
                    </select>
                    <input type="number" name="discountPercent" value="20" min="1" max="80" placeholder="% Off" required
                           style="padding:9px 10px;border:1px solid var(--border-light);border-radius:8px;" />
                    <input type="number" name="durationMinutes" value="60" min="1" max="1440" placeholder="Minutes" required
                           style="padding:9px 10px;border:1px solid var(--border-light);border-radius:8px;" />
                </div>
                <button type="submit" class="btn btn-gold btn-sm">Launch Live Flash Sale</button>
            </form>

            <div id="admin-flash-sales-list" style="margin-top:14px;">
                <c:forEach var="fs" items="${activeFlashSales}">
                    <div class="flash-sale-admin-row" data-flash-sale-id="${fs.flashSaleId}">
                        <span>
                            <c:out value="${fs.title}" />
                            (-<fmt:formatNumber value="${fs.discountPercent}" maxFractionDigits="0" />%)
                        </span>
                        <button type="button" class="btn-remove js-end-flash-sale">End Now</button>
                    </div>
                </c:forEach>
            </div>
        </div>
    </div>

    <!-- Recent Orders Live Queue -->
    <div class="admin-panel-card" style="margin-bottom:24px;">
        <h3 style="margin-bottom:14px;">Live Orders &amp; Fulfillment</h3>
        <table class="cart-table">
            <thead>
            <tr>
                <th>Order #</th>
                <th>Customer</th>
                <th>Total</th>
                <th>Current Status</th>
                <th>Update Status</th>
            </tr>
            </thead>
            <tbody id="admin-recent-orders-body">
            <c:choose>
                <c:when test="${not empty recentOrders}">
                    <c:forEach var="ord" items="${recentOrders}">
                        <tr data-order-id="${ord.orderId}" data-total="${ord.totalAmount}">
                            <td data-label="Order #"><strong>#<c:out value="${ord.orderId}" /></strong></td>
                            <td data-label="Customer"><c:out value="${not empty ord.shippingName ? ord.shippingName : 'Customer'}" /></td>
                            <td data-label="Total">₹ <fmt:formatNumber value="${ord.totalAmount}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td data-label="Status">
                                <span class="status-pill ${fn:escapeXml(ord.orderStatus)}"><c:out value="${ord.orderStatus}" /></span>
                            </td>
                            <td data-label="Update Status">
                                <div class="admin-inline-actions">
                                    <select class="admin-status-select" aria-label="Status for order ${ord.orderId}">
                                        <option value="PLACED" ${ord.orderStatus == 'PLACED' ? 'selected' : ''}>PLACED</option>
                                        <option value="PAID" ${ord.orderStatus == 'PAID' ? 'selected' : ''}>PAID</option>
                                        <option value="PACKED" ${ord.orderStatus == 'PACKED' ? 'selected' : ''}>PACKED</option>
                                        <option value="SHIPPED" ${ord.orderStatus == 'SHIPPED' ? 'selected' : ''}>SHIPPED</option>
                                        <option value="OUT_FOR_DELIVERY" ${ord.orderStatus == 'OUT_FOR_DELIVERY' ? 'selected' : ''}>OUT_FOR_DELIVERY</option>
                                        <option value="DELIVERED" ${ord.orderStatus == 'DELIVERED' ? 'selected' : ''}>DELIVERED</option>
                                        <option value="CANCELLED" ${ord.orderStatus == 'CANCELLED' ? 'selected' : ''}>CANCELLED</option>
                                    </select>
                                    <button type="button" class="btn btn-gold btn-sm js-admin-order-status-btn">Update</button>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <tr class="admin-empty-row"><td colspan="5" style="text-align:center;color:#777;">No orders placed yet. New orders will stream in here automatically.</td></tr>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>

    <!-- Low Stock Variants + Support Chat Inbox -->
    <div class="admin-grid-2">
        <div class="admin-panel-card">
            <h3 style="margin-bottom:14px;">Low-Stock &amp; Variant Stock Control</h3>
            <table class="cart-table">
                <thead>
                <tr>
                    <th>Product</th>
                    <th>Variant</th>
                    <th>Stock</th>
                </tr>
                </thead>
                <tbody id="admin-low-stock-body">
                <c:forEach var="v" items="${lowStockVariants}">
                    <tr data-variant-id="${v.variantId}">
                        <td data-label="Product">
                            <c:out value="${not empty productNames[v.productId] ? productNames[v.productId] : 'Product'}" />
                        </td>
                        <td data-label="Variant">
                            <c:out value="${v.sizeName}" /> / <c:out value="${v.colorName}" />
                        </td>
                        <td data-label="Stock">
                            <div class="admin-inline-actions">
                                <input type="number" class="admin-stock-input js-admin-stock-input"
                                       value="${v.stockQuantity}" min="0" max="9999" style="width:76px;" />
                                <button type="button" class="btn btn-gold btn-sm js-admin-stock-save-btn">Save</button>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>

        <div class="admin-panel-card">
            <h3 style="margin-bottom:14px;">Live Customer Support Inbox</h3>
            <div class="admin-inbox-layout">
                <div id="admin-chat-list" class="admin-conv-list">
                    <c:choose>
                        <c:when test="${not empty conversations}">
                            <c:forEach var="conv" items="${conversations}">
                                <button type="button" class="admin-conv-item" data-conversation-id="${conv.conversationId}">
                                    <strong><c:out value="${conv.customerName}" /></strong>
                                    <c:if test="${conv.unreadForAdmin > 0}">
                                        <span class="cart-badge conv-unread-badge"><c:out value="${conv.unreadForAdmin}" /></span>
                                    </c:if>
                                    <div class="conv-preview"><c:out value="${conv.lastMessagePreview}" /></div>
                                </button>
                            </c:forEach>
                        </c:when>
                        <c:otherwise>
                            <div style="font-size:13px;color:#777;">No active conversations yet.</div>
                        </c:otherwise>
                    </c:choose>
                </div>

                <div style="display:flex;flex-direction:column;">
                    <div id="admin-chat-thread" class="chat-messages" style="height:260px;border:1px solid var(--border-light);border-radius:10px;"></div>
                    <div id="admin-chat-typing" class="chat-typing">Customer is typing...</div>
                    <form id="admin-chat-reply-form" class="chat-input-row" style="padding:10px 0 0;border:none;">
                        <input type="text" id="admin-chat-reply-input" placeholder="Reply to customer..." maxlength="1500" />
                        <button type="submit" class="btn btn-gold btn-sm">Reply</button>
                    </form>
                </div>
            </div>
        </div>
    </div>
</main>

<script src="${pageContext.request.contextPath}/assets/js/admin-live.js" defer></script>
</body>
</html>
