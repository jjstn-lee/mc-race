package name.race;

import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;

public class RaceWebSocket {
    public interface MessageHandler {
        void onMessage(JsonObject message);
    }

    private WebSocket webSocket;
    private final String playerName;
    private final List<MessageHandler> handlers = new CopyOnWriteArrayList<>();
    private final StringBuilder buffer = new StringBuilder();
    private final Deque<String> pendingMessages = new ArrayDeque<>();

    public RaceWebSocket(String uri, String playerName) {
        this.playerName = playerName;
        HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .buildAsync(URI.create(uri), new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket ws) {
                        webSocket = ws;
                        ws.sendText(RaceMessages.register(playerName), true);
                        synchronized (pendingMessages) {
                            while (!pendingMessages.isEmpty()) {
                                ws.sendText(pendingMessages.poll(), true);
                            }
                        }
                        ws.request(1);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                        buffer.append(data);
                        if (last) {
                            String full = buffer.toString();
                            buffer.setLength(0);
                            JsonObject msg = RaceMessages.parse(full);
                            for (MessageHandler h : handlers) {
                                h.onMessage(msg);
                            }
                        }
                        ws.request(1);
                        return null;
                    }

                    @Override
                    public void onError(WebSocket ws, Throwable error) {
                        Race.LOGGER.error("[RACE] WebSocket error: {}", error.getMessage());
                    }
                });
    }

    public void addMessageHandler(MessageHandler handler) {
        handlers.add(handler);
    }

    public void removeMessageHandler(MessageHandler handler) {
        handlers.remove(handler);
    }

    public void send(String message) {
        if (webSocket != null) {
            webSocket.sendText(message, true);
        } else {
            synchronized (pendingMessages) {
                pendingMessages.add(message);
            }
        }
    }
}
