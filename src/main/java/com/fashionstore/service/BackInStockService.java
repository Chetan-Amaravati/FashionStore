package com.fashionstore.service;

import com.fashionstore.config.AppConfig;
import com.fashionstore.dao.BackInStockDAO;
import com.fashionstore.dao.ProductDAO;
import com.fashionstore.dao.ProductVariantDAO;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.model.BackInStockSubscription;
import com.fashionstore.model.Product;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.util.ValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * Manages back-in-stock subscriptions and triggers email + real-time notifications when stock returns.
 */
public class BackInStockService {

    private static final Logger log = LoggerFactory.getLogger(BackInStockService.class);

    private final BackInStockDAO backInStockDAO;
    private final ProductVariantDAO variantDAO;
    private final ProductDAO productDAO;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public BackInStockService(BackInStockDAO backInStockDAO,
                              ProductVariantDAO variantDAO,
                              ProductDAO productDAO,
                              NotificationService notificationService,
                              EmailService emailService) {
        this.backInStockDAO = Objects.requireNonNull(backInStockDAO);
        this.variantDAO = Objects.requireNonNull(variantDAO);
        this.productDAO = Objects.requireNonNull(productDAO);
        this.notificationService = Objects.requireNonNull(notificationService);
        this.emailService = Objects.requireNonNull(emailService);
    }

    public void subscribe(Integer userId, String rawEmail, int variantId) {
        String email = ValidationUtil.requireEmail(rawEmail);
        ProductVariant variant = variantDAO.getVariantById(variantId);
        if (variant == null) {
            throw new NotFoundException("Product variant not found");
        }
        backInStockDAO.subscribe(userId, email, variantId);
        log.info("Registered back-in-stock alert variantId={} email={}", variantId, email);
    }

    public void notifySubscribersIfRestocked(int variantId, int previousStock, int newStock) {
        if (previousStock > 0 || newStock <= 0) {
            return;
        }
        List<BackInStockSubscription> pending = backInStockDAO.findPendingByVariant(variantId);
        if (pending.isEmpty()) {
            return;
        }

        ProductVariant variant = variantDAO.getVariantById(variantId);
        Product product = variant != null ? productDAO.getProductById(variant.getProductId()) : null;
        if (variant == null || product == null) {
            return;
        }

        String variantLabel = variant.getSizeName() + " / " + variant.getColorName();
        String relativePath = product.getSeoPath();
        String fullLink = AppConfig.getAppBaseUrl() + relativePath;

        for (BackInStockSubscription sub : pending) {
            if (sub.getUserId() != null) {
                notificationService.notifyUser(
                        sub.getUserId(),
                        "BACK_IN_STOCK",
                        "Back in Stock: " + product.getName(),
                        variantLabel + " is available again (" + newStock + " in stock).",
                        relativePath
                );
            }
            emailService.sendBackInStockAlert(sub.getEmail(), product.getName(), variantLabel, fullLink);
        }

        backInStockDAO.markNotified(pending.stream().map(BackInStockSubscription::getSubscriptionId).toList());
        log.info("Sent {} back-in-stock alert(s) for variantId={}", pending.size(), variantId);
    }
}
