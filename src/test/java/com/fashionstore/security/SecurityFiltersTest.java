package com.fashionstore.security;

import com.fashionstore.filter.AdminFilter;
import com.fashionstore.filter.AuthFilter;
import com.fashionstore.filter.CsrfFilter;
import com.fashionstore.filter.SecurityHeadersFilter;
import com.fashionstore.model.User;
import com.fashionstore.util.CsrfUtil;
import com.fashionstore.util.StatelessTokenUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityFiltersTest {

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private HttpSession session;
    @Mock
    private FilterChain chain;

    @Test
    void csrfLessPostReturns403ForFormAndApiRequests() throws Exception {
        CsrfFilter filter = new CsrfFilter();

        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/cart");
        when(request.getMethod()).thenReturn("POST");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(CsrfUtil.SESSION_ATTR)).thenReturn("expected-token-123");
        when(request.getHeader(CsrfUtil.HEADER_NAME)).thenReturn(null);
        when(request.getParameter(CsrfUtil.PARAM_NAME)).thenReturn(null);

        filter.doFilter(request, response, chain);

        verify(response).sendError(eq(HttpServletResponse.SC_FORBIDDEN), anyString());
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void csrfLessApiPostReturns403Json() throws Exception {
        CsrfFilter filter = new CsrfFilter();
        StringWriter body = new StringWriter();

        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/api/cart/add");
        when(request.getMethod()).thenReturn("POST");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(CsrfUtil.SESSION_ATTR)).thenReturn("expected-token-123");
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        filter.doFilter(request, response, chain);

        verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
        assertTrue(body.toString().contains("CSRF"));
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void validCsrfTokenAllowsPostThrough() throws Exception {
        CsrfFilter filter = new CsrfFilter();

        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/cart");
        when(request.getMethod()).thenReturn("POST");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(CsrfUtil.SESSION_ATTR)).thenReturn("valid-csrf-xyz");
        when(request.getHeader(CsrfUtil.HEADER_NAME)).thenReturn("valid-csrf-xyz");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    @Test
    void statelessSignedCsrfCookieAllowsPostAcrossRecycledContainers() throws Exception {
        CsrfFilter filter = new CsrfFilter();
        HttpSession hydratedSession = mock(HttpSession.class);
        String token = "stateless-csrf-token-abc123";
        String signedCookie = StatelessTokenUtil.signValue(token);

        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/auth");
        when(request.getMethod()).thenReturn("POST");
        when(request.getSession(false)).thenReturn(null);
        when(request.getSession(true)).thenReturn(hydratedSession);
        when(request.getHeader(CsrfUtil.HEADER_NAME)).thenReturn(null);
        when(request.getParameter(CsrfUtil.PARAM_NAME)).thenReturn(token);
        when(request.getCookies()).thenReturn(new Cookie[]{
                new Cookie(StatelessTokenUtil.CSRF_COOKIE_NAME, signedCookie)
        });

        filter.doFilter(request, response, chain);

        verify(hydratedSession).setAttribute(CsrfUtil.SESSION_ATTR, token);
        verify(chain).doFilter(request, response);
    }

    @Test
    void forgedSignedCsrfCookieIsRejected() throws Exception {
        CsrfFilter filter = new CsrfFilter();

        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/auth");
        when(request.getMethod()).thenReturn("POST");
        when(request.getSession(false)).thenReturn(null);
        when(request.getHeader(CsrfUtil.HEADER_NAME)).thenReturn(null);
        when(request.getParameter(CsrfUtil.PARAM_NAME)).thenReturn("forged-token");
        when(request.getCookies()).thenReturn(new Cookie[]{
                new Cookie(StatelessTokenUtil.CSRF_COOKIE_NAME, "forged-token.badSignature")
        });

        filter.doFilter(request, response, chain);

        verify(response).sendError(eq(HttpServletResponse.SC_FORBIDDEN), anyString());
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void customerCannotOpenAdminRouteGets403() throws Exception {
        AdminFilter filter = new AdminFilter();
        User customer = new User();
        customer.setUserId(10);
        customer.setRole("CUSTOMER");

        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(customer);
        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/admin/dashboard");

        filter.doFilter(request, response, chain);

        verify(response).sendError(eq(HttpServletResponse.SC_FORBIDDEN), anyString());
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void adminUserCanOpenAdminRoute() throws Exception {
        AdminFilter filter = new AdminFilter();
        User admin = new User();
        admin.setUserId(1);
        admin.setRole("ADMIN");

        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(admin);
        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/admin/dashboard");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    @Test
    void unauthenticatedCustomerRouteRedirectsToLogin() throws Exception {
        AuthFilter filter = new AuthFilter();

        when(request.getSession(false)).thenReturn(null);
        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/profile");

        filter.doFilter(request, response, chain);

        verify(response).sendRedirect("/login?next=%2Fprofile");
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void securityHeadersFilterSetsRequiredHeadersAndHstsOverHttps() throws Exception {
        SecurityHeadersFilter filter = new SecurityHeadersFilter();
        when(request.isSecure()).thenReturn(true);

        filter.doFilter(request, response, chain);

        verify(response).setHeader(eq("Content-Security-Policy"), contains("default-src 'self'"));
        verify(response).setHeader("X-Content-Type-Options", "nosniff");
        verify(response).setHeader("X-Frame-Options", "DENY");
        verify(response).setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        verify(response).setHeader(eq("Strict-Transport-Security"), contains("max-age="));
        verify(chain).doFilter(request, response);
    }

    @Test
    void safeGetAdoptsExistingValidSignedCsrfCookieWithoutOverwriting() throws Exception {
        CsrfFilter filter = new CsrfFilter();
        HttpSession freshContainerSession = mock(HttpSession.class);
        String existingToken = "existing-page-token-xyz789";
        String signedCookie = StatelessTokenUtil.signValue(existingToken);

        when(request.getContextPath()).thenReturn("");
        when(request.getRequestURI()).thenReturn("/api/flash-sales/active");
        when(request.getMethod()).thenReturn("GET");
        when(request.getSession(true)).thenReturn(freshContainerSession);
        when(freshContainerSession.getAttribute(CsrfUtil.SESSION_ATTR)).thenReturn(null);
        when(request.getCookies()).thenReturn(new Cookie[]{
                new Cookie(StatelessTokenUtil.CSRF_COOKIE_NAME, signedCookie)
        });

        filter.doFilter(request, response, chain);

        verify(freshContainerSession).setAttribute(CsrfUtil.SESSION_ATTR, existingToken);
        verify(request).setAttribute(CsrfUtil.REQUEST_ATTR, existingToken);
        verify(response, never()).addCookie(any(Cookie.class));
        verify(chain).doFilter(request, response);
    }

    @Test
    void allJspViewsEscapeOutputWithoutRawExpressionScriptlets() throws IOException {
        Path viewsDir = Path.of("src", "main", "webapp", "WEB-INF", "views");
        assertTrue(Files.isDirectory(viewsDir));

        try (Stream<Path> files = Files.walk(viewsDir)) {
            List<Path> jspFiles = files.filter(p -> p.toString().endsWith(".jsp")).toList();
            assertFalse(jspFiles.isEmpty());
            for (Path jsp : jspFiles) {
                String content = Files.readString(jsp);
                assertFalse(content.contains("<%="),
                        "Raw scriptlet expression <%= found in " + jsp + "; use <c:out> or fn:escapeXml");
            }
        }
        assertFalse(Files.exists(Path.of("src", "main", "webapp", "order-success.jsp")),
                "order-success.jsp must live under WEB-INF/views");
    }
}
