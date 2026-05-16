<%@ page contentType="text/html;charset=UTF-8" %>

<!DOCTYPE html>
<html lang="en">

<head>

    <meta charset="UTF-8" />

    <meta name="viewport"
          content="width=device-width, initial-scale=1.0" />

    <title>Register — FashionStore</title>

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

        <h2>Create Account</h2>

        <p class="auth-subtitle">
            Join FashionStore today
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
                   value="register" />

            <div class="form-group">

                <label for="name">

                    Full Name

                </label>

                <input type="text"
                       id="name"
                       name="name"
                       placeholder="John Doe"
                       required />

            </div>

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

                <label for="phone">

                    Phone

                </label>

                <input type="tel"
                       id="phone"
                       name="phone"
                       placeholder="+91 9876543210" />

            </div>
			<div class="form-group">
			
			    <label for="address">
			
			        Address
			
			    </label>
			
				   <input type="text"
	       id="address"
	       name="address"
	       placeholder="Enter your address"
	       required />
				
			</div>

            <div class="form-group">

                <label for="password">

                    Password

                </label>

                <input type="password"
                       id="password"
                       name="password"
                       placeholder="Create a password"
                       required />

            </div>

            <button type="submit"
                    class="btn btn-gold">

                Create Account

            </button>

        </form>

        <div class="auth-footer">

            Already have an account?

            <a href="<%=request.getContextPath()%>/login">

                Sign in

            </a>

        </div>

    </div>

</section>

</body>

</html>