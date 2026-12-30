package name.race.client;

import name.race.Race;
import name.race.RaceMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class RoomCodeScreen extends Screen {
    private final String code;

    public RoomCodeScreen(String code) {
        super(Component.literal("Room"));
        this.code = code;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        addRenderableWidget(Button.builder(
                Component.literal("Start Race"),
                btn -> Race.WS.send(RaceMessages.startRace())
        ).bounds(centerX - 101, centerY + 20, 202, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("Copy Code"),
                btn -> Minecraft.getInstance().keyboardHandler.setClipboard(code)
        ).bounds(centerX - 101, centerY + 46, 98, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("Done"),
                btn -> onClose()
        ).bounds(centerX + 3, centerY + 46, 98, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.extractMenuBackground(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        graphics.centeredText(this.font, "Room Code", centerX, centerY - 40, 0xFFFFFFFF);
        graphics.centeredText(this.font, code, centerX, centerY - 20, 0xFFFFFF55);
        graphics.centeredText(this.font, "Share this code with your friends!", centerX, centerY, 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(null);
    }
}
