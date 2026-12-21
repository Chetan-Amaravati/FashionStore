package com.fashionstore.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;

/**
 * Manages the application-wide HikariCP DataSource lifecycle and runs Flyway migrations on startup.
 */
public final class DataSourceProvider {

    private static final Logger log = LoggerFactory.getLogger(DataSourceProvider.class);

    private final HikariDataSource dataSource;

    public DataSourceProvider(String jdbcUrl, String username, String password, int maxPoolSize) {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
        config.setPoolName("FashionStoreHikariPool");
        config.setMaximumPoolSize(maxPoolSize);
        config.setMinimumIdle(Math.min(2, maxPoolSize));
        config.setConnectionTimeout(10_000L);
        config.setIdleTimeout(300_000L);
        config.setMaxLifetime(1_200_000L);
        config.setLeakDetectionThreshold(15_000L);
        config.setConnectionTestQuery("SELECT 1");
        config.setConnectionInitSql("SET time_zone = '+00:00'");

        // Recommended MySQL prepared-statement caching & timezone consistency properties
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");
        config.addDataSourceProperty("connectionTimeZone", "+00:00");

        this.dataSource = new HikariDataSource(config);
        log.info("Initialized HikariCP pool '{}' (maxPoolSize={})", config.getPoolName(), maxPoolSize);
    }

    public static DataSourceProvider fromEnvironment() {
        return new DataSourceProvider(
                AppConfig.getDbUrl(),
                AppConfig.getDbUser(),
                AppConfig.getDbPassword(),
                AppConfig.getDbPoolSize()
        );
    }

    public MigrateResult runMigrations() {
        log.info("Running Flyway migrations from classpath:db/migration");
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load();
        MigrateResult result = flyway.migrate();
        log.info("Flyway migration completed: {} migration(s) executed, current schema version={}",
                result.migrationsExecuted, result.targetSchemaVersion);
        return result;
    }

    public DataSource getDataSource() {
        return dataSource;
    }

    public PoolStats getPoolStats() {
        HikariPoolMXBean mxBean = dataSource.getHikariPoolMXBean();
        if (mxBean == null) {
            return new PoolStats(0, 0, 0, 0);
        }
        return new PoolStats(
                mxBean.getActiveConnections(),
                mxBean.getIdleConnections(),
                mxBean.getTotalConnections(),
                mxBean.getThreadsAwaitingConnection()
        );
    }

    public void close() {
        if (!dataSource.isClosed()) {
            log.info("Closing HikariCP pool '{}'", dataSource.getPoolName());
            dataSource.close();
        }
    }

    public record PoolStats(int activeConnections, int idleConnections, int totalConnections, int threadsAwaiting) {
    }
}
