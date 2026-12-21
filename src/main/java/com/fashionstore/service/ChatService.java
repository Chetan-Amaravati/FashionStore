package com.fashionstore.service;

import com.fashionstore.dao.ChatDAO;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.ChatConversation;
import com.fashionstore.model.ChatMessage;
import com.fashionstore.model.User;
import com.fashionstore.util.ValidationUtil;
import com.fashionstore.websocket.RealtimeEvent;
import com.fashionstore.websocket.RealtimeEventService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Live customer support chat service with persisted history, typing indicators, and read receipts.
 */
public class ChatService {

    private final ChatDAO chatDAO;
    private final RealtimeEventService eventService;

    public ChatService(ChatDAO chatDAO, RealtimeEventService eventService) {
        this.chatDAO = Objects.requireNonNull(chatDAO);
        this.eventService = Objects.requireNonNull(eventService);
    }

    public ChatConversation getOrCreateCustomerConversation(User user, String guestSessionId) {
        if (user != null) {
            return chatDAO.findOpenForCustomer(user.getUserId())
                    .orElseGet(() -> chatDAO.createConversation(user.getUserId(), guestSessionId, user.getName()));
        }
        String sid = ValidationUtil.trimToNull(guestSessionId);
        if (sid == null) {
            throw new ValidationException("Session required for live support chat");
        }
        return chatDAO.findOpenForGuest(sid)
                .orElseGet(() -> chatDAO.createConversation(null, sid, "Guest Shopper"));
    }

    public List<ChatMessage> getMessages(int conversationId, User user, String guestSessionId) {
        ChatConversation conv = authorizeConversationAccess(conversationId, user, guestSessionId);
        return chatDAO.getMessages(conv.getConversationId());
    }

    public ChatMessage sendMessage(int conversationId, User user, String guestSessionId, String rawBody) {
        String body = ValidationUtil.trimToNull(rawBody);
        if (body == null || body.length() > 1500) {
            throw new ValidationException("Message must be between 1 and 1500 characters");
        }

        ChatConversation conv = authorizeConversationAccess(conversationId, user, guestSessionId);
        boolean isAdmin = user != null && user.isAdmin();

        ChatMessage msg = new ChatMessage();
        msg.setConversationId(conv.getConversationId());
        msg.setSenderId(user != null ? user.getUserId() : null);
        msg.setSenderRole(isAdmin ? "ADMIN" : "CUSTOMER");
        msg.setSenderName(user != null ? user.getName() : conv.getCustomerName());
        msg.setBody(body);

        ChatMessage saved = chatDAO.addMessage(msg);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("conversationId", conv.getConversationId());
        payload.put("customerName", conv.getCustomerName());
        payload.put("message", saved);

        eventService.publish(RealtimeEvent.of("CHAT_MESSAGE", "chat:" + conv.getConversationId(), payload));
        eventService.publish(RealtimeEvent.of("CHAT_MESSAGE", "admin", payload));
        return saved;
    }

    public void markRead(int conversationId, User user, String guestSessionId) {
        ChatConversation conv = authorizeConversationAccess(conversationId, user, guestSessionId);
        String readerRole = (user != null && user.isAdmin()) ? "ADMIN" : "CUSTOMER";
        chatDAO.markConversationReadByRole(conv.getConversationId(), readerRole);

        Map<String, Object> payload = Map.of(
                "conversationId", conv.getConversationId(),
                "readerRole", readerRole,
                "readAtMs", System.currentTimeMillis()
        );
        eventService.publish(RealtimeEvent.of("CHAT_READ", "chat:" + conv.getConversationId(), payload));
        eventService.publish(RealtimeEvent.of("CHAT_READ", "admin", payload));
    }

    public void broadcastTyping(int conversationId, User user, String guestSessionId, boolean typing) {
        ChatConversation conv = authorizeConversationAccess(conversationId, user, guestSessionId);
        String senderRole = (user != null && user.isAdmin()) ? "ADMIN" : "CUSTOMER";
        Map<String, Object> payload = Map.of(
                "conversationId", conv.getConversationId(),
                "senderRole", senderRole,
                "senderName", user != null ? user.getName() : conv.getCustomerName(),
                "typing", typing
        );
        eventService.publish(RealtimeEvent.of("CHAT_TYPING", "chat:" + conv.getConversationId(), payload));
        if (!"ADMIN".equals(senderRole)) {
            eventService.publish(RealtimeEvent.of("CHAT_TYPING", "admin", payload));
        }
    }

    public List<ChatConversation> listAdminConversations() {
        return chatDAO.listConversationsForAdmin();
    }

    private ChatConversation authorizeConversationAccess(int conversationId, User user, String guestSessionId) {
        ChatConversation conv = chatDAO.findById(conversationId)
                .orElseThrow(() -> new NotFoundException("Conversation not found"));
        if (user != null && user.isAdmin()) {
            return conv;
        }
        if (user != null && conv.getCustomerId() != null && conv.getCustomerId().equals(user.getUserId())) {
            return conv;
        }
        if (guestSessionId != null && guestSessionId.equals(conv.getGuestSessionId())) {
            return conv;
        }
        throw new UnauthorizedException("You cannot access this support conversation");
    }
}
