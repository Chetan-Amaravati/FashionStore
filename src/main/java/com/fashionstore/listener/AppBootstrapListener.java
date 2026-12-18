package com.fashionstore.listener;

import com.fashionstore.config.DataSourceProvider;
import com.fashionstore.config.ServiceRegistry;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bootstraps HikariCP, executes Flyway database migrations, and wires application services on startup.
 */
@WebListener
public class AppBootstrapListener implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(AppBootstrapListener.class);
    private DataSourceProvider dataSourceProvider;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        log.info("Starting FashionStore application bootstrap");
        try {
            dataSourceProvider = DataSourceProvider.fromEnvironment();
            dataSourceProvider.runMigrations();
            ServiceRegistry registry = new ServiceRegistry(dataSourceProvider);
            sce.getServletContext().setAttribute(ServiceRegistry.CONTEXT_KEY, registry);
            log.info("FashionStore bootstrap completed successfully");
        } catch (RuntimeException ex) {
            log.error("FashionStore bootstrap failed", ex);
            if (dataSourceProvider != null) {
                dataSourceProvider.close();
            }
            throw ex;
        }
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
