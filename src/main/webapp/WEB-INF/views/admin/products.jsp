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
    <title>Admin Products &amp; CSV — FashionStore</title>

    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/navbar.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/cart.css?v=${fn:escapeXml(applicationScope.assetVersion)}" />
</head>
<body data-ctx="${fn:escapeXml(pageContext.request.contextPath)}"
      data-auth="${not empty sessionScope.user}"
      data-admin="${not empty sessionScope.user and sessionScope.user.admin}">

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<main class="container admin-live-page">
    <jsp:include page="/WEB-INF/views/admin/_nav.jsp" />

    <div class="admin-grid-2">
        <!-- Create OR Edit Product Form -->
        <div class="admin-panel-card">
            <h3 style="margin-bottom:14px;">
                <c:choose>
                    <c:when test="${not empty editProduct}">Edit Product #<c:out value="${editProduct.productId}" /></c:when>
                    <c:otherwise>Add New Product</c:otherwise>
                </c:choose>
            </h3>
            <form action="${pageContext.request.contextPath}/admin/products" method="post" enctype="multipart/form-data"
                  style="display:grid;gap:10px;">
                <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                <input type="hidden" name="action" value="${not empty editProduct ? 'update_product' : 'create_product'}" />
                <c:if test="${not empty editProduct}">
                    <input type="hidden" name="productId" value="${editProduct.productId}" />
                </c:if>

                <input type="text" name="name" placeholder="Product name" required maxlength="150"
                       value="${fn:escapeXml(editProduct.name)}"
                       style="padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;" />

                <textarea name="description" rows="2" placeholder="Fabric, fit &amp; care details"
                          style="padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;"><c:out value="${editProduct.description}" /></textarea>

                <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
                    <input type="number" step="0.01" min="1" name="price" placeholder="Price (INR)" required
                           value="${not empty editProduct ? editProduct.price : ''}"
                           style="padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;" />
                    <select name="categoryId" required style="padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;">
                        <c:forEach var="c" items="${categories}">
                            <option value="${c.categoryId}" ${not empty editProduct and editProduct.categoryId == c.categoryId ? 'selected' : ''}>
                                <c:out value="${c.categoryName}" />
                            </option>
                        </c:forEach>
                    </select>
                </div>

                <div>
                    <label style="font-size:12px;font-weight:600;display:block;margin-bottom:4px;">
                        Upload Image (JPG/PNG/WEBP, max 5MB — auto-generates thumbnail)
                    </label>
                    <input type="file" name="imageFile" accept="image/jpeg,image/png,image/webp" />
                </div>

                <input type="text" name="imageUrl" placeholder="Or fallback asset filename / URL (e.g. men-shirt.jpg)"
                       value="${fn:escapeXml(editProduct.imageUrl)}"
                       style="padding:9px 12px;border:1px solid var(--border-light);border-radius:8px;" />

                <c:if test="${empty editProduct}">
                    <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:8px;">
                        <select name="sizeId" style="padding:8px;border:1px solid var(--border-light);border-radius:8px;">
                            <c:forEach var="s" items="${sizes}">
                                <option value="${s.sizeId}">Size <c:out value="${s.sizeName}" /></option>
                            </c:forEach>
                        </select>
                        <select name="colorId" style="padding:8px;border:1px solid var(--border-light);border-radius:8px;">
                            <c:forEach var="col" items="${colors}">
                                <option value="${col.colorId}"><c:out value="${col.colorName}" /></option>
                            </c:forEach>
                        </select>
                        <input type="number" name="initialStock" value="15" min="0" placeholder="Stock"
                               style="padding:8px;border:1px solid var(--border-light);border-radius:8px;" />
                    </div>
                </c:if>

                <div style="display:flex;gap:16px;align-items:center;font-size:13px;">
                    <label><input type="checkbox" name="featured" ${not empty editProduct and editProduct.featured ? 'checked' : ''} /> Featured</label>
                    <c:if test="${not empty editProduct}">
                        <label><input type="checkbox" name="active" ${editProduct.active ? 'checked' : ''} /> Active on Storefront</label>
                    </c:if>
                </div>

                <div style="display:flex;gap:10px;">
                    <button type="submit" class="btn btn-gold btn-sm">
                        <c:out value="${not empty editProduct ? 'Save Product Changes' : 'Create Product'}" />
                    </button>
                    <c:if test="${not empty editProduct}">
                        <a href="${pageContext.request.contextPath}/admin/products" class="btn btn-outline btn-sm">Cancel Edit</a>
                    </c:if>
                </div>
            </form>
        </div>

        <!-- Bulk CSV Import & Variant Editor -->
        <div style="display:grid;gap:20px;">
            <div class="admin-panel-card">
                <h3 style="margin-bottom:10px;">Bulk CSV Product Import</h3>
                <p style="font-size:13px;color:#666;margin-bottom:12px;">
                    Upload a CSV with headers <code>name,description,price,category,image_url,size,color,stock,featured</code>.
                    <a href="${pageContext.request.contextPath}/admin/products?action=template" style="color:var(--gold-hover);font-weight:700;">Download sample CSV</a>
                </p>
                <form action="${pageContext.request.contextPath}/admin/products" method="post" enctype="multipart/form-data"
                      style="display:flex;gap:10px;align-items:center;flex-wrap:wrap;">
                    <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                    <input type="hidden" name="action" value="import_csv" />
                    <input type="file" name="csvFile" accept=".csv,text/csv" required />
                    <button type="submit" class="btn btn-gold btn-sm">Import CSV</button>
                </form>
            </div>

            <c:if test="${not empty editProduct}">
                <div class="admin-panel-card">
                    <h3 style="margin-bottom:12px;">Variants for <c:out value="${editProduct.name}" /></h3>
                    <form action="${pageContext.request.contextPath}/admin/products" method="post"
                          style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:14px;">
                        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                        <input type="hidden" name="action" value="save_variant" />
                        <input type="hidden" name="productId" value="${editProduct.productId}" />
                        <select name="sizeId" style="padding:7px;border:1px solid var(--border-light);border-radius:8px;">
                            <c:forEach var="s" items="${sizes}">
                                <option value="${s.sizeId}"><c:out value="${s.sizeName}" /></option>
                            </c:forEach>
                        </select>
                        <select name="colorId" style="padding:7px;border:1px solid var(--border-light);border-radius:8px;">
                            <c:forEach var="col" items="${colors}">
                                <option value="${col.colorId}"><c:out value="${col.colorName}" /></option>
                            </c:forEach>
                        </select>
                        <input type="number" name="stockQuantity" value="10" min="0" style="width:80px;padding:7px;border:1px solid var(--border-light);border-radius:8px;" />
                        <button type="submit" class="btn btn-gold btn-sm">Add / Update Variant</button>
                    </form>

                    <table class="cart-table">
                        <thead><tr><th>Variant ID</th><th>Size</th><th>Color</th><th>Stock</th><th>Action</th></tr></thead>
                        <tbody>
                        <c:forEach var="v" items="${editVariants}">
                            <tr>
                                <td>#<c:out value="${v.variantId}" /></td>
                                <td><c:out value="${v.sizeName}" /></td>
                                <td><c:out value="${v.colorName}" /></td>
                                <td><c:out value="${v.stockQuantity}" /></td>
                                <td>
                                    <form action="${pageContext.request.contextPath}/admin/products" method="post" style="display:inline;">
                                        <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                                        <input type="hidden" name="action" value="delete_variant" />
                                        <input type="hidden" name="productId" value="${editProduct.productId}" />
                                        <input type="hidden" name="variantId" value="${v.variantId}" />
                                        <button type="submit" class="btn-remove">Delete</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:if>
        </div>
    </div>

    <!-- Product Inventory Table -->
    <div class="admin-panel-card">
        <h3 style="margin-bottom:14px;">All Catalog Products (<c:out value="${fn:length(products)}" />)</h3>
        <table class="cart-table">
            <thead>
            <tr>
                <th>ID</th>
                <th>Preview</th>
                <th>Name</th>
                <th>Category</th>
                <th>Price</th>
                <th>Total Stock</th>
                <th>Status</th>
                <th>Actions</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="p" items="${products}">
                <tr>
                    <td data-label="ID">#<c:out value="${p.productId}" /></td>
                    <td data-label="Preview">
                        <c:set var="thumbPath" value="${p.thumbnailPath}" />
                        <img src="${fn:startsWith(thumbPath, 'http') ? fn:escapeXml(thumbPath) : pageContext.request.contextPath.concat(fn:escapeXml(thumbPath))}"
                             alt="${fn:escapeXml(p.name)}"
                             style="width:44px;height:54px;object-fit:cover;border-radius:6px;" />
                    </td>
                    <td data-label="Name">
                        <a href="${pageContext.request.contextPath}${p.seoPath}" style="font-weight:700;">
                            <c:out value="${p.name}" />
                        </a>
                    </td>
                    <td data-label="Category"><c:out value="${p.categoryName}" /></td>
                    <td data-label="Price">₹ <fmt:formatNumber value="${p.price}" minFractionDigits="2" maxFractionDigits="2" /></td>
                    <td data-label="Stock"><c:out value="${p.totalStock}" /></td>
                    <td data-label="Status">
                        <span class="stock-badge ${p.active ? 'in' : 'out'}">
                            <c:out value="${p.active ? 'ACTIVE' : 'ARCHIVED'}" />
                        </span>
                    </td>
                    <td data-label="Actions" style="display:flex;gap:8px;flex-wrap:wrap;">
                        <a href="${pageContext.request.contextPath}/admin/products?editId=${p.productId}" class="btn btn-gold btn-sm">Edit / Variants</a>
                        <form action="${pageContext.request.contextPath}/admin/products" method="post" style="display:inline;">
                            <input type="hidden" name="_csrf" value="${fn:escapeXml(_csrfToken)}" />
                            <input type="hidden" name="action" value="toggle_active" />
                            <input type="hidden" name="productId" value="${p.productId}" />
                            <input type="hidden" name="active" value="${!p.active}" />
                            <button type="submit" class="btn-remove">
                                <c:out value="${p.active ? 'Archive' : 'Restore'}" />
                            </button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</main>

</body>
</html>
