package name.race.client;

import name.race.Race;
import name.race.RaceMessages;
import name.race.RaceState;
import name.race.RaceWebSocket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class CreateRoomScreen extends Screen {
    private final Screen parent;
    private final RaceWebSocket.MessageHandler responseHandler;

    public CreateRoomScreen(Screen parent) {
        super(Component.literal("Create Room"));
        this.parent = parent;
        this.responseHandler = msg -> {
            if ("room_created".equals(msg.get("type").getAsString())) {
                String code = msg.get("roomCode").getAsString();
                RaceState.currentRoomCode = code;
                Minecraft.getInstance().execute(() ->
                        Minecraft.getInstance().setScreenAndShow(new RoomCodeScreen(code)));
            }
        };
    }

    @Override
    protected void init() {
        Race.WS.addMessageHandler(responseHandler);
        Race.WS.send(RaceMessages.createRoom());

        addRenderableWidget(Button.builder(
                Component.literal("Cancel"),
                btn -> Minecraft.getInstance().setScreenAndShow(parent)
        ).bounds(this.width / 2 - 50, this.height / 2 + 10, 100, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.extractMenuBackground(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, "Creating room...", this.width / 2, this.height / 2 - 20, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        Race.WS.removeMessageHandler(responseHandler);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(parent);
    }
}
