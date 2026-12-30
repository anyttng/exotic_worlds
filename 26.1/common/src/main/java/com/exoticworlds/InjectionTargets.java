package com.exoticworlds;

import org.objectweb.asm.Opcodes;

public final class InjectionTargets {
    public static final String AABB_DISTANCE_TO_SQR =
            "Lnet/minecraft/world/phys/AABB;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D";

    public static final String AABB_INTERSECTS =
            "Lnet/minecraft/world/phys/AABB;intersects(Lnet/minecraft/world/phys/AABB;)Z";

    public static final String ACQUIRE_POI_CREATE_LAMBDA = "lambda$create$3";

    public static final String BEE = "net.minecraft.world.entity.animal.bee.Bee";

    public static final String BIOME_GET_TEMPERATURE = "getTemperature(Lnet/minecraft/core/BlockPos;I)F";

    public static final String BIOME_SOURCE_GET_NOISE_BIOME =
            "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;";

    public static final String BLOCK_ENTITY_LOAD_STATIC =
            "Lnet/minecraft/world/level/block/entity/BlockEntity;loadStatic(Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/nbt/CompoundTag;"
                    + "Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/level/block/entity/BlockEntity;";

    public static final String BLOCK_POS_AS_LONG = "Lnet/minecraft/core/BlockPos;asLong()J";

    public static final String BLOCK_POS_CLOSER_THAN =
            "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z";

    public static final String BLOCK_POS_CLOSER_TO_CENTER_THAN =
            "Lnet/minecraft/core/BlockPos;closerToCenterThan(Lnet/minecraft/core/Position;D)Z";

    public static final String BLOCK_POS_DIST_MANHATTAN =
            "Lnet/minecraft/core/BlockPos;distManhattan(Lnet/minecraft/core/Vec3i;)I";

    public static final String BLOCK_POS_DIST_SQR =
            "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D";

    public static final String BLOCK_POS_DIST_TO_CENTER_SQR =
            "Lnet/minecraft/core/BlockPos;distToCenterSqr(Lnet/minecraft/core/Position;)D";

    public static final String BLOCK_POS_EQUALS = "Lnet/minecraft/core/BlockPos;equals(Ljava/lang/Object;)Z";

    public static final String BLOCK_POS_OFFSET_PACKED =
            "Lnet/minecraft/core/BlockPos;offset(JLnet/minecraft/core/Direction;)J";

    public static final String BLOCK_POS_RELATIVE =
            "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;";

    public static final String BLOCK_POS_SUBTRACT =
            "Lnet/minecraft/core/BlockPos;subtract(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;";

    public static final String BLOCK_STATE_BASE_GET_COLLISION_SHAPE =
            "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;";

    public static final String BLOCK_STATE_GET_OFFSET =
            "Lnet/minecraft/world/level/block/state/BlockState;getOffset(Lnet/minecraft/core/BlockPos;)"
                    + "Lnet/minecraft/world/phys/Vec3;";

    public static final String BOAT_ITEM_USE =
            "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;";

    public static final String CHUNK_ACCESS_MARK_POS_FOR_POST_PROCESSING =
            "Lnet/minecraft/world/level/chunk/ChunkAccess;markPosForPostprocessing(Lnet/minecraft/core/BlockPos;)V";

    public static final String CHUNK_POS_PACK = "Lnet/minecraft/world/level/ChunkPos;pack(II)J";

    public static final String CHUNK_POS_OF_BLOCK_AT = "INVOKE";

    public static final String CHUNK_POS_OF_BLOCK =
            "Lnet/minecraft/world/level/ChunkPos;containing(Lnet/minecraft/core/BlockPos;)"
                    + "Lnet/minecraft/world/level/ChunkPos;";

    public static final String CHUNK_STATUS_TASKS_BIOMES_STEP = "generateBiomes";

    public static final String CHUNK_STATUS_TASKS_CARVERS_STEP = "generateCarvers";

    public static final String CHUNK_STATUS_TASKS_NOISE_BIOMES_STEP = "generateBiomes";

    public static final String CHUNK_STATUS_TASKS_NOISE_STEP = "generateNoise";

    public static final String CHUNK_STATUS_TASKS_SURFACE_STEP = "generateSurface";

    public static final String CONSUMER_ACCEPT = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V";

    public static final String DENSITY_FUNCTION_COMPUTE =
            "Lnet/minecraft/world/level/levelgen/DensityFunction;compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D";

    public static final String DENSITY_FUNCTION_OVERRIDE_COMPUTE =
            "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D";

    public static final String DISTANCE_PREDICATE_MATCHES =
            "Lnet/minecraft/advancements/criterion/DistancePredicate;matches(DDDDDD)Z";

    public static final String DRIP_PARTICLE_BLOCK = "net.minecraft.world.level.block.PointedDripstoneBlock";

    public static final String DRIP_PARTICLE_SPAWN =
            "spawnDripParticle(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/Fluid;"
                    + "Lnet/minecraft/core/BlockPos;)V";

    public static final String ENDERMAN = "net.minecraft.world.entity.monster.EnderMan";

    public static final String ENTITY_COLLECT_COLLIDERS =
            "collectColliders(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;"
                    + "Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;";

    public static final String ENTITY_GET_BOUNDING_BOX =
            "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;";

    public static final String ENTITY_GET_EYE_POSITION =
            "Lnet/minecraft/world/entity/Entity;getEyePosition()Lnet/minecraft/world/phys/Vec3;";

    public static final String ENTITY_GET_X = "Lnet/minecraft/world/entity/Entity;getX()D";

    public static final String ENTITY_GET_Z = "Lnet/minecraft/world/entity/Entity;getZ()D";

    public static final String ENTITY_POSITION =
            "Lnet/minecraft/world/entity/Entity;position()Lnet/minecraft/world/phys/Vec3;";

    public static final String EVOKER_ATTACK_SPELL_GOAL =
            "net.minecraft.world.entity.monster.illager.Evoker$EvokerAttackSpellGoal";

    public static final String EXPERIENCE_ORB_FOLLOW_PLAYER = "followNearbyPlayer";

    public static final String GO_TO_TARGET_LOCATION_CREATE_LAMBDA = "lambda$create$2";

    public static final String GUI_GRAPHICS_EXTRACTOR_BLIT =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;"
                    + "Lnet/minecraft/resources/Identifier;IIFFIIII)V";

    public static final String INTERACT_WITH_DOOR_OTHER_MOBS_LAMBDA = "lambda$areOtherMobsComingThroughDoor$2";

    public static final String ITEM_STACK_GET =
            "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;";

    public static final String LAND_RANDOM_POS_GET_POS_AWAY =
            "getPosAway(Lnet/minecraft/world/entity/PathfinderMob;DDI"
                    + "Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";

    public static final String LEVEL_CHUNK_GET_HEIGHT =
            "Lnet/minecraft/world/level/chunk/LevelChunk;"
                    + "getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I";

    public static final String CAMERA_BLOCK_POSITION = "Lnet/minecraft/client/Camera;blockPosition()Lnet/minecraft/core/BlockPos;";

    public static final String CAMERA_POSITION = "Lnet/minecraft/client/Camera;position()Lnet/minecraft/world/phys/Vec3;";

    public static final String CAMERA_Y_ROT = "Lnet/minecraft/client/Camera;yRot()F";

    public static final String LEVEL_GET_BLOCK_STATE =
            "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)"
                    + "Lnet/minecraft/world/level/block/state/BlockState;";

    public static final String LIVING_ENTITY_CHECK_FALL_DAMAGE =
            "checkFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V";

    public static final String LIVING_ENTITY_GET_X = "Lnet/minecraft/world/entity/LivingEntity;getX()D";

    public static final String LIVING_ENTITY_GET_Y_ROT = "Lnet/minecraft/world/entity/LivingEntity;getYRot()F";

    public static final String LIVING_ENTITY_GET_Z = "Lnet/minecraft/world/entity/LivingEntity;getZ()D";

    public static final String LIVING_ENTITY_POSITION =
            "Lnet/minecraft/world/entity/LivingEntity;position()Lnet/minecraft/world/phys/Vec3;";

    public static final String LLAMA = "net.minecraft.world.entity.animal.equine.Llama";

    public static final String LOCAL_PLAYER_GET_X = "Lnet/minecraft/client/player/LocalPlayer;getX()D";

    public static final String LOCAL_PLAYER_GET_Z = "Lnet/minecraft/client/player/LocalPlayer;getZ()D";

    public static final String LOCATE_HIDING_PLACE_CREATE_LAMBDA = "lambda$create$5";

    public static final String LOCATE_HIDING_PLACE_CREATE_SECOND_LAMBDA = "lambda$create$10";

    public static final String LOOK_CONTROL = "net.minecraft.world.entity.ai.control.LookControl";

    public static final String MACE_ITEM_KNOCKBACK_LAMBDA = "lambda$knockback$0";

    public static final String MAP_ITEM_SAVED_DATA_CENTER_X =
            "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;centerX:I";

    public static final String MAP_ITEM_SAVED_DATA_CENTER_Z =
            "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;centerZ:I";

    public static final String MAP_PUT =
            "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";

    public static final String MOB_EFFECT_UTIL_ADD_EFFECT_TO_PLAYERS_AROUND_LAMBDA =
            "lambda$addEffectToPlayersAround$0";

    public static final String MOVE_THROUGH_VILLAGE_GOAL_CAN_USE_LAMBDA = "lambda$canUse$0";

    public static final String MOVE_THROUGH_VILLAGE_GOAL_CAN_USE_LAMBDA_INTERMEDIARY = "lambda$canUse$0";

    public static final String MOVE_VEHICLE_PACKET_Y_ROT =
            "Lnet/minecraft/network/protocol/game/ServerboundMoveVehiclePacket;yRot()F";

    public static final String MTH_ATAN2 = "Lnet/minecraft/util/Mth;atan2(DD)D";

    public static final String MTH_SQUARE_LONG = "Lnet/minecraft/util/Mth;square(J)J";

    public static final String NATURAL_SPAWNER_CREATE_STATE =
            "Lnet/minecraft/world/level/NaturalSpawner;createState(ILjava/lang/Iterable;"
                    + "Lnet/minecraft/world/level/NaturalSpawner$ChunkGetter;Lnet/minecraft/world/level/LocalMobCapCalculator;)"
                    + "Lnet/minecraft/world/level/NaturalSpawner$SpawnState;";

    public static final String PARROT = "net.minecraft.world.entity.animal.parrot.Parrot";

    public static final String PATHFINDER_MOB_HOME_CENTER =
            "Lnet/minecraft/world/entity/PathfinderMob;getHomePosition()Lnet/minecraft/core/BlockPos;";

    public static final String PATH_GET_TARGET =
            "Lnet/minecraft/world/level/pathfinder/Path;getTarget()Lnet/minecraft/core/BlockPos;";

    public static final String PHANTOM_MOVE_TARGET_POINT =
            "Lnet/minecraft/world/entity/monster/Phantom;moveTargetPoint:Lnet/minecraft/world/phys/Vec3;";

    public static final String PLACED_FEATURE_MODIFIER_LAMBDA = "lambda$placeWithContext$0";

    public static final String PLACED_FEATURE_MODIFIER_LAMBDA_INTERMEDIARY = "lambda$placeWithContext$0";

    public static final String PLACED_FEATURE_PLACE_LAMBDA = "lambda$placeWithContext$1";

    public static final String PLACED_FEATURE_PLACE_LAMBDA_INTERMEDIARY = "lambda$placeWithContext$1";

    public static final String PLAYER_DETECTOR_STATIC_LAMBDA = "lambda$static$1";

    public static final String PLAYER_DETECTOR_STATIC_SECOND_LAMBDA = "lambda$static$4";

    public static final String PLAYER_GET_EYE_POSITION =
            "Lnet/minecraft/world/entity/player/Player;getEyePosition()Lnet/minecraft/world/phys/Vec3;";

    public static final String POSITIONAL_RANDOM_FACTORY_AT =
            "Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;at(III)Lnet/minecraft/util/RandomSource;";

    public static final String PROJECTILE_UTIL_GET_MANY_ENTITY_HIT_RESULT =
            "getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;"
                    + "Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;Z)"
                    + "Ljava/util/Collection;";

    public static final String PROTO_CHUNK_MARK_POS_FOR_POST_PROCESSING = "markPosForPostprocessing";

    public static final String RANDOM_STATE_GET_OR_CREATE_RANDOM_FACTORY =
            "Lnet/minecraft/world/level/levelgen/RandomState;getOrCreateRandomFactory("
                    + "Lnet/minecraft/resources/Identifier;)"
                    + "Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;";

    public static final String RING_BELL_CREATE_LAMBDA = "lambda$create$2";

    public static final String SECTION_POS_OFFSET = "Lnet/minecraft/core/SectionPos;offset(JIII)J";

    public static final String SERIALIZABLE_CHUNK_DATA_UNPACK_STRUCTURE_REFERENCES =
            "Lnet/minecraft/world/level/chunk/storage/SerializableChunkData;unpackStructureReferences("
                    + "Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/ChunkPos;"
                    + "Lnet/minecraft/nbt/CompoundTag;)Ljava/util/Map;";

    public static final String SERVER_CHUNK_CACHE_TICK_CHUNKS = "tickChunks(Lnet/minecraft/util/profiling/ProfilerFiller;J)V";

    public static final String SERVER_GAME_PACKET_LISTENER_CLAMP_HORIZONTAL =
            "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;clampHorizontal(D)D";

    public static final String SERVER_GAME_PACKET_LISTENER_HANDLE_PLAYER_MOVE = "handleMovePlayer";

    public static final String SERVER_GAME_PACKET_LISTENER_SEND =
            "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V";

    public static final String SERVER_LEVEL_UNCACHED_BIOME = "getUncachedNoiseBiome";

    public static final String SERVER_PLAYER_GET_X = "Lnet/minecraft/server/level/ServerPlayer;getX()D";

    public static final String SERVER_PLAYER_GET_Z = "Lnet/minecraft/server/level/ServerPlayer;getZ()D";

    public static final String SET_CLOSEST_HOME_AS_WALK_TARGET_CREATE_LAMBDA = "lambda$create$2";

    public static final String SET_HIDDEN_STATE_CREATE_LAMBDA = "lambda$create$2";

    public static final String SET_WALK_TARGET_AWAY_FROM_CREATE_LAMBDA = "lambda$create$2";

    public static final String SIGN_BLOCK_ENTITY_FACING_SIDE = "isFacingFrontText";

    public static final String SOCIALIZE_AT_BELL_CREATE_LAMBDA = "lambda$create$2";

    public static final String SONIC_BOOM_TICK_LAMBDA = "lambda$tick$2";

    public static final String STATIC_CACHE_2D_CREATE =
            "Lnet/minecraft/util/StaticCache2D;create(IIILnet/minecraft/util/StaticCache2D$Initializer;)Lnet/minecraft/util/StaticCache2D;";

    public static final String STAY_CLOSE_TO_TARGET_CREATE_LAMBDA = "lambda$create$2";

    public static final String STREAM_FILTER =
            "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;";

    public static final String STREAM_MIN ="Ljava/util/stream/Stream;min(Ljava/util/Comparator;)Ljava/util/Optional;";

    public static final String STREAM_SORTED =
            "Ljava/util/stream/Stream;sorted(Ljava/util/Comparator;)Ljava/util/stream/Stream;";

    public static final String STROLL_AROUND_POI_CREATE_LAMBDA = "lambda$create$2";

    public static final String STROLL_TO_POI_CREATE_LAMBDA = "lambda$create$2";

    public static final String STRUCTURE_MANAGER_ADD_REFERENCE_FOR_STRUCTURE =
            "Lnet/minecraft/world/level/StructureManager;addReferenceForStructure(Lnet/minecraft/core/SectionPos;"
                    + "Lnet/minecraft/world/level/levelgen/structure/Structure;J"
                    + "Lnet/minecraft/world/level/chunk/StructureAccess;)V";

    public static final int STRUCTURE_MANAGER_ADD_REFERENCE_FOR_STRUCTURE_REFERENCE_INDEX = 2;

    public static final String TAG_VALUE_INPUT_CREATE =
            "Lnet/minecraft/world/level/storage/TagValueInput;create(Lnet/minecraft/util/ProblemReporter;"
                    + "Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/CompoundTag;)"
                    + "Lnet/minecraft/world/level/storage/ValueInput;";

    public static final String THROWN_TRIDENT = "net.minecraft.world.entity.projectile.arrow.ThrownTrident";

    public static final String TRANSPORT_ITEMS_TARGET_CENTER =
            "Lnet/minecraft/core/BlockPos;getCenter()Lnet/minecraft/world/phys/Vec3;";

    public static final String TURTLE = "net.minecraft.world.entity.animal.turtle.Turtle";

    public static final String TURTLE_HOME_POS_AT = "FIELD";

    public static final String TURTLE_HOME_POS =
            "Lnet/minecraft/world/entity/animal/turtle/Turtle;homePos:Lnet/minecraft/core/BlockPos;";

    public static final int TURTLE_HOME_POS_OPCODE = Opcodes.GETFIELD;

    public static final String TURTLE_TRAVEL = "travelInWater";

    public static final String USE_ITEM_PACKET_Y_ROT =
            "Lnet/minecraft/network/protocol/game/ServerboundUseItemPacket;getYRot()F";

    public static final String VALIDATE_NEARBY_POI_CREATE_LAMBDA = "lambda$create$2";

    public static final String VEC3_ADD =
            "Lnet/minecraft/world/phys/Vec3;add(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";

    public static final String VEC3_ADD_SCALARS =
            "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;";

    public static final String VEC3_AT_BOTTOM_CENTER_OF =
            "Lnet/minecraft/world/phys/Vec3;atBottomCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;";

    public static final String VEC3_AT_CENTER_OF =
            "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;";

    public static final String VEC3_CLOSER_THAN =
            "Lnet/minecraft/world/phys/Vec3;closerThan(Lnet/minecraft/core/Position;D)Z";

    public static final String VEC3_DISTANCE_TO =
            "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D";

    public static final String VEC3_DISTANCE_TO_SQR =
            "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D";

    public static final String VEC3_DISTANCE_TO_SQR_XYZ ="Lnet/minecraft/world/phys/Vec3;distanceToSqr(DDD)D";

    public static final String VEC3_NEW = "(DDD)Lnet/minecraft/world/phys/Vec3;";

    public static final String VEC3_SUBTRACT =
            "Lnet/minecraft/world/phys/Vec3;subtract(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";

    public static final String VEC3_VECTOR_TO =
            "Lnet/minecraft/world/phys/Vec3;vectorTo(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";

    public static final String WARDEN_SPAWN_TRACKER_GET_NEARBY_PLAYERS_LAMBDA = "lambda$getNearbyPlayers$0";

    public static final String WORLD_BORDER_GET_COLLISION_SHAPE =
            "Lnet/minecraft/world/level/border/WorldBorder;getCollisionShape()Lnet/minecraft/world/phys/shapes/VoxelShape;";

    public static final String WORLD_GEN_REGION_MARK_POS_FOR_POST_PROCESSING = "markPosForPostprocessing";

    public static final String WORLD_SPAWN_POS =
            "Lnet/minecraft/world/level/storage/LevelData$RespawnData;pos()Lnet/minecraft/core/BlockPos;";

    private InjectionTargets() {
    }
}
