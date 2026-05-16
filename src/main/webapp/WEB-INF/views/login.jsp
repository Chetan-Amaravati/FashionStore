<%@ page contentType="text/html;charset=UTF-8" %>

<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8" />

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0" />

    <title>Login — FashionStore</title>

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/base.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/navbar.css" />

    <link rel="stylesheet"
          href="<%=request.getContextPath()%>/assets/css/auth.css" />

</head>

<body>

<jsp:include page="/WEB-INF/views/partials/navbar.jsp" />

<section class="auth-page">

    <div class="auth-card">

        <h2>Welcome Back</h2>

        <p class="auth-subtitle">
            Sign in to your account
        </p>

        <%
        String error =
        (String) request.getAttribute("error");

        if(error != null){
        %>

        <div class="auth-error">

            <%=error%>

        </div>

        <%
        }
        %>

        <form action="<%=request.getContextPath()%>/auth"
              method="post">

            <input type="hidden"
                   name="action"
                   value="login" />

            <div class="form-group">

                <label for="email">

                    Email

                </label>

                <input type="email"
                       id="email"
                       name="email"
                       placeholder="you@example.com"
                       required />

            </div>

            <div class="form-group">

                <label for="password">

                    Password

                </label>

                <input type="password"
                       id="password"
                       name="password"
                       placeholder="Enter your password"
                       required />

            </div>

            <button type="submit"
                    class="btn btn-gold">

                Sign In

            </button>

        </form>

        <div class="auth-footer">

            Don't have an account?

            <a href="<%=request.getContextPath()%>/register">

                Create one

            </a>

        </div>

    </div>

</section>

</body>

</html>