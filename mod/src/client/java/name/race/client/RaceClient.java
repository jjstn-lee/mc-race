package name.race.client;

import name.race.Race;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public class RaceClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Minecraft mc = Minecraft.getInstance();
        String playerName = mc.getUser().getName();

        Race.WS = new name.race.RaceWebSocket(Race.BACKEND_URI, playerName);

        // Global handler: chat notifications for in-game events.
        // Room creation/join responses are handled per-screen.
        Race.WS.addMessageHandler(msg -> {
            String type = msg.get("type").getAsString();
            switch (type) {
                case "advancement" -> {
                    String who = msg.get("playerName").getAsString();
                    String display = msg.get("displayName").getAsString();
                    mc.execute(() -> {
                        if (mc.player != null) {
                            mc.player.sendSystemMessage(
                                    Component.literal(who + " earned: " + display));
                        }
                    });
                }
                case "player_left" -> {
                    String who = msg.get("playerName").getAsString();
                    mc.execute(() -> {
                        if (mc.player != null) {
                            mc.player.sendSystemMessage(
                                    Component.literal(who + " left the race."));
                        }
                    });
                }
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen) {
                Screens.getWidgets(screen).add(Button.builder(
                        Component.literal("Create Room"),
                        btn -> client.setScreenAndShow(new CreateRoomScreen(screen))
                ).bounds(w / 2 - 101, h / 4 + 120, 98, 20).build());

                Screens.getWidgets(screen).add(Button.builder(
                        Component.literal("Join Room"),
                        btn -> client.setScreenAndShow(new JoinRoomScreen(screen))
                ).bounds(w / 2 + 3, h / 4 + 120, 98, 20).build());
            }
        });
    }
}
