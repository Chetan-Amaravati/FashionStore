package com.fashionstore.dao;

import com.fashionstore.config.DataSourceProvider;
import com.fashionstore.dao.impl.CategoryDAOImpl;
import com.fashionstore.dao.impl.ProductDAOImpl;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Ephemeral Testcontainers MySQL 8 integration suite verifying full Flyway V1-V7 schema
 * creation and DAO queries inside a clean Docker MySQL container (runs automatically in CI).
 */
@Testcontainers(disabledWithoutDocker = true)
class TestcontainersDaoIT {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0.36")
            .withDatabaseName("fashion_store")
            .withUsername("fsuser")
            .withPassword("fspass");

    @Test
    void flywayV1ToV7AndDaoQueriesWorkInFreshMysqlContainer() {
        String jdbcUrl = MYSQL.getJdbcUrl() + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        DataSourceProvider provider = new DataSourceProvider(jdbcUrl, MYSQL.getUsername(), MYSQL.getPassword(), 4);
        try {
            var res = provider.runMigrations();
            assertTrue(res.migrationsExecuted >= 7);

            CategoryDAO categoryDAO = new CategoryDAOImpl(provider.getDataSource());
            ProductDAO productDAO = new ProductDAOImpl(provider.getDataSource());
            assertEquals(4, categoryDAO.getAllCategories().size());
            assertTrue(productDAO.getAllProducts().size() >= 32);
        } finally {
            provider.close();
        }
    }
}
