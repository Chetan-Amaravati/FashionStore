package com.fashionstore.service;

import com.fashionstore.dao.FlashSaleDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.model.FlashSale;
import com.fashionstore.model.Product;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provides fast FULLTEXT-backed search suggestions for navbar autocomplete.
 */
public class SearchSuggestService {

    private final ProductDAO productDAO;
    private final FlashSaleDAO flashSaleDAO;

    public SearchSuggestService(ProductDAO productDAO, FlashSaleDAO flashSaleDAO) {
        this.productDAO = Objects.requireNonNull(productDAO);
        this.flashSaleDAO = Objects.requireNonNull(flashSaleDAO);
    }

    public List<Map<String, Object>> suggest(String query) {
        if (query == null || query.trim().length() < 2) {
            return List.of();
        }
        List<FlashSale> activeSales = flashSaleDAO.getActiveFlashSales();
        return productDAO.suggestProducts(query.trim(), 8).stream().map(p -> {
            double effectivePrice = applyBestFlashDiscount(p, activeSales);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", p.getProductId());
            item.put("name", p.getName());
            item.put("category", p.getCategoryName());
            item.put("price", effectivePrice);
            item.put("originalPrice", p.getPrice());
            item.put("imageUrl", p.getImagePath());
            item.put("url", p.getSeoPath());
            item.put("inStock", p.getTotalStock() > 0);
            return item;
        }).toList();
    }

    private static double applyBestFlashDiscount(Product p, List<FlashSale> sales) {
        double best = p.getPrice();
        for (FlashSale s : sales) {
            if (s.getProductId() == null || s.getProductId() == p.getProductId()) {
                double discounted = Math.round(p.getPrice() * (1.0 - s.getDiscountPercent() / 100.0) * 100.0) / 100.0;
                if (discounted < best) {
                    best = discounted;
                }
            }
        }
        return best;
    }
}
