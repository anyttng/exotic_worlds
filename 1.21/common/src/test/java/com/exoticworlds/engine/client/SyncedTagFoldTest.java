package com.exoticworlds.engine.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.net.TagPositions;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

class SyncedTagFoldTest {
    private static final int WORLD_CHUNKS = 16;
    private static final int WORLD_BLOCKS = WORLD_CHUNKS * 2 * CoordinateConstants.CHUNK_WIDTH_BLOCKS;

    private static final WorldLoopBounds BOUNDS =
            ShapeFixtures.loopedBounds(-WORLD_CHUNKS, WORLD_CHUNKS, -WORLD_CHUNKS, WORLD_CHUNKS);

    private static final WorldFold PER_AXIS = WorldFolds.of(ShapeFixtures.torus(BOUNDS));
    private static final WorldFold DECK_TORUS = new DeckGroupFold(ShapeFixtures.torus(BOUNDS),
            ShapeOptions.DEFAULT);

    private static final List<WorldFold> FOLDS = List.of(PER_AXIS, DECK_TORUS);

    private static final String PACKED_KEY = "Goal";
    private static final String BLOCK_POS_KEY = "ControllerPos";
    private static final String VEC3_KEY = "CurrentTarget";
    private static final String UNRELATED_KEY = "DesiredLength";
    private static final double UNRELATED_VALUE = 4.0;

    private static final String PRINTER_KEY = "Printer";
    private static final String ANCHOR_KEY = "Anchor";
    private static final String CURRENT_POS_KEY = "CurrentPos";
    private static final String FLYING_BLOCKS_KEY = "FlyingBlocks";
    private static final String TARGET_KEY = "Target";

    private static final BlockPos SCHEMATIC_CURSOR = new BlockPos(WORLD_BLOCKS - 4, 2, 3);

    private static final TagPositions.Table TABLE = new TagPositions.Table("Test synced tag positions");

    private interface Partnered {
    }

    private static final class PackedSubject {
    }

    private static final class BlockPosSubject implements Partnered {
    }

    private static final class Vec3Subject {
    }

    private static final class UnregisteredSubject {
    }

    private static final class CannonSubject {
    }

    static {
        TABLE.register(PackedSubject.class, TagPositions.PositionShape.PACKED_LONG, PACKED_KEY);
        TABLE.register(Partnered.class, TagPositions.PositionShape.BLOCK_POS, BLOCK_POS_KEY);
        TABLE.register(Vec3Subject.class, TagPositions.PositionShape.VEC3_LIST, VEC3_KEY);
        TABLE.registerIn(CannonSubject.class, PRINTER_KEY, TagPositions.PositionShape.BLOCK_POS, ANCHOR_KEY);
        TABLE.registerInEach(CannonSubject.class, FLYING_BLOCKS_KEY, TagPositions.PositionShape.BLOCK_POS,
                TARGET_KEY);
    }

    private static TagPositions.Subject subject(Class<?> type) {
        return new TagPositions.Subject(type, null);
    }

    private static CompoundTag seatedIn(TagPositions.Table table, WorldFold fold, BlockPos anchor,
            TagPositions.Subject blockEntity, CompoundTag tag) {
        return table.seatedIn(new TagPositions.Seat() {
            @Override
            public BlockPos seat(BlockPos stored) {
                return fold.nearestCopy(anchor, stored);
            }

            @Override
            public Vec3 seat(Vec3 stored) {
                return fold.nearestCopy(Vec3.atCenterOf(anchor), stored);
            }
        }, blockEntity, tag);
    }

    private static CompoundTag cannonTag(BlockPos anchor, BlockPos... targets) {
        CompoundTag printer = new CompoundTag();
        printer.put(ANCHOR_KEY, NbtUtils.writeBlockPos(anchor));
        printer.put(CURRENT_POS_KEY, NbtUtils.writeBlockPos(SCHEMATIC_CURSOR));

        ListTag flying = new ListTag();
        for (BlockPos target : targets) {
            CompoundTag launched = new CompoundTag();
            launched.put(TARGET_KEY, NbtUtils.writeBlockPos(target));
            flying.add(launched);
        }

        CompoundTag tag = new CompoundTag();
        tag.put(PRINTER_KEY, printer);
        tag.put(FLYING_BLOCKS_KEY, flying);
        return tag;
    }

    private static BlockPos blockPosIn(CompoundTag tag, String key) {
        return NbtUtils.readBlockPos(tag, key).orElseThrow();
    }

    private static BlockPos targetIn(CompoundTag tag, int index) {
        return blockPosIn(tag.getList(FLYING_BLOCKS_KEY, Tag.TAG_COMPOUND).getCompound(index), TARGET_KEY);
    }

    private static ListTag doubleList(double x, double y, double z) {
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(x));
        list.add(DoubleTag.valueOf(y));
        list.add(DoubleTag.valueOf(z));
        return list;
    }

    private static Vec3 vec3In(CompoundTag tag, String key) {
        ListTag list = tag.getList(key, Tag.TAG_DOUBLE);
        return new Vec3(list.getDouble(0), list.getDouble(1), list.getDouble(2));
    }

    @Test
    void aCannonAnchorAndItsFlyingBlocksAWorldAwayComeBackBesideTheCannon() {
        BlockPos worldPosition = new BlockPos(14, 102, 0);
        CompoundTag tag = cannonTag(new BlockPos(15 + WORLD_BLOCKS, 102, 0), new BlockPos(16 + WORLD_BLOCKS, 102, 0),
                new BlockPos(17 + WORLD_BLOCKS, 102, 0));

        for (WorldFold fold : FOLDS) {
            CompoundTag seated = seatedIn(TABLE, fold, worldPosition, subject(CannonSubject.class), tag);

            assertEquals(new BlockPos(15, 102, 0), blockPosIn(seated.getCompound(PRINTER_KEY), ANCHOR_KEY),
                    "in " + fold);
            assertEquals(new BlockPos(16, 102, 0), targetIn(seated, 0), "in " + fold);
            assertEquals(new BlockPos(17, 102, 0), targetIn(seated, 1), "in " + fold);
        }
    }

    @Test
    void theCannonsSchematicCursorIsNotAWorldPositionAndStaysWhereItWas() {
        BlockPos worldPosition = new BlockPos(14, 102, 0);
        CompoundTag tag = cannonTag(new BlockPos(15 + WORLD_BLOCKS, 102, 0), new BlockPos(16 + WORLD_BLOCKS, 102, 0));

        for (WorldFold fold : FOLDS) {
            CompoundTag seated = seatedIn(TABLE, fold, worldPosition, subject(CannonSubject.class), tag);

            assertEquals(SCHEMATIC_CURSOR, blockPosIn(seated.getCompound(PRINTER_KEY), CURRENT_POS_KEY),
                    "in " + fold);
        }
    }

    @Test
    void aPackedLongPartnerAWorldAwayComesBackBesideTheBlockEntity() {
        BlockPos worldPosition = new BlockPos(2, 102, 0);
        CompoundTag tag = new CompoundTag();
        tag.putLong(PACKED_KEY, new BlockPos(3 + WORLD_BLOCKS, 102, 0).asLong());

        for (WorldFold fold : FOLDS) {
            CompoundTag seated = seatedIn(TABLE, fold, worldPosition, subject(PackedSubject.class), tag);

            assertEquals(new BlockPos(3, 102, 0), BlockPos.of(seated.getLong(PACKED_KEY)),
                    "in " + fold);
        }
    }

    @Test
    void aBlockPosControllerAWorldAwayComesBackBesideTheBlockEntity() {
        BlockPos worldPosition = new BlockPos(6, 102, 0);
        CompoundTag tag = new CompoundTag();
        tag.put(BLOCK_POS_KEY, NbtUtils.writeBlockPos(new BlockPos(7 + WORLD_BLOCKS, 102, 0)));

        for (WorldFold fold : FOLDS) {
            CompoundTag seated = seatedIn(TABLE, fold, worldPosition, subject(BlockPosSubject.class), tag);

            assertEquals(new BlockPos(7, 102, 0), blockPosIn(seated, BLOCK_POS_KEY), "in " + fold);
        }
    }

    @Test
    void aVec3TargetAWorldAwayComesBackBesideTheBlockEntity() {
        BlockPos worldPosition = new BlockPos(10, 102, 0);
        CompoundTag tag = new CompoundTag();
        tag.put(VEC3_KEY, doubleList(0.5 + WORLD_BLOCKS, 0.5, 0.5));

        for (WorldFold fold : FOLDS) {
            CompoundTag seated = seatedIn(TABLE, fold, worldPosition, subject(Vec3Subject.class), tag);

            assertEquals(new Vec3(0.5, 0.5, 0.5), vec3In(seated, VEC3_KEY), "in " + fold);
        }
    }

    @Test
    void theKeysBesideAFoldedOneSurviveTheCopy() {
        BlockPos worldPosition = new BlockPos(2, 102, 0);
        CompoundTag tag = new CompoundTag();
        tag.putLong(PACKED_KEY, new BlockPos(3 + WORLD_BLOCKS, 102, 0).asLong());
        tag.putDouble(UNRELATED_KEY, UNRELATED_VALUE);

        CompoundTag seated = seatedIn(TABLE, PER_AXIS, worldPosition, subject(PackedSubject.class), tag);

        assertEquals(UNRELATED_VALUE, seated.getDouble(UNRELATED_KEY));
    }

    @Test
    void aSubtypeInheritsTheKeysRegisteredOnItsSupertype() {
        BlockPos worldPosition = new BlockPos(6, 102, 0);
        CompoundTag tag = new CompoundTag();
        tag.put(BLOCK_POS_KEY, NbtUtils.writeBlockPos(new BlockPos(7 + WORLD_BLOCKS, 102, 0)));

        CompoundTag seated = seatedIn(TABLE, PER_AXIS, worldPosition, subject(BlockPosSubject.class), tag);

        assertEquals(new BlockPos(7, 102, 0), blockPosIn(seated, BLOCK_POS_KEY));
    }

    @Test
    void aPositionAlreadyBesideTheBlockEntityIsTheArgumentBack() {
        BlockPos worldPosition = new BlockPos(2, 102, 0);
        CompoundTag tag = new CompoundTag();
        tag.putLong(PACKED_KEY, new BlockPos(3, 102, 0).asLong());

        assertSame(tag, seatedIn(TABLE, PER_AXIS, worldPosition, subject(PackedSubject.class), tag));
    }

    @Test
    void aTagWithoutTheRegisteredKeyIsTheArgumentBack() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble(UNRELATED_KEY, UNRELATED_VALUE);

        assertSame(tag, seatedIn(TABLE, PER_AXIS, new BlockPos(2, 102, 0), subject(PackedSubject.class), tag));
    }

    @Test
    void aValueOfAnotherShapeUnderTheRegisteredKeyIsLeftAlone() {
        CompoundTag tag = new CompoundTag();
        tag.put(VEC3_KEY, NbtUtils.writeBlockPos(new BlockPos(WORLD_BLOCKS, 0, 0)));

        assertSame(tag, seatedIn(TABLE, PER_AXIS, new BlockPos(10, 102, 0), subject(Vec3Subject.class), tag));
    }

    @Test
    void aTypeWithNoRegistrationIsTheArgumentBack() {
        CompoundTag tag = new CompoundTag();
        tag.putLong(PACKED_KEY, new BlockPos(3 + WORLD_BLOCKS, 102, 0).asLong());

        assertSame(tag,
                seatedIn(TABLE, PER_AXIS, new BlockPos(2, 102, 0), subject(UnregisteredSubject.class), tag));
    }
}
