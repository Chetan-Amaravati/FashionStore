package com.fashionstore.controller;

import com.fashionstore.util.ImageStorageUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Serves admin-uploaded product images and thumbnails from UPLOAD_DIR with path-traversal protection.
 */
@WebServlet("/uploads/*")
public class UploadedMediaServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1 || pathInfo.contains("..") || pathInfo.contains("\\")) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String fileName = pathInfo.substring(1);
        if (fileName.contains("/")) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Path uploadRoot = ImageStorageUtil.resolveUploadRoot();
        Path resolved = uploadRoot.resolve(fileName).normalize();
        if (!resolved.startsWith(uploadRoot) || !Files.isRegularFile(resolved)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String lower = fileName.toLowerCase();
        String mime = lower.endsWith(".png") ? "image/png"
                : (lower.endsWith(".webp") ? "image/webp" : "image/jpeg");
        response.setContentType(mime);
        response.setContentLengthLong(Files.size(resolved));
        response.setHeader("Cache-Control", "public, max-age=604800");
        Files.copy(resolved, response.getOutputStream());
    }
}
