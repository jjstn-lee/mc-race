package name.race;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.advancements.AdvancementHolder;

public interface AchievementCallback {
    Event<AchievementCallback> EVENT = EventFactory.createArrayBacked(
            AchievementCallback.class,
            listeners -> (player, advancement) -> {
                for (AchievementCallback listener : listeners) {
                    listener.onAchievement(player, advancement);
                }
            }
    );

    void onAchievement(ServerPlayer player, AdvancementHolder advancement);
}
