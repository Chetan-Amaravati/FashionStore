<%@ page contentType="text/html;charset=UTF-8" %>

<%@ page import="com.fashionstore.model.User" %>

<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8" />

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0" />

    <title>My Profile — FashionStore</title>

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/base.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/navbar.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/profile.css" />

</head>

<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<%
com.fashionstore.model.User user =
(com.fashionstore.model.User) session.getAttribute("user");
%>

<section class="profile-page">

    <div class="profile-card">

        <div class="profile-header">

            <div class="profile-avatar">

                <%= user.getName().substring(0,1).toUpperCase() %>

            </div>

            <h2>

                <%= user.getName() %>

            </h2>

            <p>

                FashionStore Customer

            </p>

        </div>

        <div class="profile-details">

            <div class="detail-box">

                <span>Name</span>

                <h4><%= user.getName() %></h4>

            </div>

            <div class="detail-box">

                <span>Email</span>

                <h4><%= user.getEmail() %></h4>

            </div>

            <div class="detail-box">

                <span>Phone</span>

                <h4><%= user.getPhone() %></h4>

            </div>

            <div class="detail-box">

                <span>Address</span>

                <h4><%= user.getAddress() %></h4>

            </div>

        </div>

    </div>

</section>

</body>

</html>