package com.fashionstore.service;

import com.fashionstore.config.DataSourceProvider;
import com.fashionstore.websocket.RealtimeHub;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.binder.jvm.ClassLoaderMetrics;
import io.micrometer.core.instrument.binder.jvm.JvmGcMetrics;
import io.micrometer.core.instrument.binder.jvm.JvmMemoryMetrics;
import io.micrometer.core.instrument.binder.jvm.JvmThreadMetrics;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Exposes JVM, HikariCP connection pool, HTTP request timing, and real-time connection metrics
 * via Micrometer in Prometheus text exposition format.
 */
public class MetricsService {

    private final PrometheusMeterRegistry registry;
    private final Instant startedAt;

    public MetricsService(DataSourceProvider dataSourceProvider, RealtimeHub realtimeHub) {
        this.startedAt = Instant.now();
        this.registry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        new ClassLoaderMetrics().bindTo(registry);
        new JvmMemoryMetrics().bindTo(registry);
        new JvmGcMetrics().bindTo(registry);
        new JvmThreadMetrics().bindTo(registry);

        if (dataSourceProvider != null) {
            Gauge.builder("fashionstore_hikari_connections_active", dataSourceProvider,
                            dsp -> dsp.getPoolStats().activeConnections())
                    .description("Active HikariCP connections")
                    .register(registry);
            Gauge.builder("fashionstore_hikari_connections_idle", dataSourceProvider,
                            dsp -> dsp.getPoolStats().idleConnections())
                    .description("Idle HikariCP connections")
                    .register(registry);
            Gauge.builder("fashionstore_hikari_connections_total", dataSourceProvider,
                            dsp -> dsp.getPoolStats().totalConnections())
                    .description("Total HikariCP connections")
                    .register(registry);
            Gauge.builder("fashionstore_hikari_threads_awaiting", dataSourceProvider,
                            dsp -> dsp.getPoolStats().threadsAwaiting())
                    .description("Threads awaiting a HikariCP connection")
                    .register(registry);
        }

        if (realtimeHub != null) {
            Gauge.builder("fashionstore_realtime_active_visitors", realtimeHub,
                            RealtimeHub::getActiveVisitorCount)
                    .description("Connected WebSocket and SSE visitors")
                    .register(registry);
        }
    }

    public void recordHttpRequest(String method, String uriGroup, int status, long durationNanos) {
        Timer.builder("fashionstore_http_server_requests")
                .description("HTTP request latency and throughput")
                .tag("method", method != null ? method : "UNKNOWN")
                .tag("uri", uriGroup != null ? uriGroup : "/")
                .tag("status", String.valueOf(status))
                .register(registry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
    }

    public String scrapePrometheus() {
        return registry.scrape();
    }

    public long getUptimeSeconds() {
        return Math.max(0L, Instant.now().getEpochSecond() - startedAt.getEpochSecond());
    }
}
