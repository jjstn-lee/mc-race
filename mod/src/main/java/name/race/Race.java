package name.race;

import net.fabricmc.api.ModInitializer;

import net.minecraft.advancements.DisplayInfo;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Race implements ModInitializer {
	public static final String MOD_ID = "race";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final String BACKEND_URI = "ws://localhost:8080/ws";

	// Initialized in RaceClient.onInitializeClient (client-side, where player name is available).
	public static RaceWebSocket WS;

	@Override
	public void onInitialize() {
		AchievementCallback.EVENT.register((player, advancement) -> {
			boolean announced = advancement.value().display()
					.map(DisplayInfo::announceToChat)
					.orElse(false);
			if (announced && RaceState.currentRoomCode != null && WS != null) {
				String playerName = player.getName().getString();
				String advancementId = advancement.id().toString();
				LOGGER.info("[RACE] {} earned advancement: {}", playerName, advancementId);
				WS.send(RaceMessages.advancement(playerName, advancementId));
			}
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
