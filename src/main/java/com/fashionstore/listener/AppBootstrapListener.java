package com.fashionstore.listener;

import com.fashionstore.config.AppConfig;
import com.fashionstore.config.DataSourceProvider;
import com.fashionstore.config.ServiceRegistry;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.SessionTrackingMode;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;

/**
 * Bootstraps HikariCP, Flyway migrations, session cookie hardening, admin bootstrap, and services.
 */
@WebListener
public class AppBootstrapListener implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(AppBootstrapListener.class);
    private DataSourceProvider dataSourceProvider;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        log.info("Starting FashionStore application bootstrap");
        ServletContext context = sce.getServletContext();
        context.setAttribute("assetVersion", "20261223p10");
        configureSessionSecurity(context);

        try {
            dataSourceProvider = DataSourceProvider.fromEnvironment();
            dataSourceProvider.runMigrations();
            ServiceRegistry registry = new ServiceRegistry(dataSourceProvider);
            registry.getUserService().ensureBootstrapAdmin(
                    AppConfig.get("ADMIN_BOOTSTRAP_EMAIL", "admin@fashionstore.local"),
                    AppConfig.get("ADMIN_BOOTSTRAP_PASSWORD", "")
            );
            context.setAttribute(ServiceRegistry.CONTEXT_KEY, registry);
            log.info("FashionStore bootstrap completed successfully");
        } catch (RuntimeException ex) {
            log.error("FashionStore bootstrap failed", ex);
            if (dataSourceProvider != null) {
                dataSourceProvider.close();
            }
            throw ex;
        }
    }

    private void configureSessionSecurity(ServletContext context) {
        context.setSessionTrackingModes(EnumSet.of(SessionTrackingMode.COOKIE));
        SessionCookieConfig cookieConfig = context.getSessionCookieConfig();
        cookieConfig.setName("FS_SESSION");
        cookieConfig.setHttpOnly(true);
        boolean secureCookie = AppConfig.getBoolean("COOKIE_SECURE",
                AppConfig.getAppBaseUrl().startsWith("https://"));
        cookieConfig.setSecure(secureCookie);
        cookieConfig.setAttribute("SameSite", "Lax");
        cookieConfig.setMaxAge(1800);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        log.info("Shutting down FashionStore application");
        sce.getServletContext().removeAttribute(ServiceRegistry.CONTEXT_KEY);
        if (dataSourceProvider != null) {
            dataSourceProvider.close();
        }
    }
}
