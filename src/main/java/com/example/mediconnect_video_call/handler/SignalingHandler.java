package com.example.mediconnect_video_call.handler;

import com.example.mediconnect_video_call.model.SignalingMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles WebSocket signaling for WebRTC video calls.
 * Manages room-based peer-to-peer connections (doctor-patient video calls).
 * Forwards WebRTC signaling messages (OFFER, ANSWER, ICE candidates) between
 * peers.
 */
public class SignalingHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(SignalingHandler.class);

    // Message types for WebRTC signaling flow
    private static final String MESSAGE_TYPE_JOIN = "JOIN";
    private static final String MESSAGE_TYPE_OFFER = "OFFER";
    private static final String MESSAGE_TYPE_ANSWER = "ANSWER";
    private static final String MESSAGE_TYPE_ICE = "ICE";
    private static final String MESSAGE_TYPE_USER_JOINED = "USER_JOINED";
    private static final String MESSAGE_TYPE_ROOM_JOINED = "ROOM_JOINED";

    private static final String ATTR_APPOINTMENT_ID = "appointmentId";
    private static final int MAX_ROOM_SIZE = 2; // One doctor + one patient

    private final ObjectMapper objectMapper = new ObjectMapper();
    // Rooms mapped by appointmentId, each containing max 2 WebSocket sessions
    private final Map<String, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        logger.info("WebSocket connection established: {}", session.getId());
    }

    /**
     * Routes incoming messages to appropriate handlers based on message type.
     * JOIN: User joins a video call room
     * OFFER/ANSWER/ICE: WebRTC signaling messages forwarded to peer
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        SignalingMessage signalingMessage = objectMapper.readValue(payload, SignalingMessage.class);
        String appointmentId = signalingMessage.getAppointmentId();

        if (appointmentId == null) {
            logger.error("Received message without appointmentId from session {}", session.getId());
            return;
        }

        switch (signalingMessage.getType()) {
            case MESSAGE_TYPE_JOIN:
                handleJoin(session, appointmentId);
                break;
            case MESSAGE_TYPE_OFFER:
            case MESSAGE_TYPE_ANSWER:
            case MESSAGE_TYPE_ICE:
                handleForwarding(session, appointmentId, message);
                break;
            default:
                logger.warn("Unknown message type '{}' from session {}",
                        signalingMessage.getType(), session.getId());
        }
    }

    /**
     * Handles user joining a video call room.
     * - Creates room if doesn't exist
     * - Rejects if room is full (max 2 users)
     * - Notifies existing user that peer has joined
     */
    private void handleJoin(WebSocketSession session, String appointmentId) throws IOException {
        rooms.computeIfAbsent(appointmentId, k -> Collections.synchronizedSet(new HashSet<>()));
        Set<WebSocketSession> room = rooms.get(appointmentId);

        if (room.size() >= MAX_ROOM_SIZE) {
            logger.warn("Room {} is full, rejecting session {}", appointmentId, session.getId());
            return;
        }

        notifyExistingMembers(room, appointmentId);

        room.add(session);
        session.getAttributes().put(ATTR_APPOINTMENT_ID, appointmentId);

        logger.info("Session {} joined room {}", session.getId(), appointmentId);

        sendRoomJoinedConfirmation(session, appointmentId, room.size() > 1);
    }

    // Notify existing room member that a new user has joined
    private void notifyExistingMembers(Set<WebSocketSession> room, String appointmentId)
            throws IOException {
        for (WebSocketSession existingSession : room) {
            if (existingSession.isOpen()) {
                sendMessage(existingSession, MESSAGE_TYPE_USER_JOINED, appointmentId, null);
            }
        }
    }

    // Confirm to joining user that they successfully joined, and if peer is already
    // present
    private void sendRoomJoinedConfirmation(WebSocketSession session, String appointmentId,
            boolean hasPeer) throws IOException {
        Map<String, Object> response = Map.of(
                "type", MESSAGE_TYPE_ROOM_JOINED,
                "appointmentId", appointmentId,
                "hasPeer", hasPeer);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(response)));
    }

    private void sendMessage(WebSocketSession session, String type, String appointmentId,
            Object payload) throws IOException {
        Map<String, Object> message;
        if (payload == null) {
            message = Map.of(
                    "type", type,
                    "appointmentId", appointmentId);
        } else {
            message = Map.of(
                    "type", type,
                    "appointmentId", appointmentId,
                    "payload", payload);
        }
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
    }

    /**
     * Forwards WebRTC signaling messages (OFFER, ANSWER, ICE) to the other peer in
     * the room.
     * This enables peer-to-peer WebRTC connection setup without server processing
     * the media.
     */
    private void handleForwarding(WebSocketSession senderSession, String appointmentId,
            TextMessage message) throws IOException {
        Set<WebSocketSession> room = rooms.get(appointmentId);

        if (room == null) {
            logger.error("Room {} not found for forwarding from session {}",
                    appointmentId, senderSession.getId());
            return;
        }

        logger.debug("Forwarding message to room {}", appointmentId);

        // Send message to everyone in room except the sender
        for (WebSocketSession session : room) {
            if (session.isOpen() && !session.getId().equals(senderSession.getId())) {
                session.sendMessage(message);
                logger.debug("Message forwarded to session {}", session.getId());
            }
        }
    }

    /**
     * Cleanup when user disconnects.
     * Removes user from room and deletes empty rooms.
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String appointmentId = (String) session.getAttributes().get(ATTR_APPOINTMENT_ID);

        if (appointmentId == null) {
            return;
        }

        Set<WebSocketSession> room = rooms.get(appointmentId);
        if (room != null) {
            room.remove(session);
            logger.info("Session {} removed from room {}", session.getId(), appointmentId);

            if (room.isEmpty()) {
                rooms.remove(appointmentId);
                logger.info("Room {} is empty and removed", appointmentId);
            }
        }

        super.afterConnectionClosed(session, status);
    }
}
