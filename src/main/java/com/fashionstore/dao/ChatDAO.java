package com.fashionstore.dao;

import com.fashionstore.model.ChatConversation;
import com.fashionstore.model.ChatMessage;

import java.util.List;
import java.util.Optional;

public interface ChatDAO {

    Optional<ChatConversation> findOpenForCustomer(int customerId);

    Optional<ChatConversation> findOpenForGuest(String guestSessionId);

    Optional<ChatConversation> findById(int conversationId);

    ChatConversation createConversation(Integer customerId, String guestSessionId, String customerName);

    ChatMessage addMessage(ChatMessage message);

    List<ChatMessage> getMessages(int conversationId);

    List<ChatConversation> listConversationsForAdmin();

    void markConversationReadByRole(int conversationId, String readerRole);
}
