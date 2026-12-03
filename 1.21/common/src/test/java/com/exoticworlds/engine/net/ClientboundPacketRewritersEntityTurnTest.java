package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.world.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.world.WorldLoopBounds;
import com.exoticworlds.engine.seam.ClientPosition;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

class ClientboundPacketRewritersEntityTurnTest {
    private static final int FACE_WIDTH_BLOCKS = 64;
    private static final int VIEW_DISTANCE_CHUNKS = 12;
    private static final int TORUS_WIDTH_IN_CHUNKS = 32;

    private static final SeamTransform CLOCKWISE_TO_THE_SEAT = new SeamTransform(-1, 1, FACE_WIDTH_BLOCKS, -FACE_WIDTH_BLOCKS, true);

    private static final WorldFold TURNED = (WorldFold) Proxy.newProxyInstance(
            WorldFold.class.getClassLoader(),
            new Class<?>[] {WorldFold.class},
            (proxy, method, arguments) -> switch (method.getName()) {
                case "isPreservingLocalIndices" -> false;
                case "getChunkLattice" -> WorldFolds.NOOP.getChunkLattice();
                case "getBlockLattice" -> WorldFolds.NOOP.getBlockLattice();
                case "nearestCopy" -> CLOCKWISE_TO_THE_SEAT.apply((Vec3) arguments[1]);
                case "foldTransformation" -> new DeckTransformation(CLOCKWISE_TO_THE_SEAT.inverse());
                default -> throw new UnsupportedOperationException(method.getName());
            });

    private static final WorldFold TORUS =
            WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(TORUS_WIDTH_IN_CHUNKS)));

    private static final double ANCHOR_X = 60.0;
    private static final int ENTITY_ID = 11;
    private static final UUID ENTITY_UUID = new UUID(1L, 2L);

    private static final BlockPos SERVER_BLOCK = new BlockPos(58, 70, 2);
    private static final BlockPos SEAT_BLOCK = new BlockPos(61, 70, -6);
    private static final Vec3 SERVER_POSITION = new Vec3(58.5, 70.0, 2.5);
    private static final Vec3 SEAT_POSITION = new Vec3(61.5, 70.0, -5.5);

    private static final Vec3 MOVEMENT = new Vec3(1.0, 0.5, 2.0);
    private static final Vec3 TURNED_MOVEMENT = new Vec3(-2.0, 0.5, 1.0);
    private static final float YAW = 45.0F;
    private static final float HEAD_YAW = 22.5F;
    private static final float PITCH = 11.25F;
    private static final float QUARTER_TURN = 90.0F;

    private static final int OWNER_ID = 77;
    private static final int DIRECTION_SLOT = 8;
    private static final float EXPLOSION_RADIUS_BLOCKS = 4.0F;

    private static final short STEP_XA = 100;
    private static final short STEP_YA = 7;
    private static final short STEP_ZA = 300;

    private static TranslationContext context(WorldFold fold, Class<?> entityClass) {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(ANCHOR_X, 0.0, Level.OVERWORLD, null, fold);
        return new TranslationContext(
                fold,
                clientPosition,
                size -> new RegistryFriendlyByteBuf(Unpooled.buffer(size), RegistryAccess.EMPTY),
                Level.OVERWORLD,
                VIEW_DISTANCE_CHUNKS,
                VIEW_DISTANCE_CHUNKS,
                entityId -> SERVER_POSITION,
                entityId -> new TagPositions.Subject(entityClass, null),
                () -> {
                });
    }

    private static TranslationContext turned(Class<?> entityClass) {
        return context(TURNED, entityClass);
    }

    private static ClientboundAddEntityPacket spawn(Vec3 position, int data) {
        return new ClientboundAddEntityPacket(ENTITY_ID, ENTITY_UUID, position.x, position.y, position.z,
                PITCH, YAW, EntityType.PIG, data, MOVEMENT, HEAD_YAW);
    }

    private static BlockPos blockOf(ClientboundAddEntityPacket packet) {
        return BlockPos.containing(packet.getX(), packet.getY(), packet.getZ());
    }

    private static Vec3 movementOf(ClientboundAddEntityPacket packet) {
        return new Vec3(packet.getXa(), packet.getYa(), packet.getZa());
    }

    private static Vec3 movementOf(ClientboundSetEntityMotionPacket packet) {
        return new Vec3(packet.getXa(), packet.getYa(), packet.getZa());
    }

    private static int stateId(Direction facing) {
        BlockState state = Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        return Block.getId(state);
    }

    private static ClientboundRotateHeadPacket headRotation(float yaw) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        buffer.writeVarInt(ENTITY_ID);
        buffer.writeByte(EntityPacketTurns.packDegrees(yaw));
        return new ClientboundRotateHeadPacket(buffer);
    }

    @Test
    void anItemFrameAddedAtAQuarterTurnSeatCarriesTheDirectionTurnedAndSitsInTheSeatedBlock() {
        ClientboundAddEntityPacket seated = ClientboundPacketRewriters.addEntity(
                spawn(Vec3.atLowerCornerOf(SERVER_BLOCK), Direction.NORTH.get3DDataValue()), turned(ItemFrame.class));

        assertEquals(Direction.EAST.get3DDataValue(), seated.getData());
        assertEquals(SEAT_BLOCK, blockOf(seated));
    }

    @Test
    void aPaintingAddedAtAQuarterTurnSeatCarriesTheDirectionTurnedAndSitsInTheSeatedBlock() {
        ClientboundAddEntityPacket seated = ClientboundPacketRewriters.addEntity(
                spawn(Vec3.atLowerCornerOf(SERVER_BLOCK), Direction.WEST.get3DDataValue()), turned(Painting.class));

        assertEquals(Direction.NORTH.get3DDataValue(), seated.getData());
        assertEquals(SEAT_BLOCK, blockOf(seated));
    }

    @Test
    void aFallingBlockAddedAtAQuarterTurnSeatCarriesItsStateTurned() {
        ClientboundAddEntityPacket seated = ClientboundPacketRewriters.addEntity(
                spawn(SERVER_POSITION, stateId(Direction.NORTH)), turned(FallingBlockEntity.class));

        assertEquals(stateId(Direction.EAST), seated.getData());
        assertEquals(SEAT_POSITION, new Vec3(seated.getX(), seated.getY(), seated.getZ()));
    }

    @Test
    void spawnDataThatIsNotADirectionIsUnchanged() {
        ClientboundAddEntityPacket seated = ClientboundPacketRewriters.addEntity(
                spawn(SERVER_POSITION, OWNER_ID), turned(Pig.class));

        assertEquals(OWNER_ID, seated.getData());
    }

    @Test
    void anEntityAddedAtAQuarterTurnSeatCarriesItsYawsAndMovementTurned() {
        ClientboundAddEntityPacket seated = ClientboundPacketRewriters.addEntity(
                spawn(SERVER_POSITION, 0), turned(Pig.class));

        assertEquals(YAW + QUARTER_TURN, seated.getYRot());
        assertEquals(HEAD_YAW + QUARTER_TURN, seated.getYHeadRot());
        assertEquals(PITCH, seated.getXRot());
        assertEquals(TURNED_MOVEMENT, movementOf(seated));
    }

    @Test
    void aRelativeMoveSentToAQuarterTurnSeatIsTurned() {
        ClientboundMoveEntityPacket seated = (ClientboundMoveEntityPacket) EntityPacketTurns.moveEntity(
                new ClientboundMoveEntityPacket.PosRot(
                        ENTITY_ID, STEP_XA, STEP_YA, STEP_ZA, EntityPacketTurns.packDegrees(YAW), EntityPacketTurns.packDegrees(PITCH), true),
                turned(Pig.class));

        assertEquals(ClientboundMoveEntityPacket.PosRot.class, seated.getClass());
        assertEquals(ENTITY_ID, seated.entityId);
        assertEquals(-STEP_ZA, seated.getXa());
        assertEquals(STEP_YA, seated.getYa());
        assertEquals(STEP_XA, seated.getZa());
        assertEquals(YAW + QUARTER_TURN, EntityPacketTurns.unpackDegrees(seated.getyRot()));
        assertEquals(EntityPacketTurns.packDegrees(PITCH), seated.getxRot());
        assertEquals(true, seated.isOnGround());
    }

    @Test
    void aRotationSentToAQuarterTurnSeatIsTurned() {
        ClientboundMoveEntityPacket seated = (ClientboundMoveEntityPacket) EntityPacketTurns.moveEntity(
                new ClientboundMoveEntityPacket.Rot(ENTITY_ID, EntityPacketTurns.packDegrees(YAW), EntityPacketTurns.packDegrees(PITCH), true),
                turned(Pig.class));

        assertEquals(ClientboundMoveEntityPacket.Rot.class, seated.getClass());
        assertEquals(YAW + QUARTER_TURN, EntityPacketTurns.unpackDegrees(seated.getyRot()));
        assertEquals(EntityPacketTurns.packDegrees(PITCH), seated.getxRot());
    }

    @Test
    void aHeadRotationSentToAQuarterTurnSeatIsTurned() {
        ClientboundRotateHeadPacket seated = (ClientboundRotateHeadPacket) EntityPacketTurns.rotateHead(
                headRotation(HEAD_YAW), turned(Pig.class));

        assertEquals(ENTITY_ID, seated.entityId);
        assertEquals(HEAD_YAW + QUARTER_TURN, EntityPacketTurns.unpackDegrees(seated.getYHeadRot()));
    }

    @Test
    void aVelocitySentToAQuarterTurnSeatIsTurned() {
        ClientboundSetEntityMotionPacket seated = (ClientboundSetEntityMotionPacket) EntityPacketTurns.entityMotion(
                new ClientboundSetEntityMotionPacket(ENTITY_ID, MOVEMENT), turned(Pig.class));

        assertEquals(ENTITY_ID, seated.getId());
        assertEquals(TURNED_MOVEMENT, movementOf(seated));
    }

    @Test
    void aSyncedDirectionSentToAQuarterTurnSeatIsTurned() {
        ClientboundSetEntityDataPacket seated = ClientboundPacketRewriters.setEntityData(
                new ClientboundSetEntityDataPacket(ENTITY_ID, List.of(
                        new SynchedEntityData.DataValue<>(DIRECTION_SLOT, EntityDataSerializers.DIRECTION, Direction.NORTH))),
                turned(ItemFrame.class));

        assertEquals(Direction.EAST, seated.packedItems().getFirst().value());
    }

    @Test
    void anExplosionsKnockbackIsTurnedByTheCopyThePlayerStandsOn() {
        ClientboundExplodePacket seated = ClientboundPacketRewriters.explode(
                new ClientboundExplodePacket(SERVER_POSITION.x, SERVER_POSITION.y, SERVER_POSITION.z, EXPLOSION_RADIUS_BLOCKS,
                        List.of(), MOVEMENT, Explosion.BlockInteraction.KEEP, ParticleTypes.EXPLOSION,
                        ParticleTypes.EXPLOSION_EMITTER, SoundEvents.GENERIC_EXPLODE),
                turned(Pig.class));

        assertEquals(TURNED_MOVEMENT,
                new Vec3(seated.getKnockbackX(), seated.getKnockbackY(), seated.getKnockbackZ()));
    }

    @Test
    void aTranslationSeamLeavesAnAddedEntityAsSent() {
        ClientboundAddEntityPacket seated = ClientboundPacketRewriters.addEntity(
                spawn(Vec3.atLowerCornerOf(SERVER_BLOCK), Direction.NORTH.get3DDataValue()), context(TORUS, ItemFrame.class));

        assertEquals(Direction.NORTH.get3DDataValue(), seated.getData());
        assertEquals(Vec3.atLowerCornerOf(SERVER_BLOCK), new Vec3(seated.getX(), seated.getY(), seated.getZ()));
        assertEquals(YAW, seated.getYRot());
        assertEquals(HEAD_YAW, seated.getYHeadRot());
        assertEquals(MOVEMENT, movementOf(seated));
    }

    @Test
    void aTranslationSeamHandsTheFrequentEntityPacketsOnUntouched() {
        TranslationContext context = context(TORUS, Pig.class);
        List<Packet<?>> sent = List.of(
                new ClientboundMoveEntityPacket.PosRot(ENTITY_ID, STEP_XA, STEP_YA, STEP_ZA, EntityPacketTurns.packDegrees(YAW),
                        EntityPacketTurns.packDegrees(PITCH), true),
                new ClientboundMoveEntityPacket.Pos(ENTITY_ID, STEP_XA, STEP_YA, STEP_ZA, true),
                new ClientboundMoveEntityPacket.Rot(ENTITY_ID, EntityPacketTurns.packDegrees(YAW), EntityPacketTurns.packDegrees(PITCH), true),
                headRotation(HEAD_YAW),
                new ClientboundSetEntityMotionPacket(ENTITY_ID, MOVEMENT));

        for (Packet<?> packet : sent) {
            assertSame(packet, PacketTranslator.toClient(packet, context));
        }
    }

    @Test
    void aTurnedFoldRoutesTheFrequentEntityPacketsThroughTheirRewriters() {
        Packet<?> seated = PacketTranslator.toClient(
                new ClientboundSetEntityMotionPacket(ENTITY_ID, MOVEMENT), turned(Pig.class));

        assertEquals(TURNED_MOVEMENT, movementOf((ClientboundSetEntityMotionPacket) seated));
    }
}
