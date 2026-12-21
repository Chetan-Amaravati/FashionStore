<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<div id="support-chat-widget" class="chat-widget-root">
    <button type="button"
            id="chat-fab-btn"
            class="chat-fab"
            aria-expanded="false"
            aria-controls="chat-widget-panel">
        💬 Live Stylist Support
    </button>

    <div id="chat-widget-panel" class="chat-panel" role="dialog" aria-label="Customer support chat">
        <div class="chat-header">
            <span>◆ FashionStore Live Support</span>
            <button type="button" id="chat-close-btn" class="chat-close-btn" aria-label="Close chat">×</button>
        </div>

        <div id="chat-messages-list" class="chat-messages">
            <div class="chat-welcome">
                Hi <c:out value="${not empty sessionScope.user ? sessionScope.user.name : 'there'}" />!
                Need help with sizing, shipping, or an order? Message us live.
            </div>
        </div>

        <div id="chat-typing-indicator" class="chat-typing">Stylist is typing...</div>

        <form id="chat-send-form" class="chat-input-row">
            <input type="text"
                   id="chat-message-input"
                   maxlength="1500"
                   placeholder="Type your message..."
                   aria-label="Chat message" />
            <button type="submit" class="btn btn-gold btn-sm">Send</button>
        </form>
    </div>
</div>
