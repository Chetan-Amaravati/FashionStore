package com.fashionstore.service;

import com.fashionstore.filter.CompressionCacheFilter;
import com.fashionstore.model.Category;
import com.fashionstore.model.Product;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Phase6PerfAndCacheTest {

    @Test
    void caffeineCacheServesHitsAndInvalidatesCleanly() {
        CacheService cache = new CacheService();
        AtomicInteger loads = new AtomicInteger();

        List<Category> first = cache.getOrLoadCategories(() -> {
            loads.incrementAndGet();
            return List.of(new Category(1, "Men"));
        });
        List<Category> second = cache.getOrLoadCategories(() -> {
            loads.incrementAndGet();
            return List.of(new Category(2, "ShouldNotLoad"));
        });

        assertEquals(1, loads.get());
        assertEquals(1, first.size());
        assertEquals(first, second);

        Product p = new Product(9, "Silk Shirt", "Fine", 1999.0, 1, "men-shirt.jpg");
        AtomicInteger prodLoads = new AtomicInteger();
        assertNotNull(cache.getOrLoadProduct(9, () -> { prodLoads.incrementAndGet(); return p; }));
        assertNotNull(cache.getOrLoadProduct(9, () -> { prodLoads.incrementAndGet(); return p; }));
        assertEquals(1, prodLoads.get());

        cache.invalidateAllCatalog();
        cache.getOrLoadCategories(() -> {
            loads.incrementAndGet();
            return List.of(new Category(1, "Men"));
        });
        assertEquals(2, loads.get());
    }

    @Test
    void compressionCacheFilterCompressesGzipAndSetsImmutableHeader() throws Exception {
        CompressionCacheFilter filter = new CompressionCacheFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);

        when(req.getContextPath()).thenReturn("");
        when(req.getRequestURI()).thenReturn("/assets/css/base.css");
        when(req.getParameter("v")).thenReturn("20261222p6");
        when(req.getMethod()).thenReturn("GET");
        when(req.getHeader("Accept-Encoding")).thenReturn("gzip, deflate, br");

        ByteArrayOutputStream compressedBytes = new ByteArrayOutputStream();
        ServletOutputStream rawOut = new ServletOutputStream() {
            @Override public void write(int b) { compressedBytes.write(b); }
            @Override public boolean isReady() { return true; }
            @Override public void setWriteListener(jakarta.servlet.WriteListener writeListener) { }
        };
        when(res.getOutputStream()).thenReturn(rawOut);

        String sampleCss = "body { background: #F8F5F0; color: #2D2D2D; }";
        FilterChain chain = (r, s) -> {
            PrintWriter pw = ((HttpServletResponse) s).getWriter();
            pw.write(sampleCss);
        };

        filter.doFilter(req, res, chain);

        verify(res).setHeader("Cache-Control", "public, max-age=31536000, immutable");
        verify(res).setHeader("Content-Encoding", "gzip");

        try (GZIPInputStream gis = new GZIPInputStream(new java.io.ByteArrayInputStream(compressedBytes.toByteArray()))) {
            String decompressed = new String(gis.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(sampleCss, decompressed);
        }
    }

    @Test
    void skipsOriginGzipBehindVercelEdgeWhileKeepingCacheControl() throws Exception {
        CompressionCacheFilter filter = new CompressionCacheFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getContextPath()).thenReturn("");
        when(req.getRequestURI()).thenReturn("/cart");
        when(req.getMethod()).thenReturn("GET");
        when(req.getHeader("X-Vercel-Id")).thenReturn("sin1::abc-123");

        filter.doFilter(req, res, chain);

        verify(res, never()).setHeader(eq("Content-Encoding"), eq("gzip"));
        verify(chain).doFilter(req, res);
    }
}
