package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.User;
import com.fashionstore.service.CartService;
import com.fashionstore.service.UserService;
import com.fashionstore.util.CsrfUtil;
import com.fashionstore.util.StatelessTokenUtil;
import com.fashionstore.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

@WebServlet("/auth")
public class AuthServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(AuthServlet.class);
    private UserService userService;
    private CartService cartService;

    @Override
    public void init() {
        ServiceRegistry reg = ServiceRegistry.from(getServletContext());
        userService = reg.getUserService();
        cartService = reg.getCartService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if ("register".equals(action)) {
            registerUser(request, response);
        } else if ("login".equals(action)) {
            loginUser(request, response);
        } else if ("resend-verification".equals(action)) {
            resendVerification(request, response);
        } else {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unsupported auth action");
        }
    }

    private void registerUser(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String clientIp = extractClientIp(request);
        if (!userService.allowRegisterAttempt(clientIp)) {
            request.setAttribute("error", "Too many registration attempts. Please try again shortly.");
            request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
            return;
        }

        User user = new User();
        user.setName(request.getParameter("name"));
        user.setEmail(request.getParameter("email"));
        user.setPassword(request.getParameter("password"));
        user.setPhone(request.getParameter("phone"));
        user.setAddress(request.getParameter("address"));

        try {
            if (userService.register(user)) {
                HttpSession session = request.getSession(true);
                session.setAttribute("flashSuccess",
                        "Account created! Check your email for a verification link, then sign in.");
                response.sendRedirect(request.getContextPath() + "/login?registered=1");
            } else {
                request.setAttribute("error", "Registration could not be completed. Please try again.");
                request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
            }
        } catch (ValidationException | ConflictException ex) {
            log.warn("Registration rejected: {}", ex.getMessage());
            request.setAttribute("error", ex.getMessage());
            request.setAttribute("prevName", request.getParameter("name"));
            request.setAttribute("prevEmail", request.getParameter("email"));
            request.setAttribute("prevPhone", request.getParameter("phone"));
            request.setAttribute("prevAddress", request.getParameter("address"));
            request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
        }
    }

    private void loginUser(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String next = request.getParameter("next");
        String clientIp = extractClientIp(request);

        try {
            User user = userService.login(email, password, clientIp);
            if (user != null) {
                HttpSession existingSession = request.getSession(false);
                if (existingSession != null) {
                    request.changeSessionId();
                }
                HttpSession session = request.getSession(true);
                String newCsrf = CsrfUtil.rotateToken(session);
                session.setAttribute("user", user);
                session.setAttribute("cartCount", cartService.getTotalItemCount(user.getUserId()));
                StatelessTokenUtil.setCsrfCookie(request, response, newCsrf);
                StatelessTokenUtil.setAuthCookie(request, response, user);

                String target = resolveSafeNextUrl(request, next, user);
                response.sendRedirect(target);
            } else {
                request.setAttribute("error", "Invalid email or password.");
                request.setAttribute("prevEmail", email);
                request.setAttribute("next", next);
                request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
            }
        } catch (UnauthorizedException ex) {
            log.warn("Login blocked for email={}: {}", email, ex.getMessage());
            request.setAttribute("error", ex.getMessage());
            request.setAttribute("prevEmail", email);
            request.setAttribute("next", next);
            request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
        }
    }

    private void resendVerification(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        User sessionUser = session != null ? (User) session.getAttribute("user") : null;
        if (sessionUser == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        User fresh = userService.getById(sessionUser.getUserId());
        if (fresh != null && !fresh.isEmailVerified()) {
            userService.issueEmailVerificationToken(fresh);
            session.setAttribute("flashSuccess", "Verification email sent. Please check your inbox.");
        }
        response.sendRedirect(request.getContextPath() + "/profile");
    }

    private static String resolveSafeNextUrl(HttpServletRequest request, String next, User user) {
        String ctx = request.getContextPath();
        String clean = ValidationUtil.trimToNull(next);
        if (clean != null && clean.startsWith("/") && !clean.startsWith("//") && !clean.contains("://")) {
            return ctx + clean;
        }
        return ctx + (user.isAdmin() ? "/admin/dashboard" : "/products");
    }

    private static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
