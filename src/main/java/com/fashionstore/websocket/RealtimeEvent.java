package com.fashionstore.websocket;

import java.util.Map;

/**
 * Immutable event published over the internal real-time bus and fanned out to WebSocket/SSE clients.
 */
public record RealtimeEvent(
        String type,
        String channel,
        Map<String, Object> payload,
        long serverTimeMs
) {
    public static RealtimeEvent of(String type, String channel, Map<String, Object> payload) {
        return new RealtimeEvent(type, channel, payload, System.currentTimeMillis());
    }
}
