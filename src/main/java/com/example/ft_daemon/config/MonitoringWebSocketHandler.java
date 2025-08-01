package com.example.ft_daemon.config;

import com.example.ft_daemon.service.MonitoringService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class MonitoringWebSocketHandler extends TextWebSocketHandler {

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MonitoringService monitoringService;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        log.info("WebSocket connection established: {}", session.getId());

        // 연결 시 현재 상태 전송
        sendStatusUpdate(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        log.info("WebSocket connection closed: {}", session.getId());
    }

    @EventListener
    public void handleStatusUpdate(MonitoringService.StatusUpdateEvent event) {
        broadcastStatusUpdate(event.getStatus());
    }

    public void broadcastStatusUpdate() {
        sessions.forEach(session -> sendStatusUpdate(session, monitoringService.getCurrentStatus()));
    }

    private void broadcastStatusUpdate(com.example.ft_daemon.model.DaemonStatus status) {
        sessions.forEach(session -> sendStatusUpdate(session, status));
    }

    private void sendStatusUpdate(WebSocketSession session) {
        sendStatusUpdate(session, monitoringService.getCurrentStatus());
    }

    private void sendStatusUpdate(WebSocketSession session, com.example.ft_daemon.model.DaemonStatus status) {
        try {
            if (session.isOpen()) {
                String statusJson = objectMapper.writeValueAsString(status);
                session.sendMessage(new TextMessage(statusJson));
            }
        } catch (Exception e) {
            log.error("Error sending WebSocket message", e);
        }
    }
}
