package name.race;

import net.fabricmc.api.ModInitializer;

import net.minecraft.advancements.DisplayInfo;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Race implements ModInitializer {
	public static final String MOD_ID = "race";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		AchievementCallback.EVENT.register((player, advancement) -> {
			boolean announced = advancement.value().display()
					.map(DisplayInfo::announceToChat)
					.orElse(false);
			if (announced) {
				LOGGER.info("{} earned advancement: {}", player.getName().getString(), advancement.id());
			}
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
