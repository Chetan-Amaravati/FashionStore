package com.fashionstore.controller;

import com.fashionstore.util.StatelessTokenUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        performLogout(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        performLogout(request, response);
    }

    private void performLogout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        Cookie clearCookie = new Cookie("FS_SESSION", "");
        clearCookie.setPath(request.getContextPath().isEmpty() ? "/" : request.getContextPath());
        clearCookie.setHttpOnly(true);
        clearCookie.setMaxAge(0);
        response.addCookie(clearCookie);
        StatelessTokenUtil.clearCookie(request, response, StatelessTokenUtil.AUTH_COOKIE_NAME);
        StatelessTokenUtil.clearCookie(request, response, StatelessTokenUtil.CSRF_COOKIE_NAME);

        response.sendRedirect(request.getContextPath() + "/login");
    }
}
