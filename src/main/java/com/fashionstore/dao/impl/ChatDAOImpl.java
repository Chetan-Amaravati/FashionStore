package com.fashionstore.dao.impl;

import com.fashionstore.dao.ChatDAO;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.model.ChatConversation;
import com.fashionstore.model.ChatMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ChatDAOImpl implements ChatDAO {

    private static final Logger log = LoggerFactory.getLogger(ChatDAOImpl.class);
    private final DataSource dataSource;

    public ChatDAOImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public Optional<ChatConversation> findOpenForCustomer(int customerId) {
        String sql = "SELECT conversation_id, customer_id, guest_session_id, customer_name, status, last_message_at, created_at "
                   + "FROM chat_conversations WHERE customer_id = ? AND status = 'OPEN' ORDER BY conversation_id DESC LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extractConv(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to load open chat conversation for customerId={}", customerId, e);
            throw new DataAccessException("Failed to load chat conversation", e);
        }
    }

    @Override
    public Optional<ChatConversation> findOpenForGuest(String guestSessionId) {
        String sql = "SELECT conversation_id, customer_id, guest_session_id, customer_name, status, last_message_at, created_at "
                   + "FROM chat_conversations WHERE guest_session_id = ? AND status = 'OPEN' ORDER BY conversation_id DESC LIMIT 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, guestSessionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extractConv(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to load open guest chat conversation", e);
            throw new DataAccessException("Failed to load chat conversation", e);
        }
    }

    @Override
    public Optional<ChatConversation> findById(int conversationId) {
        String sql = "SELECT conversation_id, customer_id, guest_session_id, customer_name, status, last_message_at, created_at "
                   + "FROM chat_conversations WHERE conversation_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(extractConv(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Failed to load chat conversationId={}", conversationId, e);
            throw new DataAccessException("Failed to load chat conversation", e);
        }
    }

    @Override
    public ChatConversation createConversation(Integer customerId, String guestSessionId, String customerName) {
        String sql = "INSERT INTO chat_conversations(customer_id, guest_session_id, customer_name, status) "
                   + "VALUES (?, ?, ?, 'OPEN')";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (customerId != null) {
                ps.setInt(1, customerId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, guestSessionId);
            ps.setString(3, customerName);
            ps.executeUpdate();
            ChatConversation conv = new ChatConversation();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    conv.setConversationId(keys.getInt(1));
                }
            }
            conv.setCustomerId(customerId);
            conv.setGuestSessionId(guestSessionId);
            conv.setCustomerName(customerName);
            conv.setStatus("OPEN");
            conv.setCreatedAt(new Timestamp(System.currentTimeMillis()));
            conv.setLastMessageAt(conv.getCreatedAt());
            return conv;
        } catch (SQLException e) {
            log.error("Failed to create chat conversation", e);
            throw new DataAccessException("Failed to start chat conversation", e);
        }
    }

    @Override
    public ChatMessage addMessage(ChatMessage message) {
        String insertSql = "INSERT INTO chat_messages(conversation_id, sender_id, sender_role, sender_name, body, delivered_at) "
                         + "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
        String touchSql = "UPDATE chat_conversations SET last_message_at = CURRENT_TIMESTAMP WHERE conversation_id = ?";
        try (Connection conn = dataSource.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, message.getConversationId());
                    if (message.getSenderId() != null) {
                        ps.setInt(2, message.getSenderId());
                    } else {
                        ps.setNull(2, Types.INTEGER);
                    }
                    ps.setString(3, message.getSenderRole());
                    ps.setString(4, message.getSenderName());
                    ps.setString(5, message.getBody());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            message.setMessageId(keys.getLong(1));
                        }
                    }
                }
                try (PreparedStatement touchPs = conn.prepareStatement(touchSql)) {
                    touchPs.setInt(1, message.getConversationId());
                    touchPs.executeUpdate();
                }
                conn.commit();
                Timestamp now = new Timestamp(System.currentTimeMillis());
                message.setDeliveredAt(now);
                message.setCreatedAt(now);
                return message;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(prev);
            }
        } catch (SQLException e) {
            log.error("Failed to persist chat message conversationId={}", message.getConversationId(), e);
            throw new DataAccessException("Failed to send chat message", e);
        }
    }

    @Override
    public List<ChatMessage> getMessages(int conversationId) {
        String sql = "SELECT message_id, conversation_id, sender_id, sender_role, sender_name, body, "
                   + "delivered_at, read_at, created_at "
                   + "FROM chat_messages WHERE conversation_id = ? ORDER BY created_at ASC, message_id ASC";
        List<ChatMessage> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChatMessage m = new ChatMessage();
                    m.setMessageId(rs.getLong("message_id"));
                    m.setConversationId(rs.getInt("conversation_id"));
                    int sid = rs.getInt("sender_id");
                    m.setSenderId(rs.wasNull() ? null : sid);
                    m.setSenderRole(rs.getString("sender_role"));
                    m.setSenderName(rs.getString("sender_name"));
                    m.setBody(rs.getString("body"));
                    m.setDeliveredAt(rs.getTimestamp("delivered_at"));
                    m.setReadAt(rs.getTimestamp("read_at"));
                    m.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(m);
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to load chat messages for conversationId={}", conversationId, e);
            throw new DataAccessException("Failed to load chat messages", e);
        }
    }

    @Override
    public List<ChatConversation> listConversationsForAdmin() {
        String sql = "SELECT cc.conversation_id, cc.customer_id, cc.guest_session_id, cc.customer_name, cc.status, "
                   + "cc.last_message_at, cc.created_at, "
                   + "(SELECT cm.body FROM chat_messages cm WHERE cm.conversation_id = cc.conversation_id "
                   + " ORDER BY cm.message_id DESC LIMIT 1) AS last_preview, "
                   + "(SELECT COUNT(*) FROM chat_messages cm WHERE cm.conversation_id = cc.conversation_id "
                   + " AND cm.sender_role <> 'ADMIN' AND cm.read_at IS NULL) AS unread_admin "
                   + "FROM chat_conversations cc ORDER BY cc.last_message_at DESC, cc.conversation_id DESC LIMIT 50";
        List<ChatConversation> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ChatConversation cc = extractConv(rs);
                cc.setLastMessagePreview(rs.getString("last_preview"));
                cc.setUnreadForAdmin(rs.getInt("unread_admin"));
                list.add(cc);
            }
            return list;
        } catch (SQLException e) {
            log.error("Failed to list admin chat conversations", e);
            throw new DataAccessException("Failed to load support inbox", e);
        }
    }

    @Override
    public void markConversationReadByRole(int conversationId, String readerRole) {
        String sql = "UPDATE chat_messages SET read_at = CURRENT_TIMESTAMP "
                   + "WHERE conversation_id = ? AND sender_role <> ? AND read_at IS NULL";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setString(2, readerRole);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to mark conversationId={} read", conversationId, e);
            throw new DataAccessException("Failed to mark chat read", e);
        }
    }

    private ChatConversation extractConv(ResultSet rs) throws SQLException {
        ChatConversation c = new ChatConversation();
        c.setConversationId(rs.getInt("conversation_id"));
        int cid = rs.getInt("customer_id");
        c.setCustomerId(rs.wasNull() ? null : cid);
        c.setGuestSessionId(rs.getString("guest_session_id"));
        c.setCustomerName(rs.getString("customer_name"));
        c.setStatus(rs.getString("status"));
        c.setLastMessageAt(rs.getTimestamp("last_message_at"));
        c.setCreatedAt(rs.getTimestamp("created_at"));
        return c;
    }
}
