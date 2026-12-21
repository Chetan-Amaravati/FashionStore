package com.fashionstore.websocket;

import java.util.function.Consumer;

/**
 * Internal pub/sub event bus decoupling domain services from WebSocket/SSE delivery.
 *
 * <p>Single-instance deployments use {@link InMemoryRealtimeEventService}. To scale horizontally
 * across multiple Tomcat nodes, implement this interface backed by Redis Pub/Sub
 * (publishing serialized {@link RealtimeEvent} JSON to a Redis channel and invoking local subscribers
 * on message arrival) without changing any service or servlet caller.</p>
 */
public interface RealtimeEventService {

    void publish(RealtimeEvent event);

    void subscribe(Consumer<RealtimeEvent> listener);

    void unsubscribe(Consumer<RealtimeEvent> listener);
}
