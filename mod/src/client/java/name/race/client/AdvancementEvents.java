package name.race.client;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.advancements.AdvancementHolder;

public final class AdvancementEvents {
    public static final Event<Grant> GRANT = EventFactory.createArrayBacked(Grant.class,
            listeners -> advancement -> {
                for (Grant listener : listeners) {
                    listener.onGrant(advancement);
                }
            });

    @FunctionalInterface
    public interface Grant {
        void onGrant(AdvancementHolder advancement);
    }

    private AdvancementEvents() {}
}
