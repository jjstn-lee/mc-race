package name.race;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

public class RaceWebSocket {
    private WebSocket webSocket;

    public RaceWebSocket(String uri) {
        HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .buildAsync(URI.create(uri), new WebSocket.Listener() {
                    @Override
                    public void onOpen(WebSocket ws) {
                        webSocket = ws;
                        ws.request(1);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                        ws.request(1);
                        return null;
                    }

                    @Override
                    public void onError(WebSocket ws, Throwable error) {
                        Race.LOGGER.error("[RACE] WebSocket error: {}", error.getMessage());
                    }
                });
    }

    public void send(String message) {
        if (webSocket != null) {
            webSocket.sendText(message, true);
        }
    }
}
