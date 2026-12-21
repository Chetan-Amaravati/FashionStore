package com.fashionstore.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Thread-safe in-memory pub/sub implementation of {@link RealtimeEventService}.
 */
public class InMemoryRealtimeEventService implements RealtimeEventService {

    private static final Logger log = LoggerFactory.getLogger(InMemoryRealtimeEventService.class);
    private final List<Consumer<RealtimeEvent>> listeners = new CopyOnWriteArrayList<>();

    @Override
    public void publish(RealtimeEvent event) {
        if (event == null) {
            return;
        }
        for (Consumer<RealtimeEvent> listener : listeners) {
            try {
                listener.accept(event);
            } catch (Exception ex) {
                log.warn("Realtime listener failed for event type={} channel={}",
                        event.type(), event.channel(), ex);
            }
        }
    }

    @Override
    public void subscribe(Consumer<RealtimeEvent> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    @Override
    public void unsubscribe(Consumer<RealtimeEvent> listener) {
        listeners.remove(listener);
    }
}
