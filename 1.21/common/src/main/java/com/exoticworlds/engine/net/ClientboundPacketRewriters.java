package com.exoticworlds.engine.net;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.ChunkPacketCopy;
import com.exoticworlds.accessors.ChunkPacketPosition;
import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.FoldOrientation;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.mixin.BlockEntityDataPacketAccessor;
import com.exoticworlds.mixin.BlockPositionSourceAccessor;
import com.exoticworlds.mixin.MoveVehiclePacketAccessor;
import com.exoticworlds.mixin.PlayerLookAtPacketAccessor;
import com.exoticworlds.mixin.SectionBlocksUpdatePacketAccessor;
import com.exoticworlds.mixin.TeleportEntityPacketAccessor;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.ClientPosition.BorderCenter;
import com.exoticworlds.engine.seam.MirrorWriter;
import com.google.common.base.Suppliers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.VibrationParticleOption;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundChunksBiomesPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.phys.Vec3;

final class ClientboundPacketRewriters {
    private static final String SOUND_KIND = "sound";

    private static final String PARTICLE_KIND = "particle";

    private static final String FORCED_PARTICLE_KIND = "forced_particle";

    private static final String EXPLOSION_KIND = "explosion";

    private static final StreamCodec<FriendlyByteBuf, BorderCenter> BORDER_CENTER_CODEC = StreamCodec.of(
            (buffer, center) -> {
                buffer.writeDouble(center.x());
                buffer.writeDouble(center.z());
            },
            buffer -> new BorderCenter(buffer.readDouble(), buffer.readDouble()));

    // A section has no stream codec of its own on this version, but it has always traveled as the packed long its
    // own accessors read back, so the codec the swap below needs is two lines rather than a reason to rebuild the packet.
    private static final StreamCodec<FriendlyByteBuf, SectionPos> SECTION_POS_CODEC = StreamCodec.of(
            (buffer, section) -> buffer.writeLong(section.asLong()),
            buffer -> SectionPos.of(buffer.readLong()));

    private static final StreamCodec<FriendlyByteBuf, Vec3> POSITION_CODEC = StreamCodec.of(
            (buffer, position) -> {
                buffer.writeDouble(position.x);
                buffer.writeDouble(position.y);
                buffer.writeDouble(position.z);
            },
            buffer -> new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));

    private record PositionYaw(Vec3 position, float yRot) {
    }

    private static final StreamCodec<FriendlyByteBuf, PositionYaw> POSITION_YAW_CODEC = StreamCodec.of(
            (buffer, moved) -> {
                POSITION_CODEC.encode(buffer, moved.position());
                buffer.writeFloat(moved.yRot());
            },
            buffer -> new PositionYaw(POSITION_CODEC.decode(buffer), buffer.readFloat()));

    private static final StreamCodec<FriendlyByteBuf, PositionYaw> POSITION_PACKED_YAW_CODEC = StreamCodec.of(
            (buffer, moved) -> {
                POSITION_CODEC.encode(buffer, moved.position());
                buffer.writeByte(EntityPacketTurns.packDegrees(moved.yRot()));
            },
            buffer -> new PositionYaw(POSITION_CODEC.decode(buffer), EntityPacketTurns.unpackDegrees(buffer.readByte())));

    static Packet<?> levelChunk(ClientboundLevelChunkWithLightPacket packet, TranslationContext context) {
        ChunkPos serverPos = new ChunkPos(packet.getX(), packet.getZ());
        if (context.fold().isPreservingLocalIndices()) {
            return movedCopy(packet, context.toClient(serverPos, ChunkTraffic.CHUNK_DATA));
        }

        DeckTransformation move = context.toClientChunkMove(packet, serverPos, ChunkTraffic.CHUNK_DATA);
        ChunkPos clientPos = move.apply(serverPos);
        FoldOrientation orientation = move.getOrientation();
        Packet<?> seated = turnedChunk(packet, clientPos, orientation, context);
        if (!context.isSendingChunkSeats()) {
            return seated;
        }

        ChunkSeatPayload seat = new ChunkSeatPayload(clientPos.toLong(), serverPos.toLong(), orientation.inverse());
        return new ClientboundBundlePacket(List.of(new ClientboundCustomPayloadPacket(seat), toGamePacket(seated)));
    }

    private static Packet<?> turnedChunk(ClientboundLevelChunkWithLightPacket packet, ChunkPos clientPos,
            FoldOrientation orientation, TranslationContext context) {
        if (orientation.isIdentity()) {
            return movedCopy(packet, clientPos);
        }

        RegistryFriendlyByteBuf target = PacketTranslator.buffer(context);
        target.writeInt(clientPos.x);
        target.writeInt(clientPos.z);
        TurnedChunkData.turned(packet.getChunkData(), orientation, target::registryAccess).write(target);
        TurnedChunkData.turned(packet.getLightData(), orientation).write(target);
        return ClientboundLevelChunkWithLightPacket.STREAM_CODEC.decode(target);
    }

    @SuppressWarnings("unchecked")
    private static Packet<? super ClientGamePacketListener> toGamePacket(Packet<?> packet) {
        return (Packet<? super ClientGamePacketListener>) packet;
    }

    static Packet<?> lightUpdate(ClientboundLightUpdatePacket packet, TranslationContext context) {
        ChunkPos serverPos = new ChunkPos(packet.getX(), packet.getZ());
        if (context.fold().isPreservingLocalIndices()) {
            return movedCopy(packet, context.toClient(serverPos, ChunkTraffic.LIGHT_UPDATE));
        }

        DeckTransformation move = context.toClientMove(serverPos, ChunkTraffic.LIGHT_UPDATE);
        ChunkPos clientPos = move.apply(serverPos);
        FoldOrientation orientation = move.getOrientation();
        if (orientation.isIdentity()) {
            return movedCopy(packet, clientPos);
        }

        RegistryFriendlyByteBuf target = PacketTranslator.buffer(context);
        target.writeVarInt(clientPos.x);
        target.writeVarInt(clientPos.z);
        TurnedChunkData.turned(packet.getLightData(), orientation).write(target);
        return ClientboundLightUpdatePacket.STREAM_CODEC.decode(target);
    }

    private static Packet<?> movedCopy(Packet<?> packet, ChunkPos clientPos) {
        Packet<?> copy = ((ChunkPacketCopy) packet).exotic_worlds$copy();
        ChunkPacketPosition accessor = (ChunkPacketPosition) copy;
        accessor.exotic_worlds$setX(clientPos.x);
        accessor.exotic_worlds$setZ(clientPos.z);
        return copy;
    }

    static Packet<?> forgetChunk(ClientboundForgetLevelChunkPacket packet, TranslationContext context) {
        List<ChunkPos> candidates = context.forgetSeats(packet, packet.pos());
        if (candidates.size() == 1) {
            return new ClientboundForgetLevelChunkPacket(candidates.getFirst());
        }

        List<Packet<? super ClientGamePacketListener>> forgets = new ArrayList<>(candidates.size());
        for (ChunkPos candidate : candidates) {
            forgets.add(new ClientboundForgetLevelChunkPacket(candidate));
        }

        return new ClientboundBundlePacket(forgets);
    }

    static ClientboundSetChunkCacheCenterPacket chunkCacheCenter(ClientboundSetChunkCacheCenterPacket packet, TranslationContext context) {
        ChunkPos clientPos = context.toClientCacheCenter(new ChunkPos(packet.getX(), packet.getZ()));
        return new ClientboundSetChunkCacheCenterPacket(clientPos.x, clientPos.z);
    }

    static ClientboundPlayerPositionPacket playerPosition(ClientboundPlayerPositionPacket packet, TranslationContext context) {
        ClientPosition clientPosition = context.clientPosition();

        if (!clientPosition.isForDimension(context.dimension())) {
            context.rebase().run();
            return packet;
        }

        Set<RelativeMovement> relatives = packet.getRelativeArguments();
        WorldFold fold = context.fold();
        Vec3 mirror = new Vec3(clientPosition.getX(), 0.0, clientPosition.getZ());
        FoldOrientation standing = clientPosition.orientation(fold);
        Vec3 position = new Vec3(packet.getX(), packet.getY(), packet.getZ());
        Vec3 clientDestination = clientPosition.destinationOf(fold, position, relatives);
        FoldOrientation arriving = relatives.contains(RelativeMovement.X) || relatives.contains(RelativeMovement.Z)
                ? standing
                : clientPosition.orientationAt(fold, clientDestination);
        clientPosition.set(clientDestination, MirrorWriter.POSITION_PACKET);

        Vec3 sentPosition = sentPosition(fold, position, relatives, clientDestination, mirror, standing);
        boolean isRelativeYaw = relatives.contains(RelativeMovement.Y_ROT);
        FoldOrientation ofYaw = isRelativeYaw ? standing : arriving;
        return new ClientboundPlayerPositionPacket(
                sentPosition.x,
                packet.getY(),
                sentPosition.z,
                isRelativeYaw ? ofYaw.applyToYawChange(packet.getYRot()) : ofYaw.applyToYaw(packet.getYRot()),
                packet.getXRot(), relatives, packet.getId());
    }

    private static Vec3 sentPosition(WorldFold fold, Vec3 position, Set<RelativeMovement> relatives,
            Vec3 clientDestination, Vec3 mirror, FoldOrientation standing) {
        boolean isRelativeX = relatives.contains(RelativeMovement.X);
        boolean isRelativeZ = relatives.contains(RelativeMovement.Z);
        return isRelativeX && isRelativeZ
                ? standing.applyToDelta(ClientPosition.foldStep(fold, position))
                : new Vec3(
                        isRelativeX ? clientDestination.x - mirror.x : clientDestination.x,
                        position.y,
                        isRelativeZ ? clientDestination.z - mirror.z : clientDestination.z);
    }

    static ClientboundAddEntityPacket addEntity(ClientboundAddEntityPacket packet, TranslationContext context) {
        Class<?> turnedEntityClass = EntityPacketTurns.getTurnedEntityClass(context, packet.getId());
        EntitySeat seat = EntitySeat.of(context, EntityPacketTurns.spawnPosition(packet, turnedEntityClass));
        Vec3 clientPos = seat.position();
        FoldOrientation orientation = seat.orientation();
        return new ClientboundAddEntityPacket(
                packet.getId(), packet.getUUID(),
                clientPos.x, clientPos.y, clientPos.z,
                packet.getXRot(), orientation.applyToYaw(packet.getYRot()), packet.getType(),
                EntityPacketTurns.spawnData(packet.getData(), turnedEntityClass, orientation),
                orientation.applyToDelta(new Vec3(packet.getXa(), packet.getYa(), packet.getZa())), orientation.applyToYaw(packet.getYHeadRot()));
    }

    // An entity teleport carries no relative flags on this version — it is always an absolute position — so there is no
    // axis to leave alone. The packet also offers no constructor to rebuild from values, so the position is swapped on
    // the wire, behind the entity id that opens it.
    static ClientboundTeleportEntityPacket teleportEntity(ClientboundTeleportEntityPacket packet,
            TranslationContext context) {
        PacketReach reach = context.getTrackedReach();
        return PacketTranslator.rewritePosition(
                (teleportPacket, output) -> ((TeleportEntityPacketAccessor) teleportPacket).exotic_worlds$write(output),
                TeleportEntityPacketAccessor::exotic_worlds$create,
                ByteBufCodecs.VAR_INT, POSITION_PACKED_YAW_CODEC,
                packet, context, (entityId, moved) -> {
                    Vec3 clientPos = context.toClient(moved.position(), reach);
                    return new PositionYaw(clientPos,
                            EntitySeat.orientationAt(context, clientPos).applyToYaw(moved.yRot()));
                });
    }

    static Packet<?> moveVehicle(ClientboundMoveVehiclePacket packet, TranslationContext context) {
        PacketReach reach = context.getTrackedReach();
        return PacketTranslator.rewritePosition(
                (vehiclePacket, output) -> ((MoveVehiclePacketAccessor) vehiclePacket).exotic_worlds$write(output),
                MoveVehiclePacketAccessor::exotic_worlds$create,
                POSITION_YAW_CODEC, packet, context,
                moved -> {
                    Vec3 clientPos = context.toClient(moved.position(), reach);
                    return new PositionYaw(clientPos,
                            context.clientPosition().orientationAt(context.fold(), clientPos)
                                    .applyToYaw(moved.yRot()));
                });
    }

    static ClientboundBlockUpdatePacket blockUpdate(ClientboundBlockUpdatePacket packet, TranslationContext context) {
        BlockSeat seat = BlockSeat.of(context, packet.getPos(), ChunkTraffic.BLOCK_UPDATE);
        return new ClientboundBlockUpdatePacket(seat.pos(), seat.orientation().applyToState(packet.getBlockState()));
    }

    static ClientboundSectionBlocksUpdatePacket sectionBlocksUpdate(ClientboundSectionBlocksUpdatePacket packet, TranslationContext context) {
        ChunkPos serverPos = ((SectionBlocksUpdatePacketAccessor) packet).exotic_worlds$getSectionPos().chunk();
        if (context.fold().isPreservingLocalIndices()) {
            return movedSection(packet, context, context.toClient(serverPos, ChunkTraffic.SECTION_BLOCKS));
        }

        DeckTransformation move = context.toClientMove(serverPos, ChunkTraffic.SECTION_BLOCKS);
        ClientboundSectionBlocksUpdatePacket seated = movedSection(packet, context, move.apply(serverPos));
        SectionBlocksUpdatePacketAccessor changes = (SectionBlocksUpdatePacketAccessor) seated;
        TurnedChunkData.turnSectionChanges(changes.exotic_worlds$getPositions(), changes.exotic_worlds$getStates(),
                move.getOrientation());
        return seated;
    }

    private static ClientboundSectionBlocksUpdatePacket movedSection(ClientboundSectionBlocksUpdatePacket packet,
            TranslationContext context, ChunkPos clientPos) {
        return PacketTranslator.rewritePosition(
                (sectionPacket, output) -> ((SectionBlocksUpdatePacketAccessor) sectionPacket).exotic_worlds$write(output),
                SectionBlocksUpdatePacketAccessor::exotic_worlds$create,
                SECTION_POS_CODEC, packet, context,
                section -> SectionPos.of(clientPos, section.y()));
    }

    static ClientboundBlockEntityDataPacket blockEntityData(ClientboundBlockEntityDataPacket packet, TranslationContext context) {
        return BlockEntityDataPacketAccessor.exotic_worlds$create(
                context.toClient(packet.getPos(), ChunkTraffic.BLOCK_ENTITY), packet.getType(), packet.getTag());
    }

    static ClientboundBlockDestructionPacket blockDestruction(ClientboundBlockDestructionPacket packet, TranslationContext context) {
        return new ClientboundBlockDestructionPacket(
                packet.getId(), context.toClient(packet.getPos(), ChunkTraffic.BLOCK_DESTRUCTION),
                packet.getProgress());
    }

    static ClientboundLevelEventPacket levelEvent(ClientboundLevelEventPacket packet, TranslationContext context) {
        if (packet.isGlobalEvent()) {
            return new ClientboundLevelEventPacket(
                    packet.getType(), context.nearestCopy(packet.getPos()), packet.getData(), true);
        }

        BlockSeat seat = BlockSeat.of(context, packet.getPos(), ChunkTraffic.LEVEL_EVENT);
        return new ClientboundLevelEventPacket(
                packet.getType(), seat.pos(),
                EventDirections.turnedLevelEventData(packet.getType(), packet.getData(), seat.orientation()),
                false);
    }

    static ClientboundSetEntityDataPacket setEntityData(ClientboundSetEntityDataPacket packet, TranslationContext context) {
        List<SynchedEntityData.DataValue<?>> items = packet.packedItems();
        Supplier<EntitySeat> seat = Suppliers.memoize(() -> EntitySeat.ofEntity(context, packet.id()));
        Supplier<Vec3> anchor = () -> seat.get().position();
        FoldedValue.Leaves leaves = FoldedValue.towardLeaves(context, anchor);
        UnaryOperator<Object> fallback = seatedValueFold(context, seat);
        TagPositions.Subject subject = context.entity().apply(packet.id());
        Class<?> entityType = subject == null ? null : subject.type();
        List<SynchedEntityData.DataValue<?>> translated = new ArrayList<>(items.size());
        boolean isChanged = false;
        for (SynchedEntityData.DataValue<?> item : items) {
            SynchedEntityData.DataValue<?> clientItem =
                    toClientData(item, entityType, anchor, leaves, fallback, context);
            isChanged |= clientItem != item;
            translated.add(clientItem);
        }

        return isChanged ? new ClientboundSetEntityDataPacket(packet.id(), translated) : packet;
    }

    private static SynchedEntityData.DataValue<?> toClientData(SynchedEntityData.DataValue<?> item,
            @Nullable Class<?> entityType, Supplier<Vec3> anchor, FoldedValue.Leaves leaves,
            UnaryOperator<Object> fallback, TranslationContext context) {
        PacketTranslator.EntityDataRewriter<Object> dataRewriter =
                PacketTranslator.entityDataRewriterFor(entityType, item);
        if (dataRewriter != null) {
            Object rewritten = dataRewriter.rewrite(item.value(), context, anchor.get());
            return rewritten == item.value() ? item : withValue(item, rewritten);
        }

        Object value = item.value();
        if (!isFoldedAsEntityData(value)) {
            return item;
        }

        Object clientValue = FoldedValue.walk(context, leaves, value, fallback);
        return clientValue == value ? item : withValue(item, clientValue);
    }

    // Past a registered serializer, only the position types this mod owns fold; a foreign value stays as sent.
    private static boolean isFoldedAsEntityData(Object value) {
        return switch (value) {
            case BlockPos pos -> true;
            case GlobalPos globalPos -> true;
            case ParticleOptions particle -> true;
            case Direction face -> true;
            case ItemStack stack -> true;
            case Optional<?> held -> held.isPresent() && isFoldedAsEntityData(held.get());
            case List<?> values -> isParticleList(values);
            default -> false;
        };
    }

    private static boolean isParticleList(List<?> values) {
        if (values.isEmpty()) {
            return false;
        }

        for (Object value : values) {
            if (!(value instanceof ParticleOptions)) {
                return false;
            }
        }

        return true;
    }

    private static UnaryOperator<Object> seatedValueFold(TranslationContext context, Supplier<EntitySeat> seat) {
        return value -> switch (value) {
            case ParticleOptions particle -> toClientParticle(context, particle, seat.get().position());
            case Direction face -> seat.get().orientation().applyToFace(face);
            case ItemStack stack -> ComponentPositions.seatedToward(stack, context, () -> seat.get().position());
            default -> value;
        };
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static SynchedEntityData.DataValue<?> withValue(SynchedEntityData.DataValue<?> item, Object value) {
        return new SynchedEntityData.DataValue(item.id(), item.serializer(), value);
    }

    static ClientboundBlockEventPacket blockEvent(ClientboundBlockEventPacket packet, TranslationContext context) {
        BlockSeat seat = BlockSeat.of(context, packet.getPos(), ChunkTraffic.BLOCK_EVENT);
        return new ClientboundBlockEventPacket(
                seat.pos(), packet.getBlock(), packet.getB0(),
                EventDirections.turnedBlockEventData(
                        packet.getBlock(), packet.getB0(), packet.getB1(), seat.orientation()));
    }

    static ClientboundOpenSignEditorPacket openSignEditor(ClientboundOpenSignEditorPacket packet, TranslationContext context) {
        return new ClientboundOpenSignEditorPacket(
                context.toClient(packet.getPos(), ChunkTraffic.SIGN_EDITOR), packet.isFrontText());
    }

    static ClientboundSoundPacket sound(ClientboundSoundPacket packet, TranslationContext context) {
        Vec3 clientPos = context.toClientMeasured(
                new Vec3(packet.getX(), packet.getY(), packet.getZ()), SOUND_KIND);
        return new ClientboundSoundPacket(
                packet.getSound(), packet.getSource(),
                clientPos.x, clientPos.y, clientPos.z,
                packet.getVolume(), packet.getPitch(), packet.getSeed());
    }

    static ClientboundLevelParticlesPacket levelParticles(ClientboundLevelParticlesPacket packet, TranslationContext context) {
        Vec3 clientOrigin = context.toClientMeasured(
                new Vec3(packet.getX(), packet.getY(), packet.getZ()),
                packet.isOverrideLimiter() ? FORCED_PARTICLE_KIND : PARTICLE_KIND);
        return new ClientboundLevelParticlesPacket(
                toClientParticle(context, packet.getParticle(), clientOrigin),
                packet.isOverrideLimiter(),
                clientOrigin.x, clientOrigin.y, clientOrigin.z,
                packet.getXDist(), packet.getYDist(), packet.getZDist(), packet.getMaxSpeed(), packet.getCount());
    }

    static ClientboundExplodePacket explode(ClientboundExplodePacket packet, TranslationContext context) {
        Vec3 serverCenter = new Vec3(packet.getX(), packet.getY(), packet.getZ());
        Vec3 clientCenter = context.toClientMeasured(serverCenter, EXPLOSION_KIND);
        return new ClientboundExplodePacket(
                clientCenter.x, clientCenter.y, clientCenter.z, packet.getPower(),
                toClientBlown(packet.getToBlow(), serverCenter, clientCenter),
                toClientKnockback(context, new Vec3(packet.getKnockbackX(), packet.getKnockbackY(), packet.getKnockbackZ())),
                packet.getBlockInteraction(),
                toClientParticle(context, packet.getSmallExplosionParticles(), clientCenter),
                toClientParticle(context, packet.getLargeExplosionParticles(), clientCenter),
                packet.getExplosionSound());
    }

    private static List<BlockPos> toClientBlown(List<BlockPos> blown, Vec3 serverCenter, Vec3 clientCenter) {
        int shiftX = Mth.floor(clientCenter.x) - Mth.floor(serverCenter.x);
        int shiftZ = Mth.floor(clientCenter.z) - Mth.floor(serverCenter.z);
        if (blown.isEmpty() || (shiftX == 0 && shiftZ == 0)) {
            return blown;
        }

        List<BlockPos> translated = new ArrayList<>(blown.size());
        for (BlockPos pos : blown) {
            translated.add(pos.offset(shiftX, 0, shiftZ));
        }

        return translated;
    }

    private static Vec3 toClientKnockback(TranslationContext context, Vec3 knockback) {
        ClientPosition clientPosition = context.clientPosition();
        if (context.fold().isPreservingLocalIndices() || !clientPosition.isForDimension(context.dimension())) {
            return knockback;
        }

        return clientPosition.orientation(context.fold()).applyToDelta(knockback);
    }

    private static ParticleOptions toClientParticle(TranslationContext context, ParticleOptions particle,
            Vec3 clientOrigin) {
        return switch (particle) {
            case VibrationParticleOption vibration -> {
                if (!(vibration.getDestination() instanceof BlockPositionSource destination)) {
                    yield particle;
                }

                BlockPos serverDestination = ((BlockPositionSourceAccessor) destination).exotic_worlds$getPos();
                BlockPos clientDestination = FoldedValue.nearestCopy(context, clientOrigin, serverDestination);
                yield new VibrationParticleOption(
                        new BlockPositionSource(clientDestination), vibration.getArrivalInTicks());
            }
            default -> {
                PacketTranslator.ParticleTranslation<ParticleOptions> particleRewriter =
                        PacketTranslator.getParticleRewriter(particle);
                yield particleRewriter == null ? particle : particleRewriter.rewrite(particle, context, clientOrigin);
            }
        };
    }

    static Packet<?> setDefaultSpawnPosition(ClientboundSetDefaultSpawnPositionPacket packet, TranslationContext context) {
        if (!Level.OVERWORLD.equals(context.dimension())) {
            return packet;
        }

        BlockPos clientPos = context.nearestCopy(packet.getPos());
        context.clientPosition().setHeldSpawn(clientPos);
        return new ClientboundSetDefaultSpawnPositionPacket(clientPos, packet.getAngle());
    }

    static <T extends Packet<?>> Packet<?> borderCenter(T packet, TranslationContext context,
            BiConsumer<T, RegistryFriendlyByteBuf> writer, Function<FriendlyByteBuf, T> reader) {
        if (!context.clientPosition().isForDimension(context.dimension())) {
            return packet;
        }

        return PacketTranslator.rewritePosition(writer, reader, BORDER_CENTER_CODEC, packet, context,
                center -> toClientBorderCenter(context, center));
    }

    private static BorderCenter toClientBorderCenter(TranslationContext context, BorderCenter center) {
        ClientPosition clientPosition = context.clientPosition();
        BorderCenter clientCenter = nearestCopyCenter(context.fold(), clientPosition, center);
        clientPosition.setHeldBorderCenter(clientCenter);
        return clientCenter;
    }

    static BorderCenter nearestCopyCenter(WorldFold fold, ClientPosition clientPosition,
            BorderCenter center) {
        Vec3 nearest = clientPosition.nearestCopy(fold, clientPosition.anchor(0.0),
                new Vec3(center.x(), 0.0, center.z()));
        return new BorderCenter(nearest.x, nearest.z);
    }

    static ClientboundPlayerLookAtPacket playerLookAt(ClientboundPlayerLookAtPacket packet, TranslationContext context) {
        PlayerLookAtPacketAccessor accessor = (PlayerLookAtPacketAccessor) packet;
        Vec3 serverPos = new Vec3(accessor.exotic_worlds$getX(), 0.0, accessor.exotic_worlds$getZ());
        Vec3 near = context.nearestCopy(serverPos);
        if (near.equals(serverPos)) {
            return packet;
        }

        RegistryFriendlyByteBuf buffer = PacketTranslator.buffer(context);
        accessor.exotic_worlds$write(buffer);
        ClientboundPlayerLookAtPacket copy = PlayerLookAtPacketAccessor.exotic_worlds$create(buffer);
        PlayerLookAtPacketAccessor copyAccessor = (PlayerLookAtPacketAccessor) copy;
        copyAccessor.exotic_worlds$setX(near.x);
        copyAccessor.exotic_worlds$setZ(near.z);
        return copy;
    }

    static Packet<?> damageEvent(ClientboundDamageEventPacket packet, TranslationContext context) {
        if (packet.sourcePosition().isEmpty()) {
            return packet;
        }

        PacketReach reach = context.getTrackedReach();
        return new ClientboundDamageEventPacket(
                packet.entityId(), packet.sourceType(), packet.sourceCauseId(), packet.sourceDirectId(),
                packet.sourcePosition().map(position -> context.toClient(position, reach)));
    }

    static ClientboundChunksBiomesPacket chunkBiomes(ClientboundChunksBiomesPacket packet, TranslationContext context) {
        Stream<ClientboundChunksBiomesPacket.ChunkBiomeData> chunks = packet.chunkBiomeData().stream();
        if (!context.fold().isPreservingLocalIndices()) {
            chunks = chunks.filter(data -> context.isStanding(data.pos()));
        }

        return new ClientboundChunksBiomesPacket(chunks
                .map(data -> chunkBiomeData(data, context))
                .toList());
    }

    private static ClientboundChunksBiomesPacket.ChunkBiomeData chunkBiomeData(
            ClientboundChunksBiomesPacket.ChunkBiomeData data, TranslationContext context) {
        if (context.fold().isPreservingLocalIndices()) {
            return new ClientboundChunksBiomesPacket.ChunkBiomeData(
                    context.toClient(data.pos(), ChunkTraffic.CHUNK_BIOMES), data.buffer());
        }

        DeckTransformation move = context.toClientMove(data.pos(), ChunkTraffic.CHUNK_BIOMES);
        return new ClientboundChunksBiomesPacket.ChunkBiomeData(move.apply(data.pos()), TurnedChunkData.turnedBiomes(
                data.buffer(), move.getOrientation(), () -> PacketTranslator.buffer(context).registryAccess()));
    }

    private ClientboundPacketRewriters() {
    }
}
