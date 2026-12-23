package com.fashionstore.filter;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.User;
import com.fashionstore.util.CsrfUtil;
import com.fashionstore.util.StatelessTokenUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Seamlessly re-hydrates an authenticated HttpSession from a verified HMAC-signed FS_AUTH cookie
 * when requests hit a fresh container instance in serverless/multi-instance cloud environments.
 */
public class SessionHydrationFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(SessionHydrationFilter.class);

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String path = getAppPath(request);
        if (isStaticOrProbe(path)) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            Integer userId = StatelessTokenUtil.verifyAuthUserId(request);
            if (userId != null) {
                ServiceRegistry reg = (ServiceRegistry) request.getServletContext()
                        .getAttribute(ServiceRegistry.CONTEXT_KEY);
                if (reg != null) {
                    try {
                        User hydrated = reg.getUserService().getById(userId);
                        if (hydrated != null && hydrated.isEnabled()) {
                            HttpSession activeSession = request.getSession(true);
                            activeSession.setAttribute("user", hydrated);
                            activeSession.setAttribute("cartCount",
                                    reg.getCartService().getTotalItemCount(hydrated.getUserId()));
                            CsrfUtil.getOrCreateToken(request, activeSession);
                            // Sliding refresh of auth cookie
                            StatelessTokenUtil.setAuthCookie(request, response, hydrated);
                            log.debug("Hydrated stateless session for userId={}", hydrated.getUserId());
                        } else {
                            StatelessTokenUtil.clearCookie(request, response, StatelessTokenUtil.AUTH_COOKIE_NAME);
                        }
                    } catch (RuntimeException ex) {
                        log.warn("Failed to hydrate session for userId={}: {}", userId, ex.getMessage());
                    }
                }
            }
        }

        chain.doFilter(req, res);
    }

    private static String getAppPath(HttpServletRequest request) {
        String ctx = request.getContextPath();
        String uri = request.getRequestURI();
        return (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) ? uri.substring(ctx.length()) : uri;
    }

    private static boolean isStaticOrProbe(String path) {
        return path.startsWith("/assets/")
                || path.startsWith("/uploads/")
                || path.equals("/health")
                || path.equals("/ready")
                || path.equals("/metrics")
                || path.equals("/sitemap.xml")
                || path.equals("/robots.txt")
                || path.equals("/logout");
    }
}
