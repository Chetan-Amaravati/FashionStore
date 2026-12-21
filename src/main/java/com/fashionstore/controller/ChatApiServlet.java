package com.fashionstore.controller;

import com.fashionstore.config.ServiceRegistry;
import com.fashionstore.exception.NotFoundException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.ChatConversation;
import com.fashionstore.model.ChatMessage;
import com.fashionstore.model.User;
import com.fashionstore.service.ChatService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/chat/*")
public class ChatApiServlet extends HttpServlet {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private ChatService chatService;

    @Override
    public void init() {
        chatService = ServiceRegistry.from(getServletContext()).getChatService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(true);
        User user = (User) session.getAttribute("user");
        String path = request.getPathInfo() != null ? request.getPathInfo() : "";

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            if ("/conversation".equals(path)) {
                ChatConversation conv = chatService.getOrCreateCustomerConversation(user, session.getId());
                List<ChatMessage> messages = chatService.getMessages(conv.getConversationId(), user, session.getId());
                MAPPER.writeValue(response.getWriter(), Map.of(
                        "conversation", conv,
                        "messages", messages
                ));
            } else if ("/messages".equals(path)) {
                int convId = parseInt(request.getParameter("conversationId"));
                List<ChatMessage> messages = chatService.getMessages(convId, user, session.getId());
                MAPPER.writeValue(response.getWriter(), Map.of("messages", messages));
            } else {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                MAPPER.writeValue(response.getWriter(), Map.of("error", "Unknown chat endpoint"));
            }
        } catch (UnauthorizedException ex) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, ex.getMessage());
        } catch (NotFoundException ex) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, ex.getMessage());
        } catch (ValidationException ex) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(true);
        User user = (User) session.getAttribute("user");
        String path = request.getPathInfo() != null ? request.getPathInfo() : "";

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            JsonNode body = MAPPER.readTree(request.getInputStream());
            if ("/message".equals(path)) {
                int convId = body.path("conversationId").asInt(-1);
                if (convId <= 0) {
                    convId = chatService.getOrCreateCustomerConversation(user, session.getId()).getConversationId();
                }
                String text = body.path("body").asText("");
                ChatMessage saved = chatService.sendMessage(convId, user, session.getId(), text);
                MAPPER.writeValue(response.getWriter(), Map.of(
                        "conversationId", convId,
                        "message", saved
                ));
            } else if ("/read".equals(path)) {
                int convId = body.path("conversationId").asInt(-1);
                if (convId > 0) {
                    chatService.markRead(convId, user, session.getId());
                }
                MAPPER.writeValue(response.getWriter(), Map.of("ok", true));
            } else {
                writeError(response, HttpServletResponse.SC_NOT_FOUND, "Unknown chat endpoint");
            }
        } catch (UnauthorizedException ex) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, ex.getMessage());
        } catch (NotFoundException ex) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, ex.getMessage());
        } catch (ValidationException ex) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        }
    }

    private static void writeError(HttpServletResponse response, int status, String msg) throws IOException {
        response.setStatus(status);
        MAPPER.writeValue(response.getWriter(), Map.of("error", msg));
    }

    private static int parseInt(String raw) {
        try {
            return raw != null ? Integer.parseInt(raw.trim()) : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
