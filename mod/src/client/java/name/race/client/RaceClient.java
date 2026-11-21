package name.race.client;

import net.fabricmc.api.ClientModInitializer;

public class RaceClient implements ClientModInitializer {
	static final String URI_STRING = "ws://localhost:8080/ws";
	private RaceWebSocket webSocket;

	@Override
	public void onInitializeClient() {
		webSocket = new RaceWebSocket(URI_STRING);
	}
}