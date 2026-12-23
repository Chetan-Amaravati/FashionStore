package com.fashionstore.filter;

import com.fashionstore.config.AppConfig;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;

/**
 * Adds HTTP cache headers for versioned static assets and applies GZIP compression for
 * text/HTML/JSON/CSS/JS/XML responses when accepted by the client.
 */
public class CompressionCacheFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String path = getAppPath(request);
        if (path.startsWith("/assets/") || path.startsWith("/uploads/")) {
            boolean hasVersion = request.getParameter("v") != null || path.contains("prod_") || path.contains("thumb_");
            response.setHeader("Cache-Control", hasVersion
                    ? "public, max-age=31536000, immutable"
                    : "public, max-age=86400");
        }

        if (shouldCompress(request, path)) {
            response.addHeader("Vary", "Accept-Encoding");
            GzipResponseWrapper wrapped = new GzipResponseWrapper(response);
            try {
                chain.doFilter(req, wrapped);
            } finally {
                wrapped.finish();
            }
            return;
        }

        chain.doFilter(req, res);
    }

    private static boolean shouldCompress(HttpServletRequest request, String path) {
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        // Behind Vercel Edge / managed CDN proxy that negotiates br/gzip natively,
        // avoid origin-level GZIP wrapping so edge compression never mismatches Content-Encoding.
        if (request.getHeader("X-Vercel-Id") != null
                || request.getHeader("X-Vercel-Forwarded-For") != null
                || AppConfig.getBoolean("DISABLE_APP_GZIP", "production".equalsIgnoreCase(AppConfig.get("APP_ENV", "")))) {
            return false;
        }
        String ae = request.getHeader("Accept-Encoding");
        if (ae == null || !ae.toLowerCase().contains("gzip")) {
            return false;
        }
        if (path.equals("/api/realtime/stream") || path.startsWith("/uploads/")
                || path.endsWith(".jpg") || path.endsWith(".jpeg")
                || path.endsWith(".png") || path.endsWith(".webp")
                || path.endsWith(".woff2") || path.endsWith("/invoice")) {
            return false;
        }
        return true;
    }

    private static String getAppPath(HttpServletRequest request) {
        String ctx = request.getContextPath();
        String uri = request.getRequestURI();
        return (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) ? uri.substring(ctx.length()) : uri;
    }

    private static final class GzipResponseWrapper extends HttpServletResponseWrapper {
        private GZIPOutputStream gzipStream;
        private ServletOutputStream servletOut;
        private PrintWriter writer;
        private boolean closed = false;

        GzipResponseWrapper(HttpServletResponse response) {
            super(response);
        }

        private GZIPOutputStream getOrCreateGzip() throws IOException {
            if (gzipStream == null) {
                HttpServletResponse raw = (HttpServletResponse) getResponse();
                raw.setHeader("Content-Encoding", "gzip");
                gzipStream = new GZIPOutputStream(raw.getOutputStream(), true);
            }
            return gzipStream;
        }

        @Override
        public void setContentLength(int len) {
            // Length changes after compression
        }

        @Override
        public void setContentLengthLong(long len) {
            // Length changes after compression
        }

        @Override
        public ServletOutputStream getOutputStream() throws IOException {
            if (writer != null) {
                throw new IllegalStateException("getWriter() already called");
            }
            if (servletOut == null) {
                GZIPOutputStream gz = getOrCreateGzip();
                servletOut = new ServletOutputStream() {
                    @Override public void write(int b) throws IOException { gz.write(b); }
                    @Override public void write(byte[] b, int off, int len) throws IOException { gz.write(b, off, len); }
                    @Override public void flush() throws IOException { gz.flush(); }
                    @Override public boolean isReady() { return true; }
                    @Override public void setWriteListener(WriteListener writeListener) { }
                };
            }
            return servletOut;
        }

        @Override
        public PrintWriter getWriter() throws IOException {
            if (servletOut != null) {
                throw new IllegalStateException("getOutputStream() already called");
            }
            if (writer == null) {
                String encoding = getCharacterEncoding() != null ? getCharacterEncoding() : StandardCharsets.UTF_8.name();
                writer = new PrintWriter(new OutputStreamWriter(getOrCreateGzip(), encoding));
            }
            return writer;
        }

        @Override
        public void flushBuffer() throws IOException {
            if (writer != null) writer.flush();
            if (servletOut != null) servletOut.flush();
            super.flushBuffer();
        }

        void finish() throws IOException {
            if (closed) return;
            closed = true;
            if (writer != null) {
                writer.flush();
                writer.close();
            } else if (gzipStream != null) {
                gzipStream.finish();
                gzipStream.close();
            }
        }
    }
}
