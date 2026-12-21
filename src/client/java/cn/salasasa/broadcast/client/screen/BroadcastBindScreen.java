package cn.salasasa.broadcast.client.screen;

import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.client.BroadcastText;
import cn.salasasa.broadcast.client.platform.BroadcastClientPlatform;
import cn.salasasa.broadcast.network.BroadcastPayloads;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class BroadcastBindScreen extends Screen {
    private enum Filter {
        ALL("all", 0xFF2B3742, 0xFF839FB6), MAHJONG("mahjong", 0xFF1C4036, 0xFF58B994),
        SHOGI("shogi", 0xFF483923, 0xFFCD9C55), GO("go", 0xFF333B47, 0xFFABC0D6),
        XIANGQI("xiangqi", 0xFF482D30, 0xFFD78483), CHESS("chess", 0xFF383047, 0xFFC397DC),
        STAND("stand", 0xFF243B4A, 0xFF6BB6DF), WALL("wall", 0xFF294347, 0xFF65C7CB);

        final String translation;
        final int background;
        final int accent;

        Filter(String id, int background, int accent) {
            translation = "broadcast_for_minecraft.ui.filter." + id;
            this.background = background;
            this.accent = accent;
        }

        static Filter of(JsonObject source) {
            String kind = source.get("kind").getAsString();
            if ("MAHJONG".equals(kind)) return MAHJONG;
            if ("CAMERA".equals(kind) && source.has("stand")) return source.get("stand").getAsBoolean() ? STAND : WALL;
            if (!source.has("game")) return ALL;
            String game = source.get("game").getAsString();
            if (game.startsWith("go_") || game.startsWith("gomoku")) return GO;
            return switch (game) {
                case "shogi" -> SHOGI;
                case "xiangqi" -> XIANGQI;
                case "chess" -> CHESS;
                default -> ALL;
            };
        }
    }

    private record SourceEntry(String dim, BlockPos pos, Filter category, String label) {}

    private final BlockPos masterPos;
    private final String boundLabel;
    private final List<SourceEntry> entries = new ArrayList<>();
    private final List<Button> filterButtons = new ArrayList<>();
    private Filter selectedFilter = Filter.ALL;
    private SourceList sourceList;
    private Button photoButton;
    private Button delayButton;
    private Button unbindButton;
    private final List<Button> delayOptions = new ArrayList<>();
    private static int photoDelay = 5;
    private boolean delayOpen;
    private int panelX, panelW;
    private int footerY;

    public BroadcastBindScreen(BlockPos masterPos, String boundLabel, String sourcesJson) {
        super(Component.translatable("broadcast_for_minecraft.ui.title"));
        this.masterPos = masterPos.immutable();
        this.boundLabel = boundLabel == null ? "" : boundLabel;
        if (sourcesJson == null || sourcesJson.isEmpty()) return;
        try {
            for (JsonElement element : JsonParser.parseString(sourcesJson).getAsJsonArray()) {
                if (!element.isJsonObject()) continue;
                JsonObject source = element.getAsJsonObject();
                if (!source.has("dim") || !source.has("x") || !source.has("y") || !source.has("z")
                        || !source.has("kind")) continue;
                var pos = new BlockPos(source.get("x").getAsInt(), source.get("y").getAsInt(), source.get("z").getAsInt());
                var category = Filter.of(source);
                entries.add(new SourceEntry(source.get("dim").getAsString(), pos, category, sourceLabel(source, category, pos)));
            }
        } catch (RuntimeException ignored) {}
    }

    private static String sourceLabel(JsonObject source, Filter category, BlockPos pos) {
        String kind = BroadcastText.string(source, "kind");
        if (source.has("label") && !source.has("name") && !source.has("s0")) return source.get("label").getAsString();
        String label = switch (kind) {
            case "CAMERA", "MAHJONG" -> Component.translatable(category.translation).getString();
            case "BOARD" -> BroadcastText.game(BroadcastText.string(source, "game"));
            case "DEMO" -> BroadcastText.tr("demo_source", BroadcastText.game(BroadcastText.string(source, "game")));
            default -> BroadcastText.tr("board");
        };
        String name = BroadcastText.string(source, "name");
        String players = BroadcastText.players(BroadcastText.string(source, "s0"), BroadcastText.string(source, "s1"));
        String details = name.isEmpty() ? players : name;
        return "[" + label + "] " + (details.isEmpty() ? "" : details + " ")
                + "(" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")";
    }

    public void keepFilterFrom(BroadcastBindScreen previous) {
        if (masterPos.equals(previous.masterPos)) selectedFilter = previous.selectedFilter;
    }

    private BroadcastScreenBlockEntity screenBlock() {
        return minecraft.level != null
                && minecraft.level.getBlockEntity(masterPos) instanceof BroadcastScreenBlockEntity screen ? screen : null;
    }

    private void send(String action) {
        BroadcastClientPlatform.get().sendToServer(new BroadcastPayloads.BindActionPayload(masterPos, action, "", BlockPos.ZERO));
    }

    private void bind(SourceEntry entry) {
        BroadcastClientPlatform.get().sendToServer(new BroadcastPayloads.BindActionPayload(
                masterPos, "BIND", entry.dim(), entry.pos()));
        onClose();
    }

    @Override
    protected void init() {
        panelW = Math.min(460, width - 18);
        panelX = (width - panelW) / 2;
        int listTop = 42;
        footerY = height - 49;
        int sidebarW = Math.min(112, panelW / 3);
        int listX = panelX + sidebarW + 12;
        int listH = Math.max(1, footerY - listTop - 4);
        sourceList = addRenderableWidget(new SourceList(minecraft, listX, panelX + panelW - 8 - listX, listH, listTop));

        Filter[] filters = Filter.values();
        filterButtons.clear();
        int filterStep = Math.min(21, listH / filters.length);
        if (filterStep >= 15) {
            for (int i = 0; i < filters.length; i++) {
                Filter filter = filters[i];
                filterButtons.add(addRenderableWidget(Button.builder(Component.translatable(filter.translation), button -> {
                    selectedFilter = filter;
                    rebuildList();
                    updateFilters();
                }).bounds(panelX + 6, listTop + i * filterStep, sidebarW, filterStep - 2).build()));
            }
            updateFilters();
        } else {
            addRenderableWidget(Button.builder(Component.translatable(selectedFilter.translation), button -> {
                selectedFilter = filters[(selectedFilter.ordinal() + 1) % filters.length];
                button.setMessage(Component.translatable(selectedFilter.translation));
                rebuildList();
            }).bounds(panelX + 6, listTop, sidebarW, 19).build());
        }
        rebuildList();

        int half = (panelW - 16) / 2;
        var screen = screenBlock();
        var spectators = addRenderableWidget(Button.builder(spectatorsLabel(screen == null || screen.isShowSpectators()),
                button -> {
                    send("TOGGLE_SPECTATORS");
                    var latest = screenBlock();
                    button.setMessage(spectatorsLabel(latest != null && !latest.isShowSpectators()));
                }).bounds(panelX + 6, footerY, half, 19).build());
        spectators.active = screen != null;
        int delayWidth = Math.min(70, half / 2);
        int photoX = panelX + 10 + half;
        photoButton = addRenderableWidget(Button.builder(Component.translatable("broadcast_for_minecraft.ui.photo"), button -> {
            BroadcastClientPlatform.get().sendToServer(new BroadcastPayloads.PhotoStartPayload(masterPos, photoDelay));
        }).bounds(photoX, footerY, half - delayWidth - 3, 19).build());
        delayButton = addRenderableWidget(Button.builder(delayLabel(), button -> setDelayOpen(!delayOpen))
                .bounds(photoX + half - delayWidth, footerY, delayWidth, 19).build());
        delayOptions.clear();
        var delays = BroadcastScreenBlockEntity.PHOTO_DELAYS;
        for (int i = 0; i < delays.size(); i++) {
            int delay = delays.get(i);
            var option = addRenderableWidget(Button.builder(secondsLabel(delay), button -> {
                photoDelay = delay;
                setDelayOpen(false);
                setFocused(delayButton);
            }).bounds(delayButton.getX(), footerY - (delays.size() - i) * 18, delayWidth, 18).build());
            delayOptions.add(option);
        }
        setDelayOpen(false);

        int buttonW = (panelW - 20) / 3;
        int bottomY = footerY + 22;
        addRenderableWidget(Button.builder(Component.translatable("broadcast_for_minecraft.ui.refresh"), b -> send("REFRESH"))
                .bounds(panelX + 6, bottomY, buttonW, 19).build());
        unbindButton = addRenderableWidget(Button.builder(Component.translatable("broadcast_for_minecraft.ui.unbind"), b -> {
            var current = screenBlock();
            if (current != null && current.hasBinding()) {
                send("UNBIND");
                onClose();
            }
        }).bounds(panelX + 10 + buttonW, bottomY, buttonW, 19).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(panelX + 14 + 2 * buttonW, bottomY, buttonW, 19).build());
        updateButtons();
    }

    private static Component secondsLabel(int seconds) {
        return Component.translatable("broadcast_for_minecraft.ui.photo_delay", seconds);
    }

    private static Component delayLabel() {
        return Component.empty().append(secondsLabel(photoDelay)).append(" ▾");
    }

    private void setDelayOpen(boolean open) {
        delayOpen = open;
        delayButton.setMessage(delayLabel());
        for (Button option : delayOptions) {
            //? if >=26.4 {
            /*option.setVisible(open);
            *///?} else {
            option.visible = open;
            //?}
        }
    }

    //? if >=1.21.9 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (delayOpen) {
            for (Button option : delayOptions) {
                if (option.mouseClicked(event, doubleClick)) return true;
            }
            if (!delayButton.isMouseOver(event.x(), event.y())) {
                setDelayOpen(false);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (delayOpen && event.key() == InputConstants.KEY_ESCAPE) {
            setDelayOpen(false);
            setFocused(delayButton);
            return true;
        }
        return super.keyPressed(event);
    }
    *///?} else {
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (delayOpen) {
            for (Button option : delayOptions) {
                if (option.mouseClicked(x, y, button)) return true;
            }
            if (!delayButton.isMouseOver(x, y)) {
                setDelayOpen(false);
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (delayOpen && key == InputConstants.KEY_ESCAPE) {
            setDelayOpen(false);
            setFocused(delayButton);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
    //?}

    private void updateFilters() {
        for (int i = 0; i < filterButtons.size(); i++) {
            filterButtons.get(i).active = Filter.values()[i] != selectedFilter;
        }
    }

    private void rebuildList() {
        sourceList.update(entries.stream().filter(entry -> selectedFilter == Filter.ALL || entry.category() == selectedFilter)
                .map(SourceRow::new).toList());
    }

    private static Component spectatorsLabel(boolean show) {
        return Component.translatable(show ? "broadcast_for_minecraft.ui.spectators_on" : "broadcast_for_minecraft.ui.spectators_off");
    }

    @Override
    public void tick() {
        updateButtons();
    }

    private void updateButtons() {
        var screen = screenBlock();
        boolean bound = screen != null && screen.hasBinding();
        //? if >=1.20.5 {
        photoButton.active = bound && screen.photoSeconds() == 0
                && BroadcastClientPlatform.get().canSendToServer(BroadcastPayloads.PhotoStartPayload.TYPE);
        //?} else {
        /*photoButton.active = bound && screen.photoSeconds() == 0
                && BroadcastClientPlatform.get().canSendToServer(BroadcastPayloads.PhotoStartPayload.ID);
        *///?}
        unbindButton.active = bound;
    }

    private void drawPanelBackground(GuiGraphics g) {
        g.fill(0, 0, width, height, 0xAA0C1016);
        g.fill(panelX, 8, panelX + panelW, height - 4, 0xEE161C24);
        g.fill(panelX, 8, panelX + panelW, 10, 0xFF29B6F6);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFFFFFFF);
        String status = boundLabel.isEmpty() ? Component.translatable("broadcast_for_minecraft.ui.unbound").getString()
                : Component.translatable("broadcast_for_minecraft.ui.bound_prefix").getString() + boundLabel;
        g.drawCenteredString(font, font.plainSubstrByWidth(status, panelW - 12), width / 2, 28,
                boundLabel.isEmpty() ? 0xFFB0BEC5 : 0xFFA5D6A7);
    }

    private void drawEmptyOverlay(GuiGraphics g) {
        if (sourceList.children().isEmpty()) {
            String empty = Component.translatable(selectedFilter == Filter.ALL
                    ? "broadcast_for_minecraft.ui.empty" : "broadcast_for_minecraft.ui.filter_empty").getString();
            g.drawCenteredString(font, font.plainSubstrByWidth(empty, sourceList.listWidth() - 12),
                    sourceList.listX() + sourceList.listWidth() / 2, sourceList.listY() + 10, 0xFFB0BEC5);
        }
    }

    //? if >=26.4 {
    /*@Override
    public void extractBackground(GuiGraphics g) {
        drawPanelBackground(g);
    }

    @Override
    public void extractRenderState(GuiGraphics g) {
        super.extractRenderState(g);
        drawEmptyOverlay(g);
    }
    *///?} else if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        drawPanelBackground(g);
    }

    @Override
    public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        drawEmptyOverlay(g);
    }
    *///?} else if >=1.20.5 {
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        drawPanelBackground(g);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        drawEmptyOverlay(g);
    }
    //?} else {
    /*@Override
    public void renderBackground(GuiGraphics g) {
        drawPanelBackground(g);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        drawPanelBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        drawEmptyOverlay(g);
    }
    *///?}

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class SourceList extends ObjectSelectionList<SourceRow> {
        private final int listX, listY, listW, listH;
        SourceList(Minecraft client, int x, int width, int height, int y) {
            //? if >=1.20.5 {
            super(client, width, height, y, 21);
            setX(x);
            //?} else {
            /*super(client, width, height, y, y + height, 21);
            setLeftPos(x);
            *///?}
            this.listX = x; this.listY = y; this.listW = width; this.listH = height;
            centerListVertically = false;
        }
        int listX() { return listX; }
        int listY() { return listY; }
        int listWidth() { return listW; }

        void update(List<SourceRow> rows) {
            replaceEntries(rows);
            setScrollAmount(0);
        }

        @Override public int getRowWidth() { return listW - 18; }
        //? if >=1.21.11 {
        /*@Override protected int scrollBarX() { return listX + listW - 8; }
        *///?} else {
        @Override protected int getScrollbarPosition() { return listX + listW - 8; }
        //?}
        //? if >=26.1 {
        /*@Override protected void extractListBackground(GuiGraphics g) {
            g.fill(listX, listY, listX + listW, listY + listH, 0xFF10161C);
        }
        @Override protected void extractListSeparators(GuiGraphics g) {}
        *///?} else if >=1.20.5 {
        @Override protected void renderListBackground(GuiGraphics g) {
            g.fill(listX, listY, listX + listW, listY + listH, 0xFF10161C);
        }
        @Override protected void renderListSeparators(GuiGraphics g) {}
        //?}
    }

    private final class SourceRow extends ObjectSelectionList.Entry<SourceRow> {
        private final SourceEntry source;

        SourceRow(SourceEntry source) {
            this.source = source;
        }

        @Override public Component getNarration() { return Component.literal(source.label()); }

        private void drawRow(GuiGraphics g, int x, int y, int width, int height, boolean hovered) {
            boolean highlight = hovered || isFocused();
            Filter category = source.category();
            g.fill(x, y, x + width, y + height, category.background);
            if (highlight) g.fill(x, y, x + width, y + height, 0x24FFFFFF);
            g.fill(x, y, x + 2, y + height, category.accent);
            g.drawString(font, font.plainSubstrByWidth(source.label(), width - 15), x + 8,
                    y + (height - font.lineHeight) / 2, 0xFFF5F8FA);
        }

        //? if >=26.4 {
        /*@Override
        public void extractContent(GuiGraphics g, boolean hovered) {
            drawRow(g, getContentX(), getContentY(), getContentWidth(), getContentHeight(), hovered);
        }
        *///?} else if >=26.1 {
        /*@Override
        public void extractContent(GuiGraphics g, int mouseX, int mouseY, boolean hovered, float partialTick) {
            drawRow(g, getContentX(), getContentY(), getContentWidth(), getContentHeight(), hovered);
        }
        *///?} else if >=1.21.11 {
        /*@Override
        public void renderContent(GuiGraphics g, int mouseX, int mouseY, boolean hovered, float partialTick) {
            drawRow(g, getContentX(), getContentY(), getContentWidth(), getContentHeight(), hovered);
        }
        *///?} else {
        @Override
        public void render(GuiGraphics g, int index, int y, int x, int width, int height,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            drawRow(g, x, y, width, height, hovered);
        }
        //?}

        //? if >=1.21.9 {
        /*@Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (event.buttonInfo().button() != 0) return false;
            bind(source);
            return true;
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            int key = event.key();
            if (key != InputConstants.KEY_RETURN && key != InputConstants.KEY_NUMPADENTER && key != InputConstants.KEY_SPACE) return false;
            bind(source);
            return true;
        }
        *///?} else {
        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button != 0) return false;
            bind(source);
            return true;
        }

        @Override
        public boolean keyPressed(int key, int scanCode, int modifiers) {
            if (key != InputConstants.KEY_RETURN && key != InputConstants.KEY_NUMPADENTER && key != InputConstants.KEY_SPACE) return false;
            bind(source);
            return true;
        }
        //?}
    }
}
