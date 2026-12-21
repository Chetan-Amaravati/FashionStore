package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.service.SearchSuggestService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/search/suggest")
public class SearchSuggestServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private SearchSuggestService searchSuggestService;

    @Override
    public void init() {
        searchSuggestService = ServiceRegistry.from(getServletContext()).getSearchSuggestService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String q = request.getParameter("q");
        List<Map<String, Object>> results = searchSuggestService.suggest(q);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(response.getWriter(), Map.of(
                "query", q != null ? q : "",
                "suggestions", results
        ));
    }
}
