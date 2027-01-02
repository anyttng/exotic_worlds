package com.exoticworlds.engine.net;

import static com.exoticworlds.engine.net.PacketTranslatorFixture.CLIENT_BLOCK;
import static com.exoticworlds.engine.net.PacketTranslatorFixture.CLIENT_CHUNK;
import static com.exoticworlds.engine.net.PacketTranslatorFixture.SERVER_BLOCK;
import static com.exoticworlds.engine.net.PacketTranslatorFixture.SERVER_CHUNK;
import static com.exoticworlds.engine.net.PacketTranslatorFixture.context;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.cuboid.model.CuboidShape;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.payload.AuxiliaryLightDataPayload;

class AuxiliaryLightTranslationTest {
    private static final byte TORCH_LIGHT = 14;
    private static final byte LANTERN_LIGHT = 10;

    private static final BlockPos SERVER_NEIGHBOR = SERVER_BLOCK.offset(3, 2, 5);
    private static final BlockPos CLIENT_NEIGHBOR = CLIENT_BLOCK.offset(3, 2, 5);

    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(new CuboidShape(32, 32, 32).atlas());
    private static final ChunkPos VERTEX_CHUNK = new ChunkPos(-16, -16);
    private static final int VIEW_DISTANCE_CHUNKS = 4;

    @Test
    void eachLightOfAChunkHeldALapAwayLandsOnItsKeyInTheHeldCopy() {
        AuxiliaryLightDataPayload seated = (AuxiliaryLightDataPayload) AuxiliaryLightTranslation.seated(
                new AuxiliaryLightDataPayload(SERVER_CHUNK,
                        Map.of(SERVER_BLOCK, TORCH_LIGHT, SERVER_NEIGHBOR, LANTERN_LIGHT)),
                context());

        assertEquals(CLIENT_CHUNK, seated.pos());
        assertEquals(Map.of(CLIENT_BLOCK, TORCH_LIGHT, CLIENT_NEIGHBOR, LANTERN_LIGHT), seated.entries());
    }

    @Test
    void aLightByACuboidVertexMovesWithItsChunk() {
        List<ChunkPos> net = ChunkPos.rangeClosed(VERTEX_CHUNK, VIEW_DISTANCE_CHUNKS)
                .filter(chunk -> !CUBOID.isOver(chunk))
                .toList();
        for (ChunkPos viewer : net) {
            TranslationContext context = cuboidContext(viewer);
            for (ChunkPos chunk : net) {
                BlockPos light = chunk.getBlockAt(3, SERVER_BLOCK.getY(), 5);
                DeckTransformation move = context.toClientMove(chunk, ChunkTraffic.AUX_LIGHT);

                AuxiliaryLightDataPayload seated = (AuxiliaryLightDataPayload) AuxiliaryLightTranslation.seated(
                        new AuxiliaryLightDataPayload(chunk, Map.of(light, TORCH_LIGHT)), context);

                assertEquals(move.apply(chunk), seated.pos());
                assertEquals(Map.of(move.apply(light), TORCH_LIGHT), seated.entries(),
                        () -> chunk + " seen from " + viewer);
            }
        }
    }

    private static TranslationContext cuboidContext(ChunkPos viewer) {
        ClientPosition receiver = new ClientPosition();
        receiver.rebase(viewer.getMiddleBlockX(), viewer.getMiddleBlockZ(), Level.OVERWORLD, null, CUBOID);
        return new TranslationContext(CUBOID, receiver, PacketTranslatorFixture.BUFFERS, Level.OVERWORLD,
                VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);
    }

    @Test
    void aChunkAlreadyInTheViewersFrameIsThePayloadBack() {
        AuxiliaryLightDataPayload payload =
                new AuxiliaryLightDataPayload(CLIENT_CHUNK, Map.of(CLIENT_BLOCK, TORCH_LIGHT));

        assertSame(payload, AuxiliaryLightTranslation.seated(payload, context()));
    }
}
