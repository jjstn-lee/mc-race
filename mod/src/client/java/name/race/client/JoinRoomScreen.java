package name.race.client;

import name.race.Race;
import name.race.RaceMessages;
import name.race.RaceState;
import name.race.RaceWebSocket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class JoinRoomScreen extends Screen {
    private final Screen parent;
    private final RaceWebSocket.MessageHandler responseHandler;
    private EditBox codeInput;
    private String errorMessage = null;

    public JoinRoomScreen(Screen parent) {
        super(Component.literal("Join Room"));
        this.parent = parent;
        this.responseHandler = msg -> {
            String type = msg.get("type").getAsString();
            if ("room_joined".equals(type)) {
                String code = msg.get("roomCode").getAsString();
                RaceState.currentRoomCode = code;
                Minecraft.getInstance().execute(() ->
                        Minecraft.getInstance().setScreenAndShow(new RoomCodeScreen(code)));
            } else if ("error".equals(type)) {
                String err = msg.get("message").getAsString();
                Minecraft.getInstance().execute(() -> this.errorMessage = err);
            }
        };
    }

    @Override
    protected void init() {
        Race.WS.addMessageHandler(responseHandler);

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        codeInput = new EditBox(this.font, centerX - 75, centerY - 10, 150, 20, Component.literal("Room Code"));
        codeInput.setMaxLength(4);
        codeInput.setHint(Component.literal("XXXX"));
        addRenderableWidget(codeInput);

        addRenderableWidget(Button.builder(
                Component.literal("Join"),
                btn -> {
                    String code = codeInput.getValue().trim().toUpperCase();
                    if (!code.isEmpty()) {
                        errorMessage = null;
                        Race.WS.send(RaceMessages.joinRoom(code));
                    }
                }
        ).bounds(centerX - 101, centerY + 20, 98, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("Cancel"),
                btn -> Minecraft.getInstance().setScreenAndShow(parent)
        ).bounds(centerX + 3, centerY + 20, 98, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.extractMenuBackground(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        graphics.centeredText(this.font, "Enter Room Code", centerX, centerY - 30, 0xFFFFFFFF);
        if (errorMessage != null) {
            graphics.centeredText(this.font, errorMessage, centerX, centerY + 48, 0xFFFF5555);
        }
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
