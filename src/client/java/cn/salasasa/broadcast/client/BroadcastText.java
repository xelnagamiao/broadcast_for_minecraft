package cn.salasasa.broadcast.client;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;

public final class BroadcastText {
    private BroadcastText() {}

    public static String tr(String key, Object... args) {
        return Component.translatable("broadcast_for_minecraft.ui." + key, args).getString();
    }

    public static String game(String id) {
        return switch (id) {
            case "shogi", "xiangqi", "chess" -> tr("filter." + id);
            case "go_19", "go_13", "go_9" -> tr("go_size", id.substring(3));
            case "gomoku" -> tr("gomoku");
            case "gomoku_19_legacy" -> tr("gomoku_legacy");
            default -> id.isEmpty() ? tr("board") : id;
        };
    }

    public static String string(JsonObject object, String key) {
        return object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsString() : "";
    }

    public static String players(String first, String second) {
        return first.isEmpty() && second.isEmpty() ? "" : tr("players", name(first, "empty_seat"), name(second, "empty_seat"));
    }

    public static String name(String value, String fallback) {
        return value.isEmpty() ? tr(fallback) : value;
    }
}
