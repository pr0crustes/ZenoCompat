package zenocompat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelWriter;
import org.junit.jupiter.api.Test;

class BlockFlagsTest {
    /** A writer whose setBlock reads what the removal hooks would read, then nests another call if asked. */
    private static LevelWriter writer(List<Integer> seen, Runnable nested) {
        return (LevelWriter) Proxy.newProxyInstance(LevelWriter.class.getClassLoader(), new Class<?>[]{LevelWriter.class}, (proxy, method, args) -> {
            if (method.getName().equals("setBlock")) {
                seen.add(BlockFlags.flagsAt((BlockPos) args[0]));
                if (nested != null) nested.run();
                return true;
            }
            return null;
        });
    }

    @Test
    void flagsAreVisibleOnlyForTheirPositionAndOnlyDuringTheCall() {
        BlockPos pos = new BlockPos(3, 64, -7);
        List<Integer> seen = new ArrayList<>();
        assertEquals(3, BlockFlags.flagsAt(pos));
        assertTrue(BlockFlags.setBlock(writer(seen, null), pos, null, 2));
        assertEquals(List.of(2), seen);
        assertEquals(3, BlockFlags.flagsAt(pos));
        // a removal at another position is not the recorded one
        BlockFlags.setBlock(writer(seen, null), pos, null, 2);
        assertEquals(3, BlockFlags.flagsAt(pos.above()));
    }

    @Test
    void nestedCallsRestoreTheOuterFlags() {
        BlockPos pos = new BlockPos(0, 0, 0);
        BlockPos other = pos.east();
        List<Integer> seen = new ArrayList<>();
        List<Integer> inner = new ArrayList<>();
        LevelWriter innerWriter = writer(inner, null);
        BlockFlags.setBlock(writer(seen, () -> {
            BlockFlags.setBlock(innerWriter, other, null, 2 | 256);
            seen.add(BlockFlags.flagsAt(pos));
        }), pos, null, 1);
        assertEquals(List.of(1, 1), seen);
        assertEquals(List.of(2 | 256), inner);
    }

    @Test
    void sideEffectDecisionsFollowTheFlags() {
        BlockPos pos = new BlockPos(1, 2, 3);
        assertTrue(BlockFlags.runsPreRemoveSideEffects(pos));
        assertTrue(BlockFlags.runsAffectNeighborsAfterRemoval(pos, false));
        List<Integer> unused = new ArrayList<>();
        LevelWriter probe = (LevelWriter) Proxy.newProxyInstance(LevelWriter.class.getClassLoader(), new Class<?>[]{LevelWriter.class}, (proxy, method, args) -> {
            if (method.getName().equals("setBlock")) {
                unused.add(0);
                assertFalse(BlockFlags.runsAffectNeighborsAfterRemoval(pos, false));
                assertTrue(BlockFlags.runsAffectNeighborsAfterRemoval(pos, true));
                assertTrue(BlockFlags.runsPreRemoveSideEffects(pos));
            }
            return true;
        });
        BlockFlags.setBlock(probe, pos, null, 2);
        LevelWriter silent = (LevelWriter) Proxy.newProxyInstance(LevelWriter.class.getClassLoader(), new Class<?>[]{LevelWriter.class}, (proxy, method, args) -> {
            if (method.getName().equals("setBlock")) {
                assertFalse(BlockFlags.runsPreRemoveSideEffects(pos));
                assertTrue(BlockFlags.runsAffectNeighborsAfterRemoval(pos, false));
            }
            return true;
        });
        BlockFlags.setBlock(silent, pos, null, 3 | BlockFlags.SKIP_BLOCK_ENTITY_SIDEEFFECTS);
        assertEquals(1, unused.size());
    }
}
