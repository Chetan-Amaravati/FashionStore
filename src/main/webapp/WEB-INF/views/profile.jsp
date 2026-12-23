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
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg" />
    <title>My Profile — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/profile.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/footer.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}" data-auth="${not empty sessionScope.user}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<c:set var="u" value="${not empty profileUser ? profileUser : sessionScope.user}" />

<main class="container" style="padding:48px 24px 80px;">
    <c:if test="${not empty sessionScope.flashSuccess}">
        <div style="background:#ecfdf5;color:#065f46;padding:12px 16px;border-radius:8px;font-size:14px;margin-bottom:20px;text-align:center;border:1px solid #a7f3d0;">
            <c:out value="${sessionScope.flashSuccess}" />
        </div>
        <c:remove var="flashSuccess" scope="session" />
    </c:if>
    <c:if test="${not empty sessionScope.flashError}">
        <div style="background:#fef2f2;color:#c0392b;padding:12px 16px;border-radius:8px;font-size:14px;margin-bottom:20px;text-align:center;border:1px solid #fecaca;">
            <c:out value="${sessionScope.flashError}" />
        </div>
        <c:remove var="flashError" scope="session" />
    </c:if>

    <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(320px,1fr));gap:28px;align-items:start;">
        <!-- Account Card -->
        <div class="profile-card" style="max-width:none;padding:36px;">
            <div class="profile-header">
                <div class="profile-avatar">
                    <c:out value="${fn:toUpperCase(fn:substring(u.name, 0, 1))}" />
                </div>
                <h2><c:out value="${u.name}" /></h2>
                <p>
                    <c:choose>
                        <c:when test="${u.admin}">FashionStore Administrator</c:when>
                        <c:otherwise>FashionStore Customer</c:otherwise>
                    </c:choose>
                    ·
                    <c:choose>
                        <c:when test="${u.emailVerified}">
                            <span style="color:#065f46;font-weight:600;">Email Verified</span>
                        </c:when>
                        <c:otherwise>
                            <span style="color:#b45309;font-weight:600;">Email Unverified</span>
                        </c:otherwise>
                    </c:choose>
                </p>
                <c:if test="${not u.emailVerified}">
                    <form action="${pageContext.request.contextPath}/auth" method="post" style="margin-top:12px;">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                        <input type="hidden" name="action" value="resend-verification" />
                        <button type="submit" class="btn btn-outline btn-sm">Resend Verification Email</button>
                    </form>
                </c:if>
            </div>

            <div class="profile-details">
                <div class="detail-box"><span>Email</span><h4><c:out value="${u.email}" /></h4></div>
                <div class="detail-box"><span>Phone</span><h4><c:out value="${u.phone}" /></h4></div>
                <div class="detail-box"><span>Primary Address</span><h4><c:out value="${u.address}" /></h4></div>
            </div>

            <div style="display:flex;gap:10px;margin-top:24px;flex-wrap:wrap;">
                <a href="${pageContext.request.contextPath}/orders" class="btn btn-gold btn-sm">
                    Orders (<c:out value="${fn:length(orders)}" />)
                </a>
                <a href="${pageContext.request.contextPath}/wishlist" class="btn btn-outline btn-sm">
                    Wishlist (<c:out value="${wishlistCount}" />)
                </a>
            </div>
        </div>

        <!-- Saved Delivery Addresses -->
        <div class="profile-card" style="max-width:none;padding:36px;">
            <h3 style="margin-bottom:18px;">Saved Delivery Addresses</h3>
            <c:choose>
                <c:when test="${not empty addresses}">
                    <c:forEach var="addr" items="${addresses}">
                        <div style="padding:14px;border:1px solid var(--border-light);border-radius:10px;margin-bottom:12px;display:flex;justify-content:space-between;gap:12px;align-items:flex-start;">
                            <div>
                                <strong><c:out value="${addr.label}" /></strong>
                                <c:if test="${addr.defaultAddress}">
                                    <span class="stock-badge in" style="margin-left:6px;">Default</span>
                                </c:if>
                                <div style="font-size:14px;"><c:out value="${addr.recipientName}" /> · <c:out value="${addr.phone}" /></div>
                                <div style="font-size:13px;color:#666;"><c:out value="${addr.formatFull()}" /></div>
                            </div>
                            <div style="display:flex;gap:6px;">
                                <c:if test="${not addr.defaultAddress}">
                                    <form action="${pageContext.request.contextPath}/addresses" method="post">
                                        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                        <input type="hidden" name="action" value="default" />
                                        <input type="hidden" name="addressId" value="${addr.addressId}" />
                                        <button type="submit" class="btn btn-outline btn-sm">Set Default</button>
                                    </form>
                                </c:if>
                                <form action="${pageContext.request.contextPath}/addresses" method="post">
                                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                    <input type="hidden" name="action" value="delete" />
                                    <input type="hidden" name="addressId" value="${addr.addressId}" />
                                    <button type="submit" class="btn-remove">Delete</button>
                                </form>
                            </div>
                        </div>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <p style="color:#777;margin-bottom:16px;">No saved addresses yet.</p>
                </c:otherwise>
            </c:choose>

            <form action="${pageContext.request.contextPath}/addresses" method="post" style="margin-top:20px;border-top:1px solid var(--border-light);padding-top:18px;">
                <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                <h4 style="font-size:16px;margin-bottom:12px;">Add New Address</h4>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:10px;">
                    <input type="text" name="label" placeholder="Label (Home, Work)" required style="padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                    <input type="text" name="recipientName" placeholder="Recipient Name" required style="padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                </div>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:10px;">
                    <input type="tel" name="phone" placeholder="Phone" required style="padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                    <input type="text" name="postalCode" placeholder="Postal Code" required style="padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                </div>
                <input type="text" name="line1" placeholder="Street Address" required style="width:100%;padding:10px;border:1px solid var(--border-light);border-radius:8px;margin-bottom:10px;" />
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:12px;">
                    <input type="text" name="city" placeholder="City" required style="padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                    <input type="text" name="state" placeholder="State" required style="padding:10px;border:1px solid var(--border-light);border-radius:8px;" />
                </div>
                <label style="display:flex;align-items:center;gap:8px;margin-bottom:14px;font-size:13px;">
                    <input type="checkbox" name="isDefault" checked /> Make default delivery address
                </label>
                <button type="submit" class="btn btn-gold btn-sm">Save Address</button>
            </form>
        </div>
    </div>

    <!-- Recent Orders -->
    <section style="margin-top:36px;background:#fff;padding:28px;border-radius:16px;box-shadow:var(--shadow-sm);">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px;">
            <h3>Recent Orders</h3>
            <a href="${pageContext.request.contextPath}/orders" style="color:var(--gold);font-weight:600;">View All →</a>
        </div>
        <c:choose>
            <c:when test="${not empty orders}">
                <c:forEach var="ord" items="${orders}" end="4">
                    <div style="display:flex;justify-content:space-between;align-items:center;padding:12px 0;border-bottom:1px solid var(--border-light);flex-wrap:wrap;gap:10px;">
                        <div>
                            <strong>Order #<c:out value="${ord.orderId}" /></strong>
                            <span style="color:#777;font-size:13px;margin-left:8px;">
                                <fmt:formatDate value="${ord.createdAt}" pattern="dd MMM yyyy" />
                            </span>
                        </div>
                        <div style="display:flex;align-items:center;gap:12px;">
                            <span class="status-pill ${fn:escapeXml(ord.orderStatus)}"><c:out value="${ord.orderStatus}" /></span>
                            <strong>₹ <fmt:formatNumber value="${ord.totalAmount}" minFractionDigits="2" maxFractionDigits="2" /></strong>
                            <a href="${pageContext.request.contextPath}/orders/${ord.orderId}" class="btn btn-outline btn-sm">Details</a>
                            <a href="${pageContext.request.contextPath}/orders/${ord.orderId}/invoice" class="btn btn-gold btn-sm">PDF</a>
                        </div>
                    </div>
                </c:forEach>
            </c:when>
            <c:otherwise>
                <p style="color:#777;">You haven't placed any orders yet.</p>
            </c:otherwise>
        </c:choose>
    </section>
</main>

<jsp:include page="/WEB-INF/views/partials/footer.jsp" />

</body>
</html>
