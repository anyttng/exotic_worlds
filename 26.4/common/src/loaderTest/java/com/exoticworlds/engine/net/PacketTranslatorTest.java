package com.exoticworlds.engine.net;

import static com.exoticworlds.engine.net.PacketTranslatorFixture.*;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntFunction;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.api.v2.net.PacketRewritersV2;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.ClientPosition.BorderCenter;
import com.exoticworlds.mixin.ChunkWaypointAccessor;
import com.exoticworlds.mixin.PlayerLookAtPacketAccessor;
import com.exoticworlds.mixin.Vec3iWaypointAccessor;

import io.netty.buffer.Unpooled;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.TrailParticleOption;
import net.minecraft.core.particles.VibrationParticleOption;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundMoveMinecartPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.network.protocol.game.ServerboundBlockEntityTagQueryPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.resources.Identifier;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.Waypoint;

class PacketTranslatorTest {
    private static RegistryFriendlyByteBuf buffer() {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
    }

    private static void writeEmptyLightData(FriendlyByteBuf buf) {
        buf.writeBitSet(new BitSet());
        buf.writeBitSet(new BitSet());
        buf.writeBitSet(new BitSet());
        buf.writeBitSet(new BitSet());
        buf.writeVarInt(0);
        buf.writeVarInt(0);
    }

    private static Set<ChunkPos> forgetPositions(Packet<?> packet) {
        if (packet instanceof ClientboundForgetLevelChunkPacket forget) {
            return Set.of(forget.pos());
        }

        Set<ChunkPos> positions = new HashSet<>();
        for (Packet<?> sub : ((ClientboundBundlePacket) packet).subPackets()) {
            positions.add(((ClientboundForgetLevelChunkPacket) sub).pos());
        }

        return positions;
    }

    @Nested
    class BlockPackets {
        @Test
        void blockUpdateMovesToTheHeldCopy() {
            BlockState state = Blocks.STONE.defaultBlockState();
            ClientboundBlockUpdatePacket translated = (ClientboundBlockUpdatePacket) PacketTranslator.toClient(
                    new ClientboundBlockUpdatePacket(SERVER_BLOCK, state), context());

            assertEquals(CLIENT_BLOCK, translated.getPos());
            assertSame(state, translated.getBlockState());
        }

        @Test
        void sectionBlocksUpdateMovesTheSectionKeepsTheBlocks() {
            short packed = 1234;
            BlockState state = Blocks.STONE.defaultBlockState();
            RegistryFriendlyByteBuf buf = buffer();
            SectionPos.STREAM_CODEC.encode(buf, SectionPos.of(SERVER_CHUNK, 4));
            buf.writeVarInt(1);
            buf.writeVarLong((long) Block.getId(state) << 12 | packed);
            ClientboundSectionBlocksUpdatePacket packet = ClientboundSectionBlocksUpdatePacket.STREAM_CODEC.decode(buf);

            ClientboundSectionBlocksUpdatePacket translated =
                    (ClientboundSectionBlocksUpdatePacket) PacketTranslator.toClient(packet, context());

            List<BlockPos> positions = new ArrayList<>();
            List<BlockState> states = new ArrayList<>();
            translated.runUpdates((pos, blockState) -> {
                positions.add(pos.immutable());
                states.add(blockState);
            });

            assertEquals(1, positions.size());
            BlockPos pos = positions.getFirst();
            assertEquals(CLIENT_CHUNK.x(), SectionPos.blockToSectionCoord(pos.getX()));
            assertEquals(CLIENT_CHUNK.z(), SectionPos.blockToSectionCoord(pos.getZ()));
            assertEquals(SectionPos.sectionRelativeX(packed), pos.getX() & 15);
            assertEquals(SectionPos.sectionRelativeZ(packed), pos.getZ() & 15);
            assertEquals(4 * 16 + SectionPos.sectionRelativeY(packed), pos.getY());
            assertSame(state, states.getFirst());
        }

        @Test
        void blockEntityDataMovesThePositionKeepsTypeAndTag() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Loot", 7);
            RegistryFriendlyByteBuf buf = buffer();
            BlockPos.STREAM_CODEC.encode(buf, SERVER_BLOCK);
            ByteBufCodecs.registry(Registries.BLOCK_ENTITY_TYPE).encode(buf, BlockEntityTypes.CHEST);
            ByteBufCodecs.TRUSTED_COMPOUND_TAG.encode(buf, tag);
            ClientboundBlockEntityDataPacket packet = ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buf);

            ClientboundBlockEntityDataPacket translated =
                    (ClientboundBlockEntityDataPacket) PacketTranslator.toClient(packet, context());

            assertEquals(CLIENT_BLOCK, translated.getPos());
            assertSame(BlockEntityTypes.CHEST, translated.getType());
            assertEquals(tag, translated.getTag());
        }

        @Test
        void blockEventKeepsItsPayload() {
            ClientboundBlockEventPacket translated = (ClientboundBlockEventPacket) PacketTranslator.toClient(
                    new ClientboundBlockEventPacket(SERVER_BLOCK, Blocks.NOTE_BLOCK, 1, 2), context());

            assertEquals(CLIENT_BLOCK, translated.getPos());
            assertSame(Blocks.NOTE_BLOCK, translated.getBlock());
            assertEquals(1, translated.getB0());
            assertEquals(2, translated.getB1());
        }

        @Test
        void blockDestructionKeepsIdAndProgress() {
            ClientboundBlockDestructionPacket translated = (ClientboundBlockDestructionPacket) PacketTranslator.toClient(
                    new ClientboundBlockDestructionPacket(9, SERVER_BLOCK, 5), context());

            assertEquals(CLIENT_BLOCK, translated.getPos());
            assertEquals(9, translated.getId());
            assertEquals(5, translated.getProgress());
        }
    }

    @Nested
    class ChunkPackets {
        @Test
        void levelChunkMovesThePositionKeepsTheBlob() {
            byte[] blob = {1, 2, 3};
            RegistryFriendlyByteBuf buf = buffer();
            buf.writeInt(SERVER_CHUNK.x());
            buf.writeInt(SERVER_CHUNK.z());
            buf.writeVarInt(0);
            buf.writeVarInt(blob.length);
            buf.writeBytes(blob);
            buf.writeVarInt(0);
            writeEmptyLightData(buf);
            ClientboundLevelChunkWithLightPacket packet = ClientboundLevelChunkWithLightPacket.STREAM_CODEC.decode(buf);

            ClientboundLevelChunkWithLightPacket translated =
                    (ClientboundLevelChunkWithLightPacket) PacketTranslator.toClient(packet, context());

            assertNotSame(packet, translated);
            assertEquals(SERVER_CHUNK, new ChunkPos(packet.x(), packet.z()));
            assertSame(packet.chunkData(), translated.chunkData());
            assertSame(packet.lightData(), translated.lightData());
            assertEquals(CLIENT_CHUNK.x(), translated.x());
            assertEquals(CLIENT_CHUNK.z(), translated.z());
            assertTrue(translated.chunkData().getHeightmaps().isEmpty());
            FriendlyByteBuf data = translated.chunkData().getReadBuffer();
            assertEquals(blob.length, data.readableBytes());
            byte[] readBack = new byte[blob.length];
            data.readBytes(readBack);
            assertArrayEquals(blob, readBack);
        }

        @Test
        void lightUpdateMovesThePosition() {
            RegistryFriendlyByteBuf buf = buffer();
            buf.writeVarInt(SERVER_CHUNK.x());
            buf.writeVarInt(SERVER_CHUNK.z());
            writeEmptyLightData(buf);
            ClientboundLightUpdatePacket packet = ClientboundLightUpdatePacket.STREAM_CODEC.decode(buf);

            ClientboundLightUpdatePacket translated =
                    (ClientboundLightUpdatePacket) PacketTranslator.toClient(packet, context());

            assertNotSame(packet, translated);
            assertEquals(SERVER_CHUNK, new ChunkPos(packet.x(), packet.z()));
            assertSame(packet.lightData(), translated.lightData());
            assertEquals(CLIENT_CHUNK.x(), translated.x());
            assertEquals(CLIENT_CHUNK.z(), translated.z());
            assertTrue(translated.lightData().skyUpdates().isEmpty());
            assertTrue(translated.lightData().blockUpdates().isEmpty());
        }

        @Test
        void forgetChunkFollowsTheHeldCopy() {
            ClientboundForgetLevelChunkPacket translated = (ClientboundForgetLevelChunkPacket) PacketTranslator.toClient(
                    new ClientboundForgetLevelChunkPacket(SERVER_CHUNK), context());

            assertEquals(CLIENT_CHUNK, translated.pos());
        }

        @Test
        void antipodalForgetSplitsIntoBothCopies() {
            Packet<?> translated = PacketTranslator.toClient(
                    new ClientboundForgetLevelChunkPacket(new ChunkPos(4, -44)), context());

            assertEquals(Set.of(new ChunkPos(68, -44), new ChunkPos(4, -44)), forgetPositions(translated));
        }

        @Test
        void forgetAmbiguousOnBothAxesFansOutToFourCopies() {
            Packet<?> translated = PacketTranslator.toClient(
                    new ClientboundForgetLevelChunkPacket(new ChunkPos(4, -12)), context());

            assertEquals(Set.of(
                    new ChunkPos(68, -76), new ChunkPos(4, -76),
                    new ChunkPos(68, -12), new ChunkPos(4, -12)), forgetPositions(translated));
        }

        @Test
        void unboundedAxisNeverSplitsHoweverFarTheForget() {
            WorldFold singleAxis = WorldFolds.of(ShapeFixtures.cylinder(new WorldLoopBounds(
                    new AxisBounds.Looped(-32, 32), AxisBounds.Unbounded.INSTANCE)));
            ClientPosition mirror = new ClientPosition();
            mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, singleAxis);
            TranslationContext context = new TranslationContext(singleAxis, mirror, BUFFERS, REGISTRIES,
                    Level.OVERWORLD, VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);

            ClientboundForgetLevelChunkPacket translated = (ClientboundForgetLevelChunkPacket) PacketTranslator.toClient(
                    new ClientboundForgetLevelChunkPacket(new ChunkPos(0, -100)), context);

            assertEquals(new ChunkPos(64, -100), translated.pos());
        }

        @Test
        void chunkCacheCenterFollowsTheMirror() {
            ClientboundSetChunkCacheCenterPacket translated =
                    (ClientboundSetChunkCacheCenterPacket) PacketTranslator.toClient(
                            new ClientboundSetChunkCacheCenterPacket(SERVER_CHUNK.x(), SERVER_CHUNK.z()), context());

            assertEquals(CLIENT_CHUNK.x(), translated.getX());
            assertEquals(CLIENT_CHUNK.z(), translated.getZ());
        }
    }

    @Nested
    class ChunkAnchor {
        private static final ChunkPos MIRROR_CHUNK = new ChunkPos(36, -44);

        private static final ChunkPos HELD_CENTER = new ChunkPos(8, -44);

        private static final ChunkPos DISPUTED_CHUNK = new ChunkPos(0, -44);
        private static final BlockPos DISPUTED_BLOCK = new BlockPos(5, 64, -700);
        private static final BlockPos MIRROR_ANCHORED_BLOCK = new BlockPos(1029, 64, -700);

        private static final Vec3 CAMERA = new Vec3(1040.0, 64.0, -700.0);
        private static final ChunkPos CAMERA_SIDE_CHUNK = new ChunkPos(7, -44);
        private static final ChunkPos CAMERA_SIDE_CLIENT_CHUNK = new ChunkPos(71, -44);
        private static final BlockPos CAMERA_SIDE_BLOCK = new BlockPos(117, 64, -700);
        private static final BlockPos CAMERA_SIDE_CLIENT_BLOCK = new BlockPos(1141, 64, -700);
        private static final ChunkPos BODY_SIDE_CHUNK = new ChunkPos(21, -44);

        private static TranslationContext contextWith(ChunkPos heldCacheCenter) {
            return contextWith(heldCacheCenter, entityId -> null);
        }

        private static TranslationContext contextWith(ChunkPos heldCacheCenter, IntFunction<Vec3> entityPosition) {
            ClientPosition mirror = new ClientPosition();
            mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, FOLD);
            if (heldCacheCenter != null) {
                mirror.setHeldCacheCenter(heldCacheCenter);
            }

            return new TranslationContext(FOLD, mirror, BUFFERS, REGISTRIES, Level.OVERWORLD,
                    VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityPosition, entityId -> null, () -> {}, false);
        }

        @Test
        void chunkTrafficFollowsTheHeldCacheCenter() {
            ClientboundBlockUpdatePacket translated = (ClientboundBlockUpdatePacket) PacketTranslator.toClient(
                    new ClientboundBlockUpdatePacket(DISPUTED_BLOCK, Blocks.STONE.defaultBlockState()),
                    contextWith(HELD_CENTER));

            assertEquals(DISPUTED_BLOCK, translated.getPos());
        }

        @Test
        void chunkTrafficFallsBackToTheMirrorBeforeTheFirstCacheCenter() {
            ClientboundBlockUpdatePacket translated = (ClientboundBlockUpdatePacket) PacketTranslator.toClient(
                    new ClientboundBlockUpdatePacket(DISPUTED_BLOCK, Blocks.STONE.defaultBlockState()),
                    contextWith(null));

            assertEquals(MIRROR_ANCHORED_BLOCK, translated.getPos());
        }

        @Test
        void theCacheCenterPacketMovesTheAnchorForWhatFollows() {
            TranslationContext context = contextWith(null);
            PacketTranslator.toClient(
                    new ClientboundSetChunkCacheCenterPacket(HELD_CENTER.x(), HELD_CENTER.z()), context);

            ClientboundBlockUpdatePacket translated = (ClientboundBlockUpdatePacket) PacketTranslator.toClient(
                    new ClientboundBlockUpdatePacket(DISPUTED_BLOCK, Blocks.STONE.defaultBlockState()), context);

            assertEquals(DISPUTED_BLOCK, translated.getPos());
        }

        @Test
        void theCacheCenterPacketFoldsAroundTheMirrorNotTheStaleCenter() {
            ClientboundSetChunkCacheCenterPacket translated =
                    (ClientboundSetChunkCacheCenterPacket) PacketTranslator.toClient(
                            new ClientboundSetChunkCacheCenterPacket(-20, MIRROR_CHUNK.z()),
                            contextWith(DISPUTED_CHUNK));

            assertEquals(44, translated.getX());
            assertEquals(MIRROR_CHUNK.z(), translated.getZ());
        }

        @Test
        void synchedBlockPosFollowsTheEntityNotTheHeldChunkCopy() {
            ClientboundSetEntityDataPacket packet = new ClientboundSetEntityDataPacket(3, List.of(
                    new SynchedEntityData.DataValue<>(0, EntityDataSerializers.BLOCK_POS, DISPUTED_BLOCK)));

            ClientboundSetEntityDataPacket translated = (ClientboundSetEntityDataPacket) PacketTranslator.toClient(
                    packet, contextWith(HELD_CENTER, entityId -> Vec3.atCenterOf(DISPUTED_BLOCK)));

            assertEquals(MIRROR_ANCHORED_BLOCK, translated.packedItems().getFirst().value());
        }

        @Test
        void rebaseClearsTheHeldCacheCenter() {
            ClientPosition mirror = new ClientPosition();
            mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, FOLD);
            mirror.setHeldCacheCenter(HELD_CENTER);

            mirror.rebase(MIRROR_X, MIRROR_Z, Level.NETHER, FOLD);

            assertNull(mirror.getHeldCacheCenter());
        }

        @Test
        void aChunkPastTheHeldViewSeatsBesideALiveCamera() {
            assertEquals(CAMERA_SIDE_CLIENT_CHUNK, contextWithCamera(CAMERA).toClient(CAMERA_SIDE_CHUNK));
        }

        @Test
        void aBlockPastTheHeldViewSeatsBesideALiveCamera() {
            ClientboundBlockUpdatePacket translated = (ClientboundBlockUpdatePacket) PacketTranslator.toClient(
                    new ClientboundBlockUpdatePacket(CAMERA_SIDE_BLOCK, Blocks.STONE.defaultBlockState()),
                    contextWithCamera(CAMERA));

            assertEquals(CAMERA_SIDE_CLIENT_BLOCK, translated.getPos());
        }

        @Test
        void aChunkInsideTheHeldViewKeepsTheHeldCenterBesideALiveCamera() {
            assertEquals(BODY_SIDE_CHUNK, contextWithCamera(CAMERA).toClient(BODY_SIDE_CHUNK));
        }

        @Test
        void aLeftCameraSeatsNoChunk() {
            TranslationContext context = contextWithCamera(CAMERA);
            context.clientPosition().followCamera(null, Level.OVERWORLD);

            assertEquals(CAMERA_SIDE_CHUNK, context.toClient(CAMERA_SIDE_CHUNK));
        }

        private static TranslationContext contextWithCamera(Vec3 camera) {
            TranslationContext context = contextWith(MIRROR_CHUNK);
            context.clientPosition().followCamera(camera, Level.OVERWORLD);
            return context;
        }
    }

    @Nested
    class WaypointPackets {
        @Test
        void blockWaypointMovesToTheHeldCopy() {
            ClientboundTrackedWaypointPacket translated = (ClientboundTrackedWaypointPacket) PacketTranslator.toClient(
                    ClientboundTrackedWaypointPacket.addWaypointPosition(new UUID(1L, 2L), new Waypoint.Icon(), SERVER_BLOCK),
                    context());

            assertEquals(CLIENT_BLOCK, BlockPos.ZERO.offset(((Vec3iWaypointAccessor) translated.waypoint()).exotic_worlds$getVector()));
        }

        @Test
        void chunkWaypointFollowsTheHeldCopy() {
            ClientboundTrackedWaypointPacket translated = (ClientboundTrackedWaypointPacket) PacketTranslator.toClient(
                    ClientboundTrackedWaypointPacket.addWaypointChunk(new UUID(1L, 2L), new Waypoint.Icon(), SERVER_CHUNK),
                    context());

            assertEquals(CLIENT_CHUNK, ((ChunkWaypointAccessor) translated.waypoint()).exotic_worlds$getChunkPos());
        }

        @Test
        void azimuthWaypointPassesThrough() {
            ClientboundTrackedWaypointPacket packet =
                    ClientboundTrackedWaypointPacket.addWaypointAzimuth(new UUID(1L, 2L), new Waypoint.Icon(), 1.5F);

            assertSame(packet, PacketTranslator.toClient(packet, context()));
        }

        @Test
        void oneBlockWaypointInstanceSeatsInEachReceiversFrame() {
            ClientboundTrackedWaypointPacket packet =
                    ClientboundTrackedWaypointPacket.addWaypointPosition(new UUID(1L, 2L), new Waypoint.Icon(), SERVER_BLOCK);

            Packet<?> forMirror = PacketTranslator.toClient(packet, context());
            Packet<?> forPreviousLap = PacketTranslator.toClient(packet, contextAt(PREVIOUS_LAP_X, MIRROR_Z));

            assertEquals(CLIENT_BLOCK, blockOf(forMirror));
            assertEquals(PREVIOUS_LAP_BLOCK, blockOf(forPreviousLap));
            assertEquals(SERVER_BLOCK, blockOf(packet));
        }

        @Test
        void oneChunkWaypointInstanceSeatsInEachReceiversFrame() {
            ClientboundTrackedWaypointPacket packet =
                    ClientboundTrackedWaypointPacket.addWaypointChunk(new UUID(1L, 2L), new Waypoint.Icon(), SERVER_CHUNK);

            Packet<?> forMirror = PacketTranslator.toClient(packet, context());
            Packet<?> forPreviousLap = PacketTranslator.toClient(packet, contextAt(PREVIOUS_LAP_X, MIRROR_Z));

            assertEquals(CLIENT_CHUNK, chunkOf(forMirror));
            assertEquals(PREVIOUS_LAP_CHUNK, chunkOf(forPreviousLap));
            assertEquals(SERVER_CHUNK, chunkOf(packet));
        }

        @Test
        void waypointsOnTheReceiversLapComeBackAsHandedIn() {
            TranslationContext onTheLap = contextAt(SERVER_BLOCK.getX(), SERVER_BLOCK.getZ());
            ClientboundTrackedWaypointPacket block =
                    ClientboundTrackedWaypointPacket.addWaypointPosition(new UUID(1L, 2L), new Waypoint.Icon(), SERVER_BLOCK);
            ClientboundTrackedWaypointPacket chunk =
                    ClientboundTrackedWaypointPacket.addWaypointChunk(new UUID(1L, 2L), new Waypoint.Icon(), SERVER_CHUNK);

            assertSame(block, PacketTranslator.toClient(block, onTheLap));
            assertSame(chunk, PacketTranslator.toClient(chunk, onTheLap));
        }

        private static BlockPos blockOf(Packet<?> packet) {
            return BlockPos.ZERO.offset(((Vec3iWaypointAccessor) ((ClientboundTrackedWaypointPacket) packet).waypoint())
                    .exotic_worlds$getVector());
        }

        private static ChunkPos chunkOf(Packet<?> packet) {
            return ((ChunkWaypointAccessor) ((ClientboundTrackedWaypointPacket) packet).waypoint())
                    .exotic_worlds$getChunkPos();
        }
    }

    @Nested
    class BorderPackets {
        private static final double OLD_SIZE_BLOCKS = 3000.0;
        private static final double NEW_SIZE_BLOCKS = 1500.0;
        private static final long LERP_TIME = 300000L;
        private static final int ABSOLUTE_MAX_SIZE_BLOCKS = 29999984;
        private static final int WARNING_BLOCKS = 7;
        private static final int WARNING_TIME = 15;

        private static ClientboundInitializeBorderPacket initializePacket() {
            RegistryFriendlyByteBuf buf = buffer();
            buf.writeDouble(SERVER_X);
            buf.writeDouble(SERVER_Z);
            buf.writeDouble(OLD_SIZE_BLOCKS);
            buf.writeDouble(NEW_SIZE_BLOCKS);
            buf.writeVarLong(LERP_TIME);
            buf.writeVarInt(ABSOLUTE_MAX_SIZE_BLOCKS);
            buf.writeVarInt(WARNING_BLOCKS);
            buf.writeVarInt(WARNING_TIME);
            return ClientboundInitializeBorderPacket.STREAM_CODEC.decode(buf);
        }

        private static ClientboundSetBorderCenterPacket centerPacket() {
            RegistryFriendlyByteBuf buf = buffer();
            buf.writeDouble(SERVER_X);
            buf.writeDouble(SERVER_Z);
            return ClientboundSetBorderCenterPacket.STREAM_CODEC.decode(buf);
        }

        @Test
        void initializeBorderMovesTheCenterToTheNearestCopy() {
            TranslationContext context = context();
            ClientboundInitializeBorderPacket translated =
                    (ClientboundInitializeBorderPacket) PacketTranslator.toClient(initializePacket(), context);

            assertEquals(CLIENT_X, translated.getNewCenterX());
            assertEquals(CLIENT_Z, translated.getNewCenterZ());
            assertEquals(new BorderCenter(CLIENT_X, CLIENT_Z), context.clientPosition().getHeldBorderCenter());
        }

        @Test
        void initializeBorderKeepsEverythingAfterTheCenter() {
            ClientboundInitializeBorderPacket translated =
                    (ClientboundInitializeBorderPacket) PacketTranslator.toClient(initializePacket(), context());

            assertEquals(OLD_SIZE_BLOCKS, translated.getOldSize());
            assertEquals(NEW_SIZE_BLOCKS, translated.getNewSize());
            assertEquals(LERP_TIME, translated.getLerpTime());
            assertEquals(ABSOLUTE_MAX_SIZE_BLOCKS, translated.getNewAbsoluteMaxSize());
            assertEquals(WARNING_BLOCKS, translated.getWarningBlocks());
            assertEquals(WARNING_TIME, translated.getWarningTime());
        }

        @Test
        void setBorderCenterMovesTheCenterToTheNearestCopy() {
            TranslationContext context = context();
            ClientboundSetBorderCenterPacket translated =
                    (ClientboundSetBorderCenterPacket) PacketTranslator.toClient(centerPacket(), context);

            assertEquals(CLIENT_X, translated.getNewCenterX());
            assertEquals(CLIENT_Z, translated.getNewCenterZ());
            assertEquals(new BorderCenter(CLIENT_X, CLIENT_Z), context.clientPosition().getHeldBorderCenter());
        }

        @Test
        void unseededMirrorPassesThrough() {
            ClientPosition mirror = new ClientPosition();
            TranslationContext context = new TranslationContext(FOLD, mirror, BUFFERS, REGISTRIES,
                    Level.OVERWORLD, VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);
            ClientboundSetBorderCenterPacket packet = centerPacket();

            assertSame(packet, PacketTranslator.toClient(packet, context));
            assertNull(context.clientPosition().getHeldBorderCenter());
        }
    }

    @Nested
    class DirectionalHintPackets {
        @Test
        void spawnPositionMovesToTheNearestCopy() {
            TranslationContext context = context();
            ClientboundSetDefaultSpawnPositionPacket translated =
                    (ClientboundSetDefaultSpawnPositionPacket) PacketTranslator.toClient(
                            new ClientboundSetDefaultSpawnPositionPacket(
                                    LevelData.RespawnData.of(Level.OVERWORLD, SERVER_BLOCK, 30.0F, 10.0F)),
                            context);

            assertEquals(CLIENT_BLOCK, translated.respawnData().pos());
            assertEquals(Level.OVERWORLD, translated.respawnData().dimension());
            assertEquals(30.0F, translated.respawnData().yaw());
            assertEquals(10.0F, translated.respawnData().pitch());
            assertEquals(CLIENT_BLOCK, context.clientPosition().getHeldSpawn());
        }

        @Test
        void foreignDimensionSpawnPassesThrough() {
            ClientboundSetDefaultSpawnPositionPacket packet = new ClientboundSetDefaultSpawnPositionPacket(
                    LevelData.RespawnData.of(Level.NETHER, SERVER_BLOCK, 0.0F, 0.0F));

            assertSame(packet, PacketTranslator.toClient(packet, context()));
        }

        @Test
        void lookAtTargetMovesToTheNearestCopy() {
            ClientboundPlayerLookAtPacket translated = (ClientboundPlayerLookAtPacket) PacketTranslator.toClient(
                    new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, SERVER_X, 70.0, SERVER_Z),
                    context());

            PlayerLookAtPacketAccessor accessor = (PlayerLookAtPacketAccessor) translated;
            assertEquals(CLIENT_X, accessor.exotic_worlds$getX());
            assertEquals(CLIENT_Z, accessor.exotic_worlds$getZ());
            assertSame(EntityAnchorArgument.Anchor.EYES, translated.getFromAnchor());
        }

        @Test
        void oneLookAtInstanceSeatsInEachReceiversFrame() {
            ClientboundPlayerLookAtPacket packet =
                    new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, SERVER_X, 70.0, SERVER_Z);

            PlayerLookAtPacketAccessor forMirror =
                    (PlayerLookAtPacketAccessor) PacketTranslator.toClient(packet, context());
            PlayerLookAtPacketAccessor forPreviousLap =
                    (PlayerLookAtPacketAccessor) PacketTranslator.toClient(packet, contextAt(PREVIOUS_LAP_X, MIRROR_Z));
            PlayerLookAtPacketAccessor source = (PlayerLookAtPacketAccessor) packet;

            assertEquals(CLIENT_X, forMirror.exotic_worlds$getX());
            assertEquals(CLIENT_Z, forMirror.exotic_worlds$getZ());
            assertEquals(PREVIOUS_LAP_TARGET_X, forPreviousLap.exotic_worlds$getX());
            assertEquals(CLIENT_Z, forPreviousLap.exotic_worlds$getZ());
            assertEquals(SERVER_X, source.exotic_worlds$getX());
            assertEquals(SERVER_Z, source.exotic_worlds$getZ());
        }

        @Test
        void lookAtOnTheReceiversLapComesBackAsHandedIn() {
            ClientboundPlayerLookAtPacket packet =
                    new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, SERVER_X, 70.0, SERVER_Z);

            assertSame(packet, PacketTranslator.toClient(packet, contextAt(SERVER_X, SERVER_Z)));
        }

        @Test
        void damageSourcePositionMovesToTheNearestCopy() {
            Holder<DamageType> sourceType = Holder.direct(new DamageType("generic", 0.0F));
            ClientboundDamageEventPacket translated = (ClientboundDamageEventPacket) PacketTranslator.toClient(
                    new ClientboundDamageEventPacket(3, sourceType, -1, -1,
                            Optional.of(new Vec3(SERVER_X, 70.0, SERVER_Z))),
                    context());

            assertEquals(Optional.of(new Vec3(CLIENT_X, 70.0, CLIENT_Z)), translated.sourcePosition());
            assertSame(sourceType, translated.sourceType());
            assertEquals(3, translated.entityId());
        }

        @Test
        void entitySourcedDamagePassesThrough() {
            ClientboundDamageEventPacket packet = new ClientboundDamageEventPacket(
                    3, Holder.direct(new DamageType("generic", 0.0F)), 5, 6, Optional.empty());

            assertSame(packet, PacketTranslator.toClient(packet, context()));
        }

        @Test
        void minecartLerpStepsMoveToTheHeldCopy() {
            NewMinecartBehavior.MinecartStep step = new NewMinecartBehavior.MinecartStep(
                    new Vec3(SERVER_X, 70.0, SERVER_Z), new Vec3(0.1, 0.0, 0.2), 30.0F, 10.0F, 1.0F);

            ClientboundMoveMinecartPacket translated = (ClientboundMoveMinecartPacket) PacketTranslator.toClient(
                    new ClientboundMoveMinecartPacket(9, List.of(step)), context());

            NewMinecartBehavior.MinecartStep translatedStep = translated.lerpSteps().getFirst();
            assertEquals(new Vec3(CLIENT_X, 70.0, CLIENT_Z), translatedStep.position());
            assertEquals(new Vec3(0.1, 0.0, 0.2), translatedStep.movement());
            assertEquals(30.0F, translatedStep.yRot());
            assertEquals(10.0F, translatedStep.xRot());
            assertEquals(1.0F, translatedStep.weight());
            assertEquals(9, translated.entityId());
        }
    }

    @Nested
    class ParticlePayloads {
        @Test
        void trailTargetFollowsTheTranslatedStart() {
            Vec3 serverTarget = new Vec3(SERVER_X + 3.0, 65.0, SERVER_Z + 3.0);
            ClientboundLevelParticlesPacket translated = (ClientboundLevelParticlesPacket) PacketTranslator.toClient(
                    new ClientboundLevelParticlesPacket(
                            new TrailParticleOption(serverTarget, 16545810, 30), true, true,
                            SERVER_X, 64.0, SERVER_Z, 0.0F, 0.0F, 0.0F, 0.0F, 1),
                    context());

            TrailParticleOption trail = (TrailParticleOption) translated.particle();
            assertEquals(new Vec3(CLIENT_X + 3.0, 65.0, CLIENT_Z + 3.0), trail.target());
            assertEquals(CLIENT_X, translated.x());
            assertEquals(CLIENT_Z, translated.z());
            assertEquals(16545810, trail.color());
            assertEquals(30, trail.duration());
        }

        @Test
        void vibrationBlockDestinationFollowsTheTranslatedStart() {
            ClientboundLevelParticlesPacket translated = (ClientboundLevelParticlesPacket) PacketTranslator.toClient(
                    new ClientboundLevelParticlesPacket(
                            new VibrationParticleOption(new BlockPositionSource(SERVER_BLOCK), 12), false, false,
                            SERVER_X, 64.0, SERVER_Z, 0.0F, 0.0F, 0.0F, 0.0F, 1),
                    context());

            VibrationParticleOption vibration = (VibrationParticleOption) translated.particle();
            assertEquals(CLIENT_BLOCK, ((BlockPositionSource) vibration.getDestination()).pos());
            assertEquals(12, vibration.getArrivalInTicks());
        }

        @Test
        void vibrationEntityDestinationPassesThrough() {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeVarInt(7);
            buf.writeFloat(0.5F);
            VibrationParticleOption particle =
                    new VibrationParticleOption(EntityPositionSource.STREAM_CODEC.decode(buf), 12);

            ClientboundLevelParticlesPacket translated = (ClientboundLevelParticlesPacket) PacketTranslator.toClient(
                    new ClientboundLevelParticlesPacket(particle, false, false,
                            SERVER_X, 64.0, SERVER_Z, 0.0F, 0.0F, 0.0F, 0.0F, 1),
                    context());

            assertSame(particle, translated.particle());
        }

        @Test
        void positionlessPayloadPassesThrough() {
            ClientboundLevelParticlesPacket translated = (ClientboundLevelParticlesPacket) PacketTranslator.toClient(
                    new ClientboundLevelParticlesPacket(ParticleTypes.FLAME, false, false,
                            SERVER_X, 64.0, SERVER_Z, 0.0F, 0.0F, 0.0F, 0.0F, 1),
                    context());

            assertSame(ParticleTypes.FLAME, translated.particle());
            assertEquals(CLIENT_X, translated.x());
        }

        @Test
        void explosionParticleFollowsTheTranslatedCenter() {
            Vec3 serverTarget = new Vec3(SERVER_X + 3.0, 71.0, SERVER_Z + 3.0);
            ClientboundExplodePacket translated = (ClientboundExplodePacket) PacketTranslator.toClient(
                    new ClientboundExplodePacket(
                            new Vec3(SERVER_X, 70.0, SERVER_Z), 3.0F, 4,
                            Optional.of(new TrailParticleOption(serverTarget, 6250335, 20)),
                            Optional.of(SoundEvents.GENERIC_EXPLODE), WeightedList.of()),
                    context());

            TrailParticleOption trail = (TrailParticleOption) translated.explosionParticle().orElseThrow();
            assertEquals(new Vec3(CLIENT_X + 3.0, 71.0, CLIENT_Z + 3.0), trail.target());
            assertEquals(new Vec3(CLIENT_X, 70.0, CLIENT_Z), translated.center());
        }

        @Test
        void positionlessBlockParticlesKeepTheirList() {
            WeightedList<ExplosionParticleInfo> blockParticles =
                    WeightedList.of(new ExplosionParticleInfo(ParticleTypes.FLAME, 1.0F, 1.0F));

            ClientboundExplodePacket translated = (ClientboundExplodePacket) PacketTranslator.toClient(
                    new ClientboundExplodePacket(
                            new Vec3(SERVER_X, 70.0, SERVER_Z), 3.0F, 4, Optional.of(ParticleTypes.EXPLOSION),
                            Optional.of(SoundEvents.GENERIC_EXPLODE), blockParticles),
                    context());

            assertSame(blockParticles, translated.blockParticles());
        }
    }

    @Nested
    class PlayerPosition {
        @Test
        void relativeLapFoldsToNoMove() {
            ClientPosition mirror = new ClientPosition();
            mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, FOLD);
            TranslationContext context = new TranslationContext(FOLD, mirror, BUFFERS, REGISTRIES,
                    Level.OVERWORLD, VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);

            ClientboundPlayerPositionPacket translated = (ClientboundPlayerPositionPacket) PacketTranslator.toClient(
                    new ClientboundPlayerPositionPacket(1,
                            new PositionMoveRotation(new Vec3(1024.0, 0.0, 0.0), Vec3.ZERO, 0.0F, 0.0F),
                            Set.of(Relative.X, Relative.Z)),
                    context);

            assertEquals(new Vec3(0.0, 0.0, 0.0), translated.change().position());
            assertEquals(MIRROR_X, mirror.getX());
            assertEquals(MIRROR_Z, mirror.getZ());
        }

        @Test
        void relativeDeltaFoldsThroughTheSeam() {
            ClientPosition mirror = new ClientPosition();
            mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, FOLD);
            TranslationContext context = new TranslationContext(FOLD, mirror, BUFFERS, REGISTRIES,
                    Level.OVERWORLD, VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);

            ClientboundPlayerPositionPacket translated = (ClientboundPlayerPositionPacket) PacketTranslator.toClient(
                    new ClientboundPlayerPositionPacket(1,
                            new PositionMoveRotation(new Vec3(1000.0, 0.0, 0.0), Vec3.ZERO, 0.0F, 0.0F),
                            Set.of(Relative.X, Relative.Z)),
                    context);

            assertEquals(-24.0, translated.change().position().x);
            assertEquals(MIRROR_X - 24.0, mirror.getX());
        }

        @Test
        void relativeOffsetOfSeveralLapsFoldsAllTheWayDown() {
            ClientPosition mirror = new ClientPosition();
            mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, FOLD);
            TranslationContext context = new TranslationContext(FOLD, mirror, BUFFERS, REGISTRIES,
                    Level.OVERWORLD, VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);

            ClientboundPlayerPositionPacket translated = (ClientboundPlayerPositionPacket) PacketTranslator.toClient(
                    new ClientboundPlayerPositionPacket(1,
                            new PositionMoveRotation(new Vec3(2000.0, 0.0, -3000.0), Vec3.ZERO, 0.0F, 0.0F),
                            Set.of(Relative.X, Relative.Z)),
                    context);

            assertEquals(2000.0 - 2 * 1024.0, translated.change().position().x);
            assertEquals(-3000.0 + 3 * 1024.0, translated.change().position().z);
            assertEquals(MIRROR_X + (2000.0 - 2 * 1024.0), mirror.getX());
            assertEquals(MIRROR_Z + (-3000.0 + 3 * 1024.0), mirror.getZ());
        }

        @Test
        void relativeXAndAbsoluteZReachOneDestination() {
            ClientPosition mirror = new ClientPosition();
            mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, FOLD);
            TranslationContext context = new TranslationContext(FOLD, mirror, BUFFERS, REGISTRIES,
                    Level.OVERWORLD, VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);

            ClientboundPlayerPositionPacket translated = (ClientboundPlayerPositionPacket) PacketTranslator.toClient(
                    new ClientboundPlayerPositionPacket(1,
                            new PositionMoveRotation(new Vec3(1000.0, 0.0, 500.0), Vec3.ZERO, 0.0F, 0.0F),
                            Set.of(Relative.X)),
                    context);

            assertEquals(-24.0, translated.change().position().x);
            assertEquals(-524.0, translated.change().position().z);
            assertEquals(MIRROR_X - 24.0, mirror.getX());
            assertEquals(-524.0, mirror.getZ());
        }

        @Test
        void absoluteXAndRelativeZReachOneDestination() {
            ClientPosition mirror = new ClientPosition();
            mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, FOLD);
            TranslationContext context = new TranslationContext(FOLD, mirror, BUFFERS, REGISTRIES,
                    Level.OVERWORLD, VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);

            ClientboundPlayerPositionPacket translated = (ClientboundPlayerPositionPacket) PacketTranslator.toClient(
                    new ClientboundPlayerPositionPacket(1,
                            new PositionMoveRotation(new Vec3(-500.0, 0.0, 1000.0), Vec3.ZERO, 0.0F, 0.0F),
                            Set.of(Relative.Z)),
                    context);

            assertEquals(524.0, translated.change().position().x);
            assertEquals(-24.0, translated.change().position().z);
            assertEquals(524.0, mirror.getX());
            assertEquals(MIRROR_Z - 24.0, mirror.getZ());
        }
    }

    @Nested
    class ServerboundRoundTrip {
        @Test
        void playerActionReturnsToTheServerFrame() {
            ServerboundPlayerActionPacket translated = (ServerboundPlayerActionPacket) PacketTranslator.toServer(
                    new ServerboundPlayerActionPacket(
                            ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, CLIENT_BLOCK, Direction.UP, 3),
                    context());

            assertEquals(SERVER_BLOCK, translated.getPos());
            assertEquals(3, translated.getSequence());
        }

        @Test
        void blockUpdateThenPlayerActionRoundTrips() {
            ClientboundBlockUpdatePacket sent = (ClientboundBlockUpdatePacket) PacketTranslator.toClient(
                    new ClientboundBlockUpdatePacket(SERVER_BLOCK, Blocks.STONE.defaultBlockState()), context());

            ServerboundPlayerActionPacket returned = (ServerboundPlayerActionPacket) PacketTranslator.toServer(
                    new ServerboundPlayerActionPacket(
                            ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, sent.getPos(), Direction.UP, 0),
                    context());

            assertEquals(SERVER_BLOCK, returned.getPos());
        }

        @Test
        void useItemOnCarriesTheHitOffsetWithTheBlock() {
            Vec3 location = Vec3.atLowerCornerOf(CLIENT_BLOCK).add(0.3, 0.5, 1.0);
            BlockHitResult hit = new BlockHitResult(location, Direction.SOUTH, CLIENT_BLOCK, false);

            ServerboundUseItemOnPacket translated = (ServerboundUseItemOnPacket) PacketTranslator.toServer(
                    new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, 4), context());

            BlockHitResult translatedHit = translated.hitResult();
            assertEquals(SERVER_BLOCK, translatedHit.getBlockPos());
            Vec3 expected = Vec3.atLowerCornerOf(SERVER_BLOCK).add(0.3, 0.5, 1.0);
            assertEquals(expected.x, translatedHit.getLocation().x, 1.0e-9);
            assertEquals(expected.y, translatedHit.getLocation().y, 1.0e-9);
            assertEquals(expected.z, translatedHit.getLocation().z, 1.0e-9);
            assertEquals(Direction.SOUTH, translatedHit.getDirection());
        }

        @Test
        void useItemOnMirrorsTheHitOffsetAndFaceAcrossAGlide() {
            Vec3 location = Vec3.atLowerCornerOf(CLIENT_BLOCK).add(0.3, 0.5, 0.75);
            BlockHitResult hit = new BlockHitResult(location, Direction.NORTH, CLIENT_BLOCK, false);

            ServerboundUseItemOnPacket translated = (ServerboundUseItemOnPacket) PacketTranslator.toServer(
                    new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, 4), mirroredContext());

            BlockHitResult translatedHit = translated.hitResult();
            assertEquals(MIRRORED_SERVER_BLOCK, translatedHit.getBlockPos());
            Vec3 expected = Vec3.atLowerCornerOf(MIRRORED_SERVER_BLOCK).add(0.3, 0.5, 0.25);
            assertEquals(expected.x, translatedHit.getLocation().x, 1.0e-9);
            assertEquals(expected.y, translatedHit.getLocation().y, 1.0e-9);
            assertEquals(expected.z, translatedHit.getLocation().z, 1.0e-9);
            assertEquals(Direction.SOUTH, translatedHit.getDirection());
        }

        @Test
        void playerActionMirrorsItsFaceAcrossAGlide() {
            ServerboundPlayerActionPacket translated = (ServerboundPlayerActionPacket) PacketTranslator.toServer(
                    new ServerboundPlayerActionPacket(
                            ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, CLIENT_BLOCK, Direction.NORTH, 3),
                    mirroredContext());

            assertEquals(MIRRORED_SERVER_BLOCK, translated.getPos());
            assertEquals(Direction.SOUTH, translated.getDirection());
            assertEquals(3, translated.getSequence());
        }

        @Test
        void playerActionKeepsAFaceTheGlideDoesNotTurn() {
            ServerboundPlayerActionPacket translated = (ServerboundPlayerActionPacket) PacketTranslator.toServer(
                    new ServerboundPlayerActionPacket(
                            ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, CLIENT_BLOCK, Direction.UP, 3),
                    mirroredContext());

            assertEquals(Direction.UP, translated.getDirection());
        }

        @Test
        void creativeSlotReturnsANamedComponentToTheServerFrame() {
            ComponentPositions.declare(Set.of());
            ItemStack compass = new ItemStack(Holder.direct(Items.COMPASS));
            compass.set(DataComponents.LODESTONE_TRACKER,
                    new LodestoneTracker(Optional.of(GlobalPos.of(Level.OVERWORLD, CLIENT_BLOCK)), true));

            ServerboundSetCreativeModeSlotPacket translated = (ServerboundSetCreativeModeSlotPacket)
                    PacketTranslator.toServer(new ServerboundSetCreativeModeSlotPacket(36, compass), context());

            assertEquals(36, translated.slotNum());
            assertEquals(Optional.of(GlobalPos.of(Level.OVERWORLD, SERVER_BLOCK)),
                    translated.itemStack().get(DataComponents.LODESTONE_TRACKER).target());
            assertEquals(Optional.of(GlobalPos.of(Level.OVERWORLD, CLIENT_BLOCK)),
                    compass.get(DataComponents.LODESTONE_TRACKER).target());
        }

        @Test
        void creativeSlotWithNoNamedComponentIsThePacketItself() {
            ComponentPositions.declare(Set.of());
            ServerboundSetCreativeModeSlotPacket packet =
                    new ServerboundSetCreativeModeSlotPacket(36, new ItemStack(Holder.direct(Items.COMPASS)));

            assertSame(packet, PacketTranslator.toServer(packet, context()));
        }

        @Test
        void pickItemFromBlockReturnsToTheServerFrame() {
            ServerboundPickItemFromBlockPacket translated = (ServerboundPickItemFromBlockPacket) PacketTranslator.toServer(
                    new ServerboundPickItemFromBlockPacket(CLIENT_BLOCK, true), context());

            assertEquals(SERVER_BLOCK, translated.pos());
        }

        @Test
        void signUpdateReturnsToTheServerFrame() {
            ServerboundSignUpdatePacket translated = (ServerboundSignUpdatePacket) PacketTranslator.toServer(
                    new ServerboundSignUpdatePacket(CLIENT_BLOCK, List.of("a", "b", "c", "d"), SignTextSlot.FRONT),
                    context());

            assertEquals(SERVER_BLOCK, translated.pos());
            assertEquals(List.of("a", "b", "c", "d"), translated.lines());
            assertEquals(SignTextSlot.FRONT, translated.slot());
        }

        @Test
        void blockEntityTagQueryReturnsToTheServerFrame() {
            ServerboundBlockEntityTagQueryPacket translated =
                    (ServerboundBlockEntityTagQueryPacket) PacketTranslator.toServer(
                            new ServerboundBlockEntityTagQueryPacket(8, CLIENT_BLOCK), context());

            assertEquals(SERVER_BLOCK, translated.getPos());
            assertEquals(8, translated.getTransactionId());
        }

        @Test
        void interactKeepsTheHitOffsetForATargetAtTheFarBound() {
            Vec3 entityPosition = new Vec3(-511.8, 64.0, 0.0);
            Vec3 offset = new Vec3(0.5, 0.5, 0.25);
            ServerboundInteractPacket translated = (ServerboundInteractPacket) PacketTranslator.toServer(
                    new ServerboundInteractPacket(21, InteractionHand.MAIN_HAND, offset, false),
                    context(entityId -> entityId == 21 ? entityPosition : null));

            assertEquals(offset, translated.location());
        }
    }

    record SeamProbePayload(BlockPos pos) implements CustomPacketPayload {
        static final Type<SeamProbePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, "seam_probe"));

        @Override
        public Type<SeamProbePayload> type() {
            return TYPE;
        }
    }

    private static final int COUNT = 7;

    record UnregisteredProbePayload(int count) implements CustomPacketPayload {
        static final Type<UnregisteredProbePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, "unregistered_probe"));

        @Override
        public Type<UnregisteredProbePayload> type() {
            return TYPE;
        }
    }

    @Nested
    class ServerboundPayloads {
        @BeforeAll
        static void registerTheProbeThroughThePublicSeamAlone() {
            PacketRewritersV2.registerServerboundPayload(SeamProbePayload.class, (payload, context) -> {
                BlockPos canonical = context.toServer(payload.pos());
                return canonical.equals(payload.pos()) ? payload : new SeamProbePayload(canonical);
            });
        }

        @Test
        void registeredPayloadReturnsToTheServerFrame() {
            ServerboundCustomPayloadPacket translated = (ServerboundCustomPayloadPacket) PacketTranslator.toServer(
                    new ServerboundCustomPayloadPacket(new SeamProbePayload(CLIENT_BLOCK)), context());

            assertEquals(SERVER_BLOCK, ((SeamProbePayload) translated.payload()).pos());
        }

        @Test
        void unregisteredPayloadPassesThrough() {
            ServerboundCustomPayloadPacket packet =
                    new ServerboundCustomPayloadPacket(new UnregisteredProbePayload(COUNT));

            assertSame(packet, PacketTranslator.toServer(packet, context()));
        }

        @Test
        void payloadAlreadyInTheServerFrameKeepsThePacket() {
            ServerboundCustomPayloadPacket packet =
                    new ServerboundCustomPayloadPacket(new SeamProbePayload(SERVER_BLOCK));

            assertSame(packet, PacketTranslator.toServer(packet, context()));
        }
    }

    @Nested
    class ClientboundPayloads {
        @BeforeAll
        static void registerTheProbeThroughThePublicSeamAlone() {
            PacketRewritersV2.registerClientboundPayload(SeamProbePayload.class, (payload, context) -> {
                BlockPos client = context.toClient(payload.pos());
                return client.equals(payload.pos()) ? payload : new SeamProbePayload(client);
            });
        }

        @Test
        void registeredPayloadMovesToTheClientFrame() {
            ClientboundCustomPayloadPacket translated = (ClientboundCustomPayloadPacket) PacketTranslator.toClient(
                    new ClientboundCustomPayloadPacket(new SeamProbePayload(SERVER_BLOCK)), context());

            assertEquals(CLIENT_BLOCK, ((SeamProbePayload) translated.payload()).pos());
        }

        @Test
        void unregisteredPayloadPassesThrough() {
            ClientboundCustomPayloadPacket packet =
                    new ClientboundCustomPayloadPacket(new UnregisteredProbePayload(COUNT));

            assertSame(packet, PacketTranslator.toClient(packet, context()));
        }
    }

    record RecordProbePayload(BlockPos pos, Optional<BlockPos> target, List<Vec3> path, ChunkPos chunk,
            SectionPos section, GlobalPos home, int count) implements CustomPacketPayload {
        static final Type<RecordProbePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, "record_probe"));

        @Override
        public Type<RecordProbePayload> type() {
            return TYPE;
        }
    }

    record ShapedProbePayload(AABB bounds, Vector3d point, List<Vector3dc> path, ProbeMarker marker,
            Optional<ProbeMarker> held) implements CustomPacketPayload {
        static final Type<ShapedProbePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, "shaped_probe"));

        @Override
        public Type<ShapedProbePayload> type() {
            return TYPE;
        }
    }

    record ProbeMarker(BlockPos pos) {
    }

    record RewrittenProbePayload(BlockPos pos) implements CustomPacketPayload {
        static final Type<RewrittenProbePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, "rewritten_probe"));

        @Override
        public Type<RewrittenProbePayload> type() {
            return TYPE;
        }
    }

    record DeniedProbePayload(BlockPos pos) implements CustomPacketPayload {
        static final Type<DeniedProbePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, "denied_probe"));

        @Override
        public Type<DeniedProbePayload> type() {
            return TYPE;
        }
    }

    @Nested
    class RecordPayloads {
        private static final int SECTION_Y = 4;
        private static final double PATH_Y = 70.0;
        private static final double BOX_SIDE_BLOCKS = 1.0;

        @BeforeAll
        static void registerTheRewrittenProbeAndDenyTheDeniedOne() {
            PacketRewritersV2.registerClientboundPayload(RewrittenProbePayload.class,
                    (payload, context) -> new RewrittenProbePayload(BlockPos.ZERO));
            RecordPayloadFold.declare(Set.of(DeniedProbePayload.TYPE.id()), Map.of());
        }

        private static RecordProbePayload probeAt(BlockPos pos, Vec3 point, ChunkPos chunk) {
            return new RecordProbePayload(pos, Optional.of(pos), List.of(point), chunk,
                    SectionPos.of(chunk, SECTION_Y), GlobalPos.of(Level.OVERWORLD, pos), COUNT);
        }

        private static ShapedProbePayload shapedAt(BlockPos pos, double x, double z) {
            Vector3d point = new Vector3d(x, PATH_Y, z);
            return new ShapedProbePayload(new AABB(x, PATH_Y, z, x + BOX_SIDE_BLOCKS, PATH_Y + BOX_SIDE_BLOCKS, z + BOX_SIDE_BLOCKS),
                    point, List.of(point), new ProbeMarker(pos), Optional.of(new ProbeMarker(pos)));
        }

        @Test
        void clientboundRecordMovesEveryPositionToTheClientFrame() {
            ClientboundCustomPayloadPacket translated = (ClientboundCustomPayloadPacket) PacketTranslator.toClient(
                    new ClientboundCustomPayloadPacket(
                            probeAt(SERVER_BLOCK, new Vec3(SERVER_X, PATH_Y, SERVER_Z), SERVER_CHUNK)),
                    context());

            assertEquals(probeAt(CLIENT_BLOCK, new Vec3(CLIENT_X, PATH_Y, CLIENT_Z), CLIENT_CHUNK), translated.payload());
        }

        @Test
        void serverboundRecordReturnsEveryPositionToTheServerFrame() {
            ServerboundCustomPayloadPacket translated = (ServerboundCustomPayloadPacket) PacketTranslator.toServer(
                    new ServerboundCustomPayloadPacket(
                            probeAt(CLIENT_BLOCK, new Vec3(CLIENT_X, PATH_Y, CLIENT_Z), CLIENT_CHUNK)),
                    context());

            assertEquals(probeAt(SERVER_BLOCK, new Vec3(SERVER_X, PATH_Y, SERVER_Z), SERVER_CHUNK), translated.payload());
        }

        @Test
        void clientboundRecordMovesItsBoxesVectorsAndNestedRecords() {
            ClientboundCustomPayloadPacket translated = (ClientboundCustomPayloadPacket) PacketTranslator.toClient(
                    new ClientboundCustomPayloadPacket(shapedAt(SERVER_BLOCK, SERVER_X, SERVER_Z)), context());

            assertEquals(shapedAt(CLIENT_BLOCK, CLIENT_X, CLIENT_Z), translated.payload());
        }

        @Test
        void serverboundRecordReturnsItsBoxesVectorsAndNestedRecords() {
            ServerboundCustomPayloadPacket translated = (ServerboundCustomPayloadPacket) PacketTranslator.toServer(
                    new ServerboundCustomPayloadPacket(shapedAt(CLIENT_BLOCK, CLIENT_X, CLIENT_Z)), context());

            assertEquals(shapedAt(SERVER_BLOCK, SERVER_X, SERVER_Z), translated.payload());
        }

        @Test
        void aRegisteredRewriterTakesPrecedenceOverTheRecordFold() {
            ClientboundCustomPayloadPacket translated = (ClientboundCustomPayloadPacket) PacketTranslator.toClient(
                    new ClientboundCustomPayloadPacket(new RewrittenProbePayload(SERVER_BLOCK)), context());

            assertEquals(new RewrittenProbePayload(BlockPos.ZERO), translated.payload());
        }

        @Test
        void aDeniedPayloadCrossesUntouchedBothWays() {
            ClientboundCustomPayloadPacket clientbound =
                    new ClientboundCustomPayloadPacket(new DeniedProbePayload(SERVER_BLOCK));
            ServerboundCustomPayloadPacket serverbound =
                    new ServerboundCustomPayloadPacket(new DeniedProbePayload(CLIENT_BLOCK));

            assertSame(clientbound, PacketTranslator.toClient(clientbound, context()));
            assertSame(serverbound, PacketTranslator.toServer(serverbound, context()));
        }

        @Test
        void aRecordClassIsInspectedOnce() {
            assertSame(RecordPayloadFold.getForm(RecordProbePayload.class),
                    RecordPayloadFold.getForm(RecordProbePayload.class));
            assertFalse(RecordPayloadFold.getForm(UnregisteredProbePayload.class).hasPositions());
        }
    }
}
