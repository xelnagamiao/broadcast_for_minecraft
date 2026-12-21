package cn.salasasa.broadcast.client.screen;

import cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity;
import cn.salasasa.broadcast.client.BroadcastText;
import cn.salasasa.broadcast.client.platform.BroadcastClientPlatform;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Interactive pan/tilt/zoom angle adjustment UI for the 2-meter Stand Camera (立式摄像机).
 */
public class CameraAdjustScreen extends Screen {
    private final BlockPos camPos;
    private float yaw;
    private float pitch;
    private float fov;
    private final String label;

    public CameraAdjustScreen(BlockPos camPos, float yaw, float pitch, float fov, String label) {
        super(Component.translatable("broadcast_for_minecraft.ui.cam_adjust_title"));
        this.camPos = camPos.immutable();
        this.yaw = yaw;
        this.pitch = pitch;
        this.fov = fov;
        this.label = label == null ? "" : label;
    }

    private void apply() {
        yaw = BroadcastCameraBlockEntity.wrapYaw(yaw);
        pitch = BroadcastCameraBlockEntity.clampPitch(pitch);
        fov = Math.max(28f, Math.min(95f, fov));
        BroadcastClientPlatform.get().sendToServer(new BroadcastPayloads.CameraAdjustPayload(camPos, yaw, pitch, fov, label));
    }

    @Override
    protected void init() {
        super.init();
        clearWidgets();
        int cx = this.width / 2;
        int top = this.height / 2 - 64;

        // Row 1: Horizontal Yaw
        int y1 = top + 24;
        addRenderableWidget(Button.builder(Component.literal("-30°"), b -> { yaw -= 30f; apply(); }).bounds(cx - 110, y1, 42, 18).build());
        addRenderableWidget(Button.builder(Component.literal("-5°"),  b -> { yaw -= 5f;  apply(); }).bounds(cx - 64,  y1, 36, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+5°"),  b -> { yaw += 5f;  apply(); }).bounds(cx + 28,  y1, 36, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+30°"), b -> { yaw += 30f; apply(); }).bounds(cx + 68,  y1, 42, 18).build());

        // Row 2: Vertical Pitch
        int y2 = top + 52;
        addRenderableWidget(Button.builder(Component.literal("-15°"), b -> { pitch -= 15f; apply(); }).bounds(cx - 110, y2, 46, 18).build());
        addRenderableWidget(Button.builder(Component.literal("-5°"),  b -> { pitch -= 5f;  apply(); }).bounds(cx - 60,  y2, 32, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+5°"),  b -> { pitch += 5f;  apply(); }).bounds(cx + 28,  y2, 32, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+15°"), b -> { pitch += 15f; apply(); }).bounds(cx + 64,  y2, 46, 18).build());

        // Row 3: Zoom / FOV
        int y3 = top + 80;
        addRenderableWidget(Button.builder(Component.literal("-5°"), b -> { fov -= 5f; apply(); }).bounds(cx - 110, y3, 56, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("broadcast_for_minecraft.ui.cam_default"), b -> { fov = 60f; pitch = 0f; apply(); }).bounds(cx - 28, y3, 56, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+5°"), b -> { fov += 5f; apply(); }).bounds(cx + 54, y3, 56, 18).build());

        // Row 4: Quick aim at player + Close
        int y4 = top + 108;
        addRenderableWidget(Button.builder(Component.translatable("broadcast_for_minecraft.ui.cam_match_view"), b -> {
            var p = Minecraft.getInstance().player;
            if (p != null) {
                yaw = BroadcastCameraBlockEntity.wrapYaw(p.getYRot());
                pitch = BroadcastCameraBlockEntity.clampPitch(p.getXRot());
                apply();
            }
        }).bounds(cx - 110, y4, 108, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(cx + 4, y4, 106, 20).build());
    }

    private void drawPanel(GuiGraphics g) {
        int cx = this.width / 2;
        int top = this.height / 2 - 64;
        g.fill(cx - 122, top, cx + 122, top + 136, 0xEE161C24);
        g.fill(cx - 122, top, cx + 122, top + 2, 0xFF29B6F6);

        g.drawCenteredString(font, this.title, cx, top + 8, 0xFFFFFFFF);
        g.drawCenteredString(font, BroadcastText.tr("cam_yaw", Math.round(yaw)), cx, top + 29, 0xFFE0F7FA);
        g.drawCenteredString(font, BroadcastText.tr("cam_pitch", Math.round(pitch)), cx, top + 57, 0xFFFFE082);
        g.drawCenteredString(font, BroadcastText.tr("cam_fov", Math.round(fov)), cx, top + 85, 0xFFA5D6A7);
    }

    //? if >=26.4 {
    /*@Override
    public void extractRenderState(GuiGraphics g) {
        drawPanel(g);
        super.extractRenderState(g);
    }
    *///?} else if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        drawPanel(g);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }
    *///?} else {
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        drawPanel(g);
        super.render(g, mouseX, mouseY, partialTick);
    }
    //?}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
