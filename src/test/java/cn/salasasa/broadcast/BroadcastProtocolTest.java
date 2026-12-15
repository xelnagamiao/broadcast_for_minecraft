package cn.salasasa.broadcast;

import cn.salasasa.broadcast.blockentity.BroadcastScreenBlockEntity;
import cn.salasasa.broadcast.bridge.BroadcastSourceBridge;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BroadcastProtocolTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void connectedScreenClusterMergesRectangleAndIdentifiesBottomLeftMaster() {
        // Build a 3x2 wall screen facing SOUTH (screenRight = EAST = +X) at x=10..12, y=64..65, z=0
        Set<BlockPos> wall = new HashSet<>();
        for (int x = 10; x <= 12; x++) {
            for (int y = 64; y <= 65; y++) {
                wall.add(new BlockPos(x, y, 0));
            }
        }
        Direction right = BroadcastScreenBlockEntity.screenRight(Direction.SOUTH);
        assertEquals(Direction.EAST, right);

        // Query from top-right block (12,65,0) -> resolves master (10,64,0) with 3x2 dimensions
        var fromTopRight = BroadcastScreenBlockEntity.computeClusterWithPredicate(
                new BlockPos(12, 65, 0), right, wall::contains);
        assertEquals(new BlockPos(10, 64, 0), fromTopRight.masterPos());
        assertEquals(3, fromTopRight.width());
        assertEquals(2, fromTopRight.height());
        assertFalse(fromTopRight.isMaster());

        // Query from bottom-left block (10,64,0) -> isMaster == true
        var fromMaster = BroadcastScreenBlockEntity.computeClusterWithPredicate(
                new BlockPos(10, 64, 0), right, wall::contains);
        assertTrue(fromMaster.isMaster());
        assertEquals(3, fromMaster.width());
        assertEquals(2, fromMaster.height());
    }

    @Test
    void mahjongAutoPerspectiveRotatesCurrentTurnPlayerToBottomPov() {
        List<String> players4 = List.of("East", "South", "West", "North");
        assertEquals(List.of("East", "South", "West", "North"), BroadcastSourceBridge.rotateMahjongSeats(players4, 0));
        assertEquals(List.of("South", "West", "North", "East"), BroadcastSourceBridge.rotateMahjongSeats(players4, 1));
        assertEquals(List.of("West", "North", "East", "South"), BroadcastSourceBridge.rotateMahjongSeats(players4, 2));
        assertEquals(List.of("North", "East", "South", "West"), BroadcastSourceBridge.rotateMahjongSeats(players4, 3));

        // 3-player Sanma Mahjong
        List<String> players3 = List.of("A", "B", "C");
        assertEquals(List.of("C", "A", "B"), BroadcastSourceBridge.rotateMahjongSeats(players3, 2));
    }
}
