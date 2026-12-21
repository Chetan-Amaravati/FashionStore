package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.model.FlashSale;
import com.fashionstore.service.FlashSaleService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/flash-sales/*")
public class FlashSaleApiServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private FlashSaleService flashSaleService;

    @Override
    public void init() {
        flashSaleService = ServiceRegistry.from(getServletContext()).getFlashSaleService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<FlashSale> active = flashSaleService.getActiveSales();
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(response.getWriter(), Map.of(
                "serverTimeMs", System.currentTimeMillis(),
                "flashSales", active
        ));
    }
}
