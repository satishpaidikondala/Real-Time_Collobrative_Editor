package com.example.demo.websocket;

import com.example.demo.domain.Document;
import com.example.demo.service.DocumentService;
import com.example.demo.ot.OtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CollaborationHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DocumentService documentService;
    private final OtService otService;

    private final Map<String, List<WebSocketSession>> documentSessions = new ConcurrentHashMap<>();
    private final Map<WebSocketSession, UserDTO> sessionUserMap = new ConcurrentHashMap<>();
    private final Map<WebSocketSession, String> sessionDocumentMap = new ConcurrentHashMap<>();

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        MessageDTO dto = objectMapper.readValue(payload, MessageDTO.class);

        if ("JOIN".equals(dto.getType())) {
            handleJoin(session, dto);
        } else if ("LEAVE".equals(dto.getType())) {
            handleLeave(session);
        } else if ("CURSOR".equals(dto.getType())) {
            handleCursor(session, dto);
        } else if ("OPERATION".equals(dto.getType())) {
            handleOperation(session, dto);
        }
    }

    private void handleJoin(WebSocketSession session, MessageDTO dto) throws Exception {
        String docId = dto.getDocumentId();
        Document doc = documentService.getDocument(docId).orElseThrow();

        UserDTO user = new UserDTO(dto.getUserId(), dto.getUsername());
        sessionUserMap.put(session, user);
        sessionDocumentMap.put(session, docId);

        List<WebSocketSession> sessions = documentSessions.computeIfAbsent(docId, k -> new CopyOnWriteArrayList<>());
        sessions.add(session);

        MessageDTO initMsg = new MessageDTO();
        initMsg.setType("INIT");
        initMsg.setContent(doc.getContent() == null ? "" : doc.getContent());
        initMsg.setVersion(doc.getVersion());
        initMsg.setUsers(sessions.stream().map(sessionUserMap::get).collect(Collectors.toList()));
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(initMsg)));

        MessageDTO joinedMsg = new MessageDTO();
        joinedMsg.setType("USER_JOINED");
        joinedMsg.setUserId(user.getUserId());
        joinedMsg.setUsername(user.getUsername());
        broadcast(docId, session, joinedMsg);
    }

    private void handleLeave(WebSocketSession session) throws Exception {
        String docId = sessionDocumentMap.remove(session);
        UserDTO user = sessionUserMap.remove(session);

        if (docId != null && user != null) {
            List<WebSocketSession> sessions = documentSessions.get(docId);
            if (sessions != null) {
                sessions.remove(session);
            }

            MessageDTO leftMsg = new MessageDTO();
            leftMsg.setType("USER_LEFT");
            leftMsg.setUserId(user.getUserId());
            leftMsg.setUsername(user.getUsername());
            broadcast(docId, null, leftMsg); // Broadcast to everyone
        }
    }

    private void handleCursor(WebSocketSession session, MessageDTO dto) throws Exception {
        String docId = sessionDocumentMap.get(session);
        UserDTO user = sessionUserMap.get(session);
        if (docId != null && user != null) {
            MessageDTO cursorMsg = new MessageDTO();
            cursorMsg.setType("CURSOR");
            cursorMsg.setUserId(user.getUserId());
            cursorMsg.setUsername(user.getUsername());
            cursorMsg.setPosition(dto.getPosition());
            broadcast(docId, session, cursorMsg);
        }
    }

    private void handleOperation(WebSocketSession session, MessageDTO dto) throws Exception {
        String docId = sessionDocumentMap.get(session);
        UserDTO user = sessionUserMap.get(session);
        if (docId != null && user != null && dto.getOperation() != null) {
            OperationDTO transformedOp = otService.processOperation(docId, dto.getOperation(), dto.getClientVersion());
            int newVersion = otService.getServerVersion(docId);

            MessageDTO opMsg = new MessageDTO();
            opMsg.setType("OPERATION");
            opMsg.setUserId(user.getUserId());
            opMsg.setUsername(user.getUsername());
            opMsg.setOperation(transformedOp);
            opMsg.setServerVersion(newVersion);

            broadcast(docId, session, opMsg);
        }
    }

    private void broadcast(String docId, WebSocketSession excludeSession, MessageDTO message) throws Exception {
        List<WebSocketSession> sessions = documentSessions.get(docId);
        if (sessions != null) {
            String payload = objectMapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(payload);
            for (WebSocketSession s : sessions) {
                if (s.isOpen() && !s.equals(excludeSession)) {
                    s.sendMessage(textMessage);
                }
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        handleLeave(session);
    }

    public List<UserDTO> getActiveUsers(String documentId) {
        List<WebSocketSession> sessions = documentSessions.get(documentId);
        if (sessions == null) return java.util.Collections.emptyList();
        return sessions.stream().map(sessionUserMap::get).collect(Collectors.toList());
    }
}
