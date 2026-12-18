<%@ page contentType="text/html;charset=UTF-8" %>

<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8">

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0">

    <title>Order Success — FashionStore</title>

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/base.css">

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/navbar.css">

    <style>

        .success-page{
            min-height:80vh;
            display:flex;
            align-items:center;
            justify-content:center;
            background:#f8f5f0;
            padding:40px;
        }

        .success-card{
            background:white;
            padding:60px;
            border-radius:20px;
            text-align:center;
            max-width:500px;
            width:100%;
            box-shadow:0 10px 30px rgba(0,0,0,0.08);
        }

        .success-icon{
            font-size:70px;
            margin-bottom:20px;
        }

        .success-card h1{
            font-size:42px;
            margin-bottom:15px;
            color:#111;
        }

        .success-card p{
            color:#777;
            margin-bottom:30px;
            font-size:16px;
        }

        .btn-home{
            display:inline-block;
            padding:14px 32px;
            background:#c9a96e;
            color:white;
            text-decoration:none;
            border-radius:50px;
            font-weight:600;
        }

    </style>

</head>

<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="success-page">

    <div class="success-card">

        <div class="success-icon">

            ✅

        </div>

        <h1>

            Order Placed Successfully

        </h1>

        <p>

            Thank you for shopping with FashionStore.

        </p>

        <a href="<%=request.getContextPath()%>/products"
           class="btn-home">

            Continue Shopping

        </a>

    </div>

</section>

</body>

</html>