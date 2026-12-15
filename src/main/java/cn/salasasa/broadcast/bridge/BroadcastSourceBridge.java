package cn.salasasa.broadcast.bridge;

import cn.salasasa.broadcast.blockentity.BroadcastCameraBlockEntity;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zero-hard-dependency runtime bridge discovering and reading live tabletop states from:
 * - salasasa_for_minecraft (cn.satori.mahjong.TableBlockEntity)
 * - boardgames_for_minecraft (BoardGameBlockEntity & DemoBoardBlockEntity)
 * Runs cleanly even if either or both target mods are NOT installed!
 */
public final class BroadcastSourceBridge {
    private static final String MAHJONG_BE_CLASS = "cn.satori.mahjong.TableBlockEntity";
    private static final String BOARDGAME_BE_CLASS = "cn.salasasa.boardgames.blockentity.BoardGameBlockEntity";
    private static final String DEMO_BE_CLASS = "cn.salasasa.boardgames.blockentity.DemoBoardBlockEntity";

    public record SourceKey(String dim, BlockPos pos) {}

    private static final Map<SourceKey, String> TRACKED = new ConcurrentHashMap<>();

    private BroadcastSourceBridge() {}

    private static String dimId(ServerLevel level) {
        //? if >=1.21.11 {
        /*return level.dimension().identifier().toString();*/
        //? } else {
        return level.dimension().location().toString();
        //? }
    }

    public static void onBlockEntityLoad(BlockEntity be, ServerLevel level) {
        if (be instanceof BroadcastCameraBlockEntity) {
            TRACKED.put(new SourceKey(dimId(level), be.getBlockPos().immutable()), "CAMERA");
            return;
        }
        String cls = be.getClass().getName();
        if (MAHJONG_BE_CLASS.equals(cls)) {
            TRACKED.put(new SourceKey(dimId(level), be.getBlockPos().immutable()), "MAHJONG");
        } else if (BOARDGAME_BE_CLASS.equals(cls)) {
            TRACKED.put(new SourceKey(dimId(level), be.getBlockPos().immutable()), "BOARD");
        } else if (DEMO_BE_CLASS.equals(cls)) {
            TRACKED.put(new SourceKey(dimId(level), be.getBlockPos().immutable()), "DEMO");
        }
    }

    public static void onBlockEntityUnload(BlockEntity be, ServerLevel level) {
        TRACKED.remove(new SourceKey(dimId(level), be.getBlockPos()));
    }

    public static void clearAll() {
        TRACKED.clear();
    }

    public static ServerLevel resolveLevel(MinecraftServer server, String dimId) {
        if (server == null || dimId == null || dimId.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(dimId);
        if (rl == null) return null;
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, rl));
    }

    /** Lists all currently loaded Mahjong, Shogi, Go, Xiangqi, and Demo tables on the server as JSON. */
    public static String listAllSourcesJson(MinecraftServer server, BlockPos refPos) {
        JsonArray arr = new JsonArray();
        List<SourceKey> keys = new ArrayList<>(TRACKED.keySet());
        keys.sort((a, b) -> {
            double da = a.pos().distSqr(refPos);
            double db = b.pos().distSqr(refPos);
            return Double.compare(da, db);
        });

        for (SourceKey key : keys) {
            ServerLevel lvl = resolveLevel(server, key.dim());
            if (lvl == null || !lvl.isLoaded(key.pos())) continue;
            BlockEntity be = lvl.getBlockEntity(key.pos());
            if (be == null) {
                TRACKED.remove(key);
                continue;
            }
            String kind = TRACKED.get(key);
            JsonObject item = new JsonObject();
            item.addProperty("dim", key.dim());
            item.addProperty("x", key.pos().getX());
            item.addProperty("y", key.pos().getY());
            item.addProperty("z", key.pos().getZ());
            item.addProperty("kind", kind);
            if (be instanceof BroadcastCameraBlockEntity camera) {
                item.addProperty("stand", camera.isStandCamera());
                item.addProperty("name", camera.getLabel());
            } else if ("MAHJONG".equals(kind)) {
                String name = invokeString(be, "roomLabel");
                item.addProperty("name", name.isEmpty() ? invokeString(be, "gameId") : name);
            } else if ("BOARD".equals(kind) || "DEMO".equals(kind)) {
                item.addProperty("game", boardGameId(be, kind));
                if ("BOARD".equals(kind)) {
                    item.addProperty("s0", invokeStringInt(be, "getSeatName", 0));
                    item.addProperty("s1", invokeStringInt(be, "getSeatName", 1));
                }
            }
            arr.add(item);
        }
        return arr.toString();
    }

    private static String boardGameId(BlockEntity be, String kind) {
        try {
            Object game = be.getClass().getMethod("DEMO".equals(kind) ? "getActiveType" : "getGameType").invoke(be);
            return String.valueOf(game.getClass().getField("id").get(game));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return "";
        }
    }

    /** Captures a pure server-side live snapshot JSON from the bound Mahjong or Boardgame table. */
    public static String captureSnapshotJson(MinecraftServer server, String dimId, BlockPos pos) {
        ServerLevel lvl = resolveLevel(server, dimId);
        if (lvl == null || !lvl.isLoaded(pos)) {
            return makeStatusJson("OFFLINE", "unloaded", "");
        }
        BlockEntity be = lvl.getBlockEntity(pos);
        if (be == null) {
            return makeStatusJson("OFFLINE", "removed", "");
        }
        if (be instanceof BroadcastCameraBlockEntity cam) {
            return captureCameraSnapshot(cam, dimId, pos);
        }
        String cls = be.getClass().getName();
        try {
            if (MAHJONG_BE_CLASS.equals(cls)) {
                return captureMahjongSnapshot(be, dimId, pos);
            } else if (BOARDGAME_BE_CLASS.equals(cls)) {
                return captureBoardGameSnapshot(be, dimId, pos);
            } else if (DEMO_BE_CLASS.equals(cls)) {
                return captureDemoBoardSnapshot(be, dimId, pos);
            }
        } catch (Throwable t) {
            return makeStatusJson("ERROR", "read_failed", t.getClass().getSimpleName());
        }
        return makeStatusJson("OFFLINE", "unknown_source", "");
    }

    private static String captureCameraSnapshot(BroadcastCameraBlockEntity cam, String dimId, BlockPos pos) {
        JsonObject obj = new JsonObject();
        obj.addProperty("kind", "CAMERA");
        obj.addProperty("camKind", "CAMERA");
        obj.addProperty("dim", dimId);
        obj.addProperty("tx", pos.getX());
        obj.addProperty("ty", pos.getY());
        obj.addProperty("tz", pos.getZ());
        obj.addProperty("stand", cam.isStandCamera());
        obj.addProperty("mount", cam.getMountFace().getName());
        obj.addProperty("yaw", cam.getCamYaw());
        obj.addProperty("pitch", cam.getCamPitch());
        obj.addProperty("fov", cam.getCamFov());
        obj.addProperty("title", cam.getLabel());
        return obj.toString();
    }

    private static void addTargetCameraMeta(JsonObject obj, BlockEntity be, String dimId, BlockPos pos) {
        obj.addProperty("dim", dimId);
        obj.addProperty("tx", pos.getX());
        obj.addProperty("ty", pos.getY());
        obj.addProperty("tz", pos.getZ());
        String facingStr = "south";
        try {
            var bs = be.getBlockState();
            for (var prop : bs.getProperties()) {
                if ("facing".equals(prop.getName())) {
                    facingStr = String.valueOf(bs.getValue(prop)).toLowerCase();
                    break;
                }
            }
        } catch (Throwable ignored) {}
        obj.addProperty("facing", facingStr);
    }

    private static String captureBoardGameSnapshot(BlockEntity be, String dimId, BlockPos pos) throws Exception {
        Object state = be.getClass().getMethod("getBoardState").invoke(be);
        Object gType = state.getClass().getField("type").get(state);
        String gameId = String.valueOf(gType.getClass().getField("id").get(gType));
        int w = state.getClass().getField("width").getInt(state);
        int h = state.getClass().getField("height").getInt(state);
        int[][] cells = (int[][]) state.getClass().getField("cells").get(state);
        int turn = state.getClass().getField("turn").getInt(state);
        int winner = state.getClass().getField("winner").getInt(state);
        int moveCount = state.getClass().getField("moveCount").getInt(state);
        boolean inCheck = state.getClass().getField("inCheck").getBoolean(state);
        int lastToX = state.getClass().getField("lastToX").getInt(state);
        int lastToY = state.getClass().getField("lastToY").getInt(state);
        String s0 = invokeStringInt(be, "getSeatName", 0);
        String s1 = invokeStringInt(be, "getSeatName", 1);

        JsonObject obj = new JsonObject();
        obj.addProperty("kind", "BOARD");
        obj.addProperty("camKind", "BOARD");
        addTargetCameraMeta(obj, be, dimId, pos);
        obj.addProperty("game", gameId);
        obj.addProperty("w", w);
        obj.addProperty("h", h);
        obj.addProperty("turn", turn);
        obj.addProperty("activeChair", turn);
        try {
            var boardFacing = (Direction) be.getClass().getMethod("boardFacing").invoke(be);
            obj.addProperty("facing", boardFacing.getName());
            var mapSeat = be.getClass().getMethod("physicalSeatFor", int.class);
            s0 = invokeStringInt(be, "getSeatName", (int) mapSeat.invoke(be, 0));
            s1 = invokeStringInt(be, "getSeatName", (int) mapSeat.invoke(be, 1));
        } catch (ReflectiveOperationException ignored) {}
        try {
            double[] framing = (double[]) be.getClass().getMethod("getBroadcastCameraFraming").invoke(be);
            if (framing.length == 4) {
                obj.addProperty("boardTop", framing[0]);
                obj.addProperty("boardBack", framing[1]);
                obj.addProperty("boardHeight", framing[2]);
                obj.addProperty("boardFov", framing[3]);
            }
        } catch (ReflectiveOperationException ignored) {
            // Older boardgames versions can still use the fallback framing.
        }
        obj.addProperty("winner", winner);
        obj.addProperty("moves", moveCount);
        obj.addProperty("check", inCheck);
        obj.addProperty("lx", lastToX);
        obj.addProperty("ly", lastToY);
        obj.addProperty("s0", s0);
        obj.addProperty("s1", s1);
        obj.addProperty("cells", encodeCells(cells));
        return obj.toString();
    }

    private static String captureDemoBoardSnapshot(BlockEntity be, String dimId, BlockPos pos) throws Exception {
        Object gType = be.getClass().getMethod("getActiveType").invoke(be);
        String gameId = String.valueOf(gType.getClass().getField("id").get(gType));
        int[][] cells = (int[][]) be.getClass().getMethod("getActiveBoard").invoke(be);

        JsonObject obj = new JsonObject();
        obj.addProperty("kind", "BOARD");
        obj.addProperty("camKind", "DEMO");
        addTargetCameraMeta(obj, be, dimId, pos);
        obj.addProperty("game", gameId);
        obj.addProperty("w", cells[0].length);
        obj.addProperty("h", cells.length);
        obj.addProperty("turn", 0);
        obj.addProperty("activeChair", 0);
        obj.addProperty("winner", -1);
        obj.addProperty("moves", 0);
        obj.addProperty("check", false);
        obj.addProperty("lx", -1);
        obj.addProperty("ly", -1);
        obj.addProperty("s0", "");
        obj.addProperty("s1", "");
        obj.addProperty("cells", encodeCells(cells));
        return obj.toString();
    }

    /**
     * Reads salasasa_for_minecraft's TableBlockEntity.session.lastWorldView and computes the exact
     * physical chair (0..3) of current_player_index so the live 3D camera swings to whoever's turn it is!
     */
    private static String captureMahjongSnapshot(BlockEntity be, String dimId, BlockPos pos) throws Exception {
        String roomLabel = invokeString(be, "roomLabel");
        Object session = be.getClass().getField("session").get(be);
        Field viewField = session.getClass().getDeclaredField("lastWorldView");
        viewField.setAccessible(true);
        Object rawView = viewField.get(session);
        if (!(rawView instanceof JsonObject wv)) {
            JsonObject idle = new JsonObject();
            idle.addProperty("kind", "MAHJONG_IDLE");
            idle.addProperty("camKind", "MAHJONG");
            addTargetCameraMeta(idle, be, dimId, pos);
            idle.addProperty("activeChair", 0);
            idle.addProperty("title", roomLabel);
            return idle.toString();
        }

        int activeIdx = wv.has("current_player_index") ? wv.get("current_player_index").getAsInt() : 0;
        int physicalChair = activeIdx & 3;
        if (wv.has("physical_chairs") && wv.get("physical_chairs").isJsonArray()) {
            JsonArray pc = wv.getAsJsonArray("physical_chairs");
            if (activeIdx >= 0 && activeIdx < pc.size()) {
                physicalChair = pc.get(activeIdx).getAsInt() & 3;
            }
        } else if (wv.has("chair_offset")) {
            physicalChair = (activeIdx + wv.get("chair_offset").getAsInt()) & 3;
        }
        JsonArray playersRaw = wv.has("players_info") && wv.get("players_info").isJsonArray()
                ? wv.getAsJsonArray("players_info") : new JsonArray();
        List<JsonObject> seatList = new ArrayList<>();
        for (JsonElement el : playersRaw) {
            if (el.isJsonObject()) seatList.add(el.getAsJsonObject());
        }
        List<JsonObject> rotated = rotateMahjongSeats(seatList, activeIdx);

        JsonObject out = new JsonObject();
        out.addProperty("kind", "MAHJONG");
        out.addProperty("camKind", "MAHJONG");
        addTargetCameraMeta(out, be, dimId, pos);
        out.addProperty("activeChair", physicalChair);
        out.addProperty("rule", wv.has("room_rule") ? wv.get("room_rule").getAsString() : "");
        out.addProperty("round", wv.has("current_round") ? wv.get("current_round").getAsInt() : 1);
        out.addProperty("maxRound", wv.has("max_round") ? wv.get("max_round").getAsInt() : 4);
        out.addProperty("rem", wv.has("tile_count") ? wv.get("tile_count").getAsInt() : 0);
        out.addProperty("honba", wv.has("honba") ? wv.get("honba").getAsInt() : 0);
        out.addProperty("riichiSticks", wv.has("riichi_sticks") ? wv.get("riichi_sticks").getAsInt() : 0);
        out.addProperty("povIndex", activeIdx);
        if (wv.has("dora_indicators") && wv.get("dora_indicators").isJsonArray()) {
            out.add("dora", wv.getAsJsonArray("dora_indicators").deepCopy());
        }

        JsonArray seatsOut = new JsonArray();
        for (JsonObject p : rotated) {
            JsonObject sp = new JsonObject();
            sp.addProperty("name", strOf(p, "username", strOf(p, "name", "")));
            sp.addProperty("score", intOf(p, "score", 25000));
            sp.addProperty("riichi", boolOf(p, "is_riichi", false));
            sp.add("hand", copyIntArray(p, "hand_tiles"));
            sp.add("discards", copyIntArray(p, "discard_tiles"));
            seatsOut.add(sp);
        }
        out.add("seats", seatsOut);
        return out.toString();
    }

    /** Pure helper: rotates seat list so activeIndex becomes index 0 (bottom POV). */
    public static <T> List<T> rotateMahjongSeats(List<T> seats, int activeIndex) {
        int n = seats.size();
        if (n == 0) return Collections.emptyList();
        int shift = ((activeIndex % n) + n) % n;
        List<T> res = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            res.add(seats.get((shift + i) % n));
        }
        return res;
    }

    private static JsonArray copyIntArray(JsonObject obj, String key) {
        JsonArray out = new JsonArray();
        if (obj.has(key) && obj.get(key).isJsonArray()) {
            for (JsonElement e : obj.getAsJsonArray(key)) {
                if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
                    out.add(e.getAsInt());
                }
            }
        }
        return out;
    }

    private static String encodeCells(int[][] cells) {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < cells.length; y++) {
            for (int x = 0; x < cells[y].length; x++) {
                if (x > 0 || y > 0) sb.append(',');
                sb.append(cells[y][x]);
            }
        }
        return sb.toString();
    }

    private static String makeStatusJson(String kind, String status, String detail) {
        JsonObject o = new JsonObject();
        o.addProperty("kind", kind);
        o.addProperty("status", status);
        o.addProperty("detail", detail);
        return o.toString();
    }

    private static String invokeString(Object obj, String method) {
        try {
            Method m = obj.getClass().getMethod(method);
            Object v = m.invoke(obj);
            return v == null ? "" : v.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String invokeStringInt(Object obj, String method, int arg) {
        try {
            Method m = obj.getClass().getMethod(method, int.class);
            Object v = m.invoke(obj, arg);
            return v == null ? "" : v.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String strOf(JsonObject o, String key, String def) {
        return (o.has(key) && o.get(key).isJsonPrimitive()) ? o.get(key).getAsString() : def;
    }

    private static int intOf(JsonObject o, String key, int def) {
        return (o.has(key) && o.get(key).isJsonPrimitive() && o.get(key).getAsJsonPrimitive().isNumber())
                ? o.get(key).getAsInt() : def;
    }

    private static boolean boolOf(JsonObject o, String key, boolean def) {
        return (o.has(key) && o.get(key).isJsonPrimitive() && o.get(key).getAsJsonPrimitive().isBoolean())
                ? o.get(key).getAsBoolean() : def;
    }
}
