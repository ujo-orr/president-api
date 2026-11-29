package kr.presidents.archive.presence;

import jakarta.annotation.PreDestroy;
import jakarta.websocket.Session;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.adapter.NativeWebSocketSession;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@ConditionalOnWebApplication
final class PresenceWebSocketHandler extends TextWebSocketHandler {
    private static final long HEARTBEAT_INTERVAL = TimeUnit.SECONDS.toNanos(10);
    private static final long PONG_TIMEOUT = TimeUnit.SECONDS.toNanos(30);
    private static final int FRAME_LIMIT = 256;
    private static final long SEND_TIMEOUT_MS = 1_000L;
    private static final int VISITOR_LIMIT = 8;
    private final int sessionLimit;
    private final ConcurrentHashMap<String, ActiveSession> sessions = new ConcurrentHashMap<>();
    private final AtomicLong revision = new AtomicLong();
    private final LongSupplier nanoTime;
    private final ExecutorService delivery;
    private long publishedRevision;
    private long lastHeartbeat;

    PresenceWebSocketHandler() {
        this(System::nanoTime, 128, Executors.newVirtualThreadPerTaskExecutor());
    }

    PresenceWebSocketHandler(LongSupplier nanoTime, int sessionLimit, ExecutorService delivery) {
        this.nanoTime = nanoTime;
        this.sessionLimit = sessionLimit;
        this.delivery = delivery;
        lastHeartbeat = nanoTime.getAsLong();
    }

    private record ActiveSession(WebSocketSession socket, UUID visitorId, AtomicLong lastPongAt) {}

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        UUID visitorId = readVisitorId(session.getUri());
        if (visitorId == null) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        session.setTextMessageSizeLimit(FRAME_LIMIT);
        session.setBinaryMessageSizeLimit(FRAME_LIMIT);
        if (session instanceof NativeWebSocketSession nativeSession) {
            Session transport = nativeSession.getNativeSession(Session.class);
            if (transport != null) {
                transport.getUserProperties().put("org.apache.tomcat.websocket.BLOCKING_SEND_TIMEOUT", SEND_TIMEOUT_MS);
            }
        }

        if (!register(session, visitorId)) {
            session.close(CloseStatus.SERVICE_OVERLOAD);
        }
    }

    // 전체 및 방문자별 활성 세션 수 제한
    private synchronized boolean register(WebSocketSession session, UUID visitorId) {
        if (sessions.containsKey(session.getId())) return true;
        if (!session.isOpen() || sessions.size() >= sessionLimit
                || sessions.values().stream().filter(active -> active.visitorId().equals(visitorId)).count() >= VISITOR_LIMIT) {
            return false;
        }
        sessions.put(session.getId(), new ActiveSession(session, visitorId, new AtomicLong(nanoTime.getAsLong())));
        revision.incrementAndGet();
        return true;
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        ActiveSession active = activeSession(session);
        if (active != null) remove(active);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        afterConnectionClosed(session, CloseStatus.SERVER_ERROR);
        close(session, CloseStatus.SERVER_ERROR);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        afterConnectionClosed(session, CloseStatus.POLICY_VIOLATION);
        close(session, CloseStatus.POLICY_VIOLATION);
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, PongMessage message) {
        sessions.computeIfPresent(session.getId(), (id, active) -> {
            if (active.socket() == session) active.lastPongAt().set(nanoTime.getAsLong());
            return active;
        });
    }

    // 주기 집계와 잠금 밖의 세션별 전송
    @Scheduled(fixedDelay = 500)
    void publishUpdates() {
        long now = nanoTime.getAsLong();
        boolean heartbeat = now - lastHeartbeat >= HEARTBEAT_INTERVAL;
        long nextRevision = revision.get();
        if (!heartbeat && nextRevision == publishedRevision) return;
        if (heartbeat) lastHeartbeat = now;

        var expired = sessions.values().stream().filter(active -> expire(active, now)).toList();
        List<ActiveSession> recipients = List.copyOf(sessions.values());
        long count = recipients.stream().map(ActiveSession::visitorId).distinct().count();
        TextMessage message = new TextMessage("{\"activeConnections\":" + count + "}");
        var sends = recipients.stream()
                .map(active -> CompletableFuture.runAsync(() -> send(active, message, heartbeat), delivery))
                .toList();
        var closes = expired.stream()
                .map(active -> CompletableFuture.runAsync(() -> close(active.socket(), CloseStatus.SESSION_NOT_RELIABLE), delivery))
                .toArray(CompletableFuture<?>[]::new);
        CompletableFuture.allOf(sends.toArray(CompletableFuture<?>[]::new)).join();
        CompletableFuture.allOf(closes).join();
        publishedRevision = nextRevision;
    }

    private void send(ActiveSession active, TextMessage message, boolean heartbeat) {
        if (activeSession(active.socket()) != active) return;
        try {
            if (heartbeat) active.socket().sendMessage(new PingMessage());
            active.socket().sendMessage(message);
        } catch (IOException | IllegalStateException exception) {
            if (remove(active)) close(active.socket(), CloseStatus.SERVER_ERROR);
        }
    }

    private ActiveSession activeSession(WebSocketSession session) {
        ActiveSession active = sessions.get(session.getId());
        return active != null && active.socket() == session ? active : null;
    }

    private boolean remove(ActiveSession active) {
        if (!sessions.remove(active.socket().getId(), active)) return false;
        revision.incrementAndGet();
        return true;
    }

    private boolean expire(ActiveSession active, long now) {
        String id = active.socket().getId();
        if (active.socket().isOpen() && now - active.lastPongAt().get() < PONG_TIMEOUT) return false;
        return sessions.computeIfPresent(id, (key, current) -> {
            if (active != current || (current.socket().isOpen() && now - current.lastPongAt().get() < PONG_TIMEOUT)) {
                return current;
            }
            revision.incrementAndGet();
            return null;
        }) == null;
    }

    static UUID readVisitorId(URI uri) {
        if (uri == null || uri.getRawQuery() == null || uri.getRawQuery().length() > 64) return null;
        var query = UriComponentsBuilder.fromUri(uri).build().getQueryParams();
        var ids = query.get("visitorId");
        if (query.size() != 1 || ids == null || ids.size() != 1) return null;
        String raw = ids.getFirst();
        if (raw == null || raw.length() != 36) return null;
        try {
            UUID id = UUID.fromString(raw);
            return id.version() == 4 && id.variant() == 2 && id.toString().equalsIgnoreCase(raw) ? id : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static void close(WebSocketSession session, CloseStatus status) {
        try {
            if (session.isOpen()) session.close(status);
        } catch (IOException | IllegalStateException ignored) {
            // 활성 집계에서 분리된 연결
        }
    }

    @PreDestroy
    void shutdown() {
        delivery.shutdownNow();
    }
}
