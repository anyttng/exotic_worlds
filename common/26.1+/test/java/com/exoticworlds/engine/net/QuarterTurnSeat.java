package com.exoticworlds.engine.net;

import java.lang.reflect.Proxy;
import java.util.List;

import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.seam.ClientPosition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class QuarterTurnSeat {
    static final BlockPos SERVER_POS = new BlockPos(58, 70, 2);
    static final BlockPos SEAT_POS = new BlockPos(61, 70, -6);

    private static final int FACE_WIDTH_BLOCKS = 64;
    private static final int VIEW_DISTANCE_CHUNKS = 12;

    private static final SeamTransform CLOCKWISE_TO_THE_SEAT = new SeamTransform(-1, 1, FACE_WIDTH_BLOCKS, -FACE_WIDTH_BLOCKS, true);

    private static final ChunkPos SEAT_CHUNK = new ChunkPos(3, -1);
    private static final double ANCHOR_X = 60.0;

    private static final WorldFold TURNED = (WorldFold) Proxy.newProxyInstance(
            WorldFold.class.getClassLoader(),
            new Class<?>[] {WorldFold.class},
            (proxy, method, arguments) -> switch (method.getName()) {
                case "isPreservingLocalIndices" -> false;
                case "nearestCopy" -> SEAT_CHUNK;
                case "deckTransformation", "nearestCopyTransformation" -> new DeckTransformation(CLOCKWISE_TO_THE_SEAT);
                case "nearestCopyTransformationsInView" -> List.of(new DeckTransformation(CLOCKWISE_TO_THE_SEAT));
                case "foldTransformationAlong" -> DeckTransformation.IDENTITY;
                case "reseat" -> CLOCKWISE_TO_THE_SEAT.apply((BlockPos) arguments[0]);
                default -> throw new UnsupportedOperationException(method.getName());
            });

    static TranslationContext context() {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(ANCHOR_X, 0.0, Level.OVERWORLD, TURNED);
        return new TranslationContext(
                TURNED,
                clientPosition,
                size -> {
                    throw new UnsupportedOperationException();
                },
                RegistryAccess.EMPTY,
                Level.OVERWORLD,
                VIEW_DISTANCE_CHUNKS,
                VIEW_DISTANCE_CHUNKS,
                entityId -> null,
                entityId -> null,
                () -> {
                }, false);
    }

    static BlockState facing(Direction face) {
        return Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, face);
    }

    private QuarterTurnSeat() {
    }
}
