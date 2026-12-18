<%@ page contentType="text/html;charset=UTF-8" %>

<nav class="navbar">

    <div class="navbar-logo">

        <a href="<%=request.getContextPath()%>/">

            <span class="logo-icon">◆</span>

            FashionStore

        </a>

    </div>

    <button class="navbar-toggle">

        ☰

    </button>

    <div class="navbar-center">

        <a href="<%=request.getContextPath()%>/home">

            Home

        </a>

        <a href="<%=request.getContextPath()%>/products">

            Shop

        </a>

        <a href="<%=request.getContextPath()%>/cart">

            Cart

        </a>

    </div>

    <div class="navbar-right">

        <div class="navbar-search">

            <span class="search-icon">

                🔍

            </span>

            <form action="<%=request.getContextPath()%>/products"
                  method="get">

                <input type="text"
                       name="search"
                       placeholder="Search products..." />

            </form>

        </div>
		<a href="<%=request.getContextPath()%>/profile"
		   class="profile-icon-link">
		
		    <span class="profile-icon">
		
		        👤
		
		    </span>
		
		</a>

        <div class="navbar-auth">

            <%
            Object user =
            session.getAttribute("user");

            if(user != null){
            %>

                <a href="<%=request.getContextPath()%>/logout"
                   class="btn-nav-gold">

                    Logout

                </a>

            <%
            } else {
            %>

                <a href="<%=request.getContextPath()%>/login">

                    Login

                </a>

                <a href="<%=request.getContextPath()%>/register"
                   class="btn-nav-gold">

                    Register

                </a>

            <%
            }
            %>

        </div>

    </div>

</nav>