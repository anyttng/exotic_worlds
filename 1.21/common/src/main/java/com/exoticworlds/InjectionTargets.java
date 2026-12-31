package com.exoticworlds;

public final class InjectionTargets {
    public static final String AABB_CLIP = "Lnet/minecraft/world/phys/AABB;clip(Lnet/minecraft/world/phys/Vec3;"
            + "Lnet/minecraft/world/phys/Vec3;)Ljava/util/Optional;";

    public static final String AABB_CONTAINS =
            "Lnet/minecraft/world/phys/AABB;contains(Lnet/minecraft/world/phys/Vec3;)Z";

    public static final String AABB_DISTANCE_TO_SQR =
            "Lnet/minecraft/world/phys/AABB;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D";

    public static final String AABB_GET_CENTER =
            "Lnet/minecraft/world/phys/AABB;getCenter()Lnet/minecraft/world/phys/Vec3;";

    public static final String AABB_INTERSECTS =
            "Lnet/minecraft/world/phys/AABB;intersects(Lnet/minecraft/world/phys/AABB;)Z";

    public static final String ACQUIRE_POI_CREATE_LAMBDA = "*";

    public static final String BEE = "net.minecraft.world.entity.animal.Bee";

    public static final String BIOME_GET_TEMPERATURE = "getTemperature(Lnet/minecraft/core/BlockPos;)F";

    public static final String BIOME_SOURCE_GET_NOISE_BIOME =
            "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;";

    public static final String BLOCK_ENTITY_HANDLE_UPDATE_TAG =
            "Lnet/minecraft/world/level/block/entity/BlockEntity;handleUpdateTag(Lnet/minecraft/nbt/CompoundTag;"
                    + "Lnet/minecraft/core/HolderLookup$Provider;)V";

    public static final String BLOCK_ENTITY_LOAD_WITH_COMPONENTS =
            "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents(Lnet/minecraft/nbt/CompoundTag;"
                    + "Lnet/minecraft/core/HolderLookup$Provider;)V";

    public static final String BLOCK_POS_AS_LONG = "Lnet/minecraft/core/BlockPos;asLong()J";

    public static final String BLOCK_POS_CLOSER_THAN =
            "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z";

    public static final String BLOCK_POS_CLOSER_TO_CENTER_THAN =
            "Lnet/minecraft/core/BlockPos;closerToCenterThan(Lnet/minecraft/core/Position;D)Z";

    public static final String BLOCK_POS_CONTAINING =
            "Lnet/minecraft/core/BlockPos;containing(Lnet/minecraft/core/Position;)Lnet/minecraft/core/BlockPos;";

    public static final String BLOCK_POS_DIST_MANHATTAN =
            "Lnet/minecraft/core/BlockPos;distManhattan(Lnet/minecraft/core/Vec3i;)I";

    public static final String BLOCK_POS_DIST_SQR =
            "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D";

    public static final String BLOCK_POS_DIST_TO_CENTER_SQR =
            "Lnet/minecraft/core/BlockPos;distToCenterSqr(Lnet/minecraft/core/Position;)D";

    public static final String BLOCK_POS_EQUALS = "Lnet/minecraft/core/BlockPos;equals(Ljava/lang/Object;)Z";

    public static final String BLOCK_POS_IMMUTABLE =
            "Lnet/minecraft/core/BlockPos;immutable()Lnet/minecraft/core/BlockPos;";

    public static final String BLOCK_POS_INIT = "Lnet/minecraft/core/BlockPos;<init>(III)V";

    public static final String BLOCK_POS_OFFSET =
            "Lnet/minecraft/core/BlockPos;offset(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;";

    public static final String BLOCK_POS_OFFSET_PACKED =
            "Lnet/minecraft/core/BlockPos;offset(JLnet/minecraft/core/Direction;)J";

    public static final String BLOCK_POS_RELATIVE =
            "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;";

    public static final String BLOCK_POS_RELATIVE_BY =
            "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;I)Lnet/minecraft/core/BlockPos;";

    public static final String BLOCK_POS_SUBTRACT =
            "Lnet/minecraft/core/BlockPos;subtract(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;";

    public static final String BLOCK_STATE_BASE_GET_COLLISION_SHAPE =
            "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;";

    public static final String BOAT_ITEM_USE =
            "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;";

    public static final String BOUNDING_BOX_IS_INSIDE =
            "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;isInside(Lnet/minecraft/core/Vec3i;)Z";

    public static final String CHUNK_ACCESS_MARK_POS_FOR_POST_PROCESSING =
            "Lnet/minecraft/world/level/chunk/ChunkAccess;markPosForPostprocessing(Lnet/minecraft/core/BlockPos;)V";

    public static final String CHUNK_POS_PACK = "Lnet/minecraft/world/level/ChunkPos;asLong(II)J";

    public static final String CHUNK_POS_OF_BLOCK_AT = "NEW";

    public static final String CHUNK_POS_OF_BLOCK =
            "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/ChunkPos;";

    public static final String CHUNK_POS_AS_LONG_BLOCK =
            "Lnet/minecraft/world/level/ChunkPos;asLong(Lnet/minecraft/core/BlockPos;)J";

    public static final String CHUNK_TRACKING_VIEW_OF = "Lnet/minecraft/server/level/ChunkTrackingView;of("
            + "Lnet/minecraft/world/level/ChunkPos;I)Lnet/minecraft/server/level/ChunkTrackingView;";

    public static final String COMPLETABLE_FUTURE_SUPPLY_ASYNC = "Ljava/util/concurrent/CompletableFuture;supplyAsync"
            + "(Ljava/util/function/Supplier;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;";

    public static final String CONSUMER_ACCEPT = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V";

    public static final String DAMAGE_SOURCE_GET_SOURCE_POSITION =
            "Lnet/minecraft/world/damagesource/DamageSource;getSourcePosition()Lnet/minecraft/world/phys/Vec3;";

    public static final String DENSITY_FUNCTION_COMPUTE =
            "Lnet/minecraft/world/level/levelgen/DensityFunction;compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D";

    public static final String DENSITY_FUNCTION_OVERRIDE_COMPUTE =
            "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D";

    public static final String DENSITY_FUNCTION_OVERRIDE_COMPUTE_INTERMEDIARY =
            "method_40464(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D";

    public static final String DISTANCE_PREDICATE_MATCHES =
            "Lnet/minecraft/advancements/critereon/DistancePredicate;matches(DDDDDD)Z";

    public static final String ENDERMAN = "net.minecraft.world.entity.monster.EnderMan";

    public static final String EVOKER_ATTACK_SPELL_GOAL =
            "net.minecraft.world.entity.monster.Evoker$EvokerAttackSpellGoal";

    public static final String EXPERIENCE_ORB_FOLLOW_PLAYER = "tick";

    public static final String FUNCTION_CONTEXT_BLOCK_X =
            "Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;blockX()I";

    public static final String FUNCTION_CONTEXT_BLOCK_Z =
            "Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;blockZ()I";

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

    public static final String GO_TO_TARGET_LOCATION_CREATE_LAMBDA = "*";

    public static final String GUI_GRAPHICS_BLIT =
            "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V";

    public static final String GUI_GRAPHICS_FILL = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V";

    public static final String INTERACT_WITH_DOOR_OTHER_MOBS_LAMBDA = "*";

    public static final String ITEM_ENTITY_POSITION =
            "Lnet/minecraft/world/entity/item/ItemEntity;position()Lnet/minecraft/world/phys/Vec3;";

    public static final String ITEM_STACK_GET =
            "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;";

    public static final String LAND_RANDOM_POS_GET_POS_AWAY =
            "getPosAway(Lnet/minecraft/world/entity/PathfinderMob;II"
                    + "Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";

    public static final String LEVEL_ENTITY_GETTER_GET =
            "Lnet/minecraft/world/level/entity/LevelEntityGetter;get(Lnet/minecraft/world/phys/AABB;Ljava/util/function/Consumer;)V";

    public static final String LEVEL_ENTITY_GETTER_GET_TYPED =
            "Lnet/minecraft/world/level/entity/LevelEntityGetter;get(Lnet/minecraft/world/level/entity/EntityTypeTest;"
                    + "Lnet/minecraft/world/phys/AABB;Lnet/minecraft/util/AbortableIterationConsumer;)V";

    public static final String LEVEL_CHUNK_GET_HEIGHT =
            "Lnet/minecraft/world/level/chunk/LevelChunk;"
                    + "getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I";

    public static final String LEVEL_GET_BLOCK_STATE =
            "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;";

    public static final String LIVING_ENTITY_GET_BOUNDING_BOX =
            "Lnet/minecraft/world/entity/LivingEntity;getBoundingBox()Lnet/minecraft/world/phys/AABB;";

    public static final String LIVING_ENTITY_GET_EYE_POSITION =
            "Lnet/minecraft/world/entity/LivingEntity;getEyePosition()Lnet/minecraft/world/phys/Vec3;";

    public static final String LIVING_ENTITY_GET_X = "Lnet/minecraft/world/entity/LivingEntity;getX()D";

    public static final String LIVING_ENTITY_GET_Z = "Lnet/minecraft/world/entity/LivingEntity;getZ()D";

    public static final String LIVING_ENTITY_POSITION =
            "Lnet/minecraft/world/entity/LivingEntity;position()Lnet/minecraft/world/phys/Vec3;";

    public static final String LLAMA = "net.minecraft.world.entity.animal.horse.Llama";

    public static final String LOCATE_HIDING_PLACE_CREATE_LAMBDA = "*";

    public static final String LOCATE_HIDING_PLACE_CREATE_SECOND_LAMBDA = "*";

    public static final String LOOK_CONTROL = "net.minecraft.world.entity.ai.control.LookControl";

    public static final String MACE_ITEM_KNOCKBACK_LAMBDA = "*";

    public static final String MAP_ITEM_SAVED_DATA_CENTER_X =
            "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;centerX:I";

    public static final String MAP_ITEM_SAVED_DATA_CENTER_Z =
            "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;centerZ:I";

    public static final String MAP_PUT = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";

    public static final String MOB_EFFECT_UTIL_ADD_EFFECT_TO_PLAYERS_AROUND_LAMBDA = "*";

    public static final String MOVE_THROUGH_VILLAGE_GOAL_CAN_USE_LAMBDA = "lambda$canUse$2";

    public static final String MOVE_THROUGH_VILLAGE_GOAL_CAN_USE_LAMBDA_INTERMEDIARY = "method_19053";

    public static final String MTH_ATAN2 = "Lnet/minecraft/util/Mth;atan2(DD)D";

    public static final String MTH_SQUARE_LONG = "Lnet/minecraft/util/Mth;square(J)J";

    public static final String NOISE_GET_VALUE = "getValue(DDD)D";

    public static final String PARROT = "net.minecraft.world.entity.animal.Parrot";

    public static final String PATHFINDER_MOB_HOME_CENTER =
            "Lnet/minecraft/world/entity/PathfinderMob;getRestrictCenter()Lnet/minecraft/core/BlockPos;";

    public static final String PATH_GET_TARGET =
            "Lnet/minecraft/world/level/pathfinder/Path;getTarget()Lnet/minecraft/core/BlockPos;";

    public static final String PHANTOM_MOVE_TARGET_POINT =
            "Lnet/minecraft/world/entity/monster/Phantom;moveTargetPoint:Lnet/minecraft/world/phys/Vec3;";

    public static final String PLACED_FEATURE_MODIFIER_LAMBDA = "lambda$placeWithContext$3";

    public static final String PLACED_FEATURE_MODIFIER_LAMBDA_INTERMEDIARY = "method_39649";

    public static final String PLACED_FEATURE_PLACE_LAMBDA = "lambda$placeWithContext$4";

    public static final String PLACED_FEATURE_PLACE_LAMBDA_INTERMEDIARY = "method_39646";

    public static final String PLAYER_DETECTOR_STATIC_LAMBDA = "*";

    public static final String PLAYER_DETECTOR_STATIC_SECOND_LAMBDA = "*";

    public static final String PLAYER_GET_EYE_POSITION =
            "Lnet/minecraft/world/entity/player/Player;getEyePosition()Lnet/minecraft/world/phys/Vec3;";

    public static final String PLAYER_GET_X = "Lnet/minecraft/world/entity/player/Player;getX()D";

    public static final String PLAYER_GET_Z = "Lnet/minecraft/world/entity/player/Player;getZ()D";

    public static final String PLAYER_POSITION =
            "Lnet/minecraft/world/entity/player/Player;position()Lnet/minecraft/world/phys/Vec3;";

    public static final String POSITIONAL_RANDOM_FACTORY_AT =
            "Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;at(III)Lnet/minecraft/util/RandomSource;";

    public static final String PROJECTILE_ON_HIT = "onHit(Lnet/minecraft/world/phys/HitResult;)V";

    public static final String RANDOM_STATE_GET_OR_CREATE_RANDOM_FACTORY =
            "Lnet/minecraft/world/level/levelgen/RandomState;getOrCreateRandomFactory("
                    + "Lnet/minecraft/resources/ResourceLocation;)"
                    + "Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;";

    public static final String RING_BELL_CREATE_LAMBDA = "*";

    public static final String SECTION_POS_OFFSET = "Lnet/minecraft/core/SectionPos;offset(JIII)J";

    public static final String SERVER_LEVEL_GET_PLAYERS =
            "Lnet/minecraft/server/level/ServerLevel;getPlayers(Ljava/util/function/Predicate;)Ljava/util/List;";

    public static final String SERVER_LEVEL_UNCACHED_BIOME = "getUncachedNoiseBiome";

    public static final String SERVER_PLAYER_GET_X = "Lnet/minecraft/server/level/ServerPlayer;getX()D";

    public static final String SERVER_PLAYER_GET_Z = "Lnet/minecraft/server/level/ServerPlayer;getZ()D";

    public static final String SERVER_PLAYER_POSITION =
            "Lnet/minecraft/server/level/ServerPlayer;position()Lnet/minecraft/world/phys/Vec3;";

    public static final String SET_CLOSEST_HOME_AS_WALK_TARGET_CREATE_LAMBDA = "*";

    public static final String SET_CONTAINS = "Ljava/util/Set;contains(Ljava/lang/Object;)Z";

    public static final String SET_HIDDEN_STATE_CREATE_LAMBDA = "*";

    public static final String SET_WALK_TARGET_AWAY_FROM_CREATE_LAMBDA = "*";

    public static final String SIGN_BLOCK_ENTITY_FACING_SIDE = "isFacingFrontText";

    public static final String SOCIALIZE_AT_BELL_CREATE_LAMBDA = "*";

    public static final String SONIC_BOOM_TICK_LAMBDA = "*";

    public static final String STATIC_CACHE_2D_CREATE =
            "Lnet/minecraft/util/StaticCache2D;create(IIILnet/minecraft/util/StaticCache2D$Initializer;)Lnet/minecraft/util/StaticCache2D;";

    public static final String STAY_CLOSE_TO_TARGET_CREATE_LAMBDA = "*";

    public static final String STREAM_FILTER =
            "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;";

    public static final String STREAM_MIN ="Ljava/util/stream/Stream;min(Ljava/util/Comparator;)Ljava/util/Optional;";

    public static final String STREAM_SORTED =
            "Ljava/util/stream/Stream;sorted(Ljava/util/Comparator;)Ljava/util/stream/Stream;";

    public static final String STROLL_AROUND_POI_CREATE_LAMBDA = "*";

    public static final String STROLL_TO_POI_CREATE_LAMBDA = "*";

    public static final String THROWN_TRIDENT = "net.minecraft.world.entity.projectile.ThrownTrident";

    public static final String TURTLE = "net.minecraft.world.entity.animal.Turtle";

    public static final String TURTLE_TRAVEL = "travel";

    public static final String VALIDATE_NEARBY_POI_CREATE_LAMBDA = "*";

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

    public static final String VEC3_DISTANCE_TO_SQR_XYZ = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(DDD)D";

    public static final String VEC3_NEW = "(DDD)Lnet/minecraft/world/phys/Vec3;";

    public static final String VEC3_SUBTRACT =
            "Lnet/minecraft/world/phys/Vec3;subtract(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";

    public static final String VEC3_VECTOR_TO =
            "Lnet/minecraft/world/phys/Vec3;vectorTo(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";

    public static final String VECTOR3D_DISTANCE = "Lorg/joml/Vector3d;distance(Lorg/joml/Vector3dc;)D";

    public static final String VECTOR3D_SUB = "Lorg/joml/Vector3d;sub(Lorg/joml/Vector3dc;)Lorg/joml/Vector3d;";

    public static final String VECTOR3D_SUB_INTO =
            "Lorg/joml/Vector3d;sub(Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;";

    public static final String WARDEN_SPAWN_TRACKER_GET_NEARBY_PLAYERS_LAMBDA = "*";

    public static final String WORLD_BORDER_GET_COLLISION_SHAPE =
            "Lnet/minecraft/world/level/border/WorldBorder;getCollisionShape()Lnet/minecraft/world/phys/shapes/VoxelShape;";

    public static final String WORLD_GEN_REGION_MARK_POS_FOR_POST_PROCESSING = "markPosForPostprocessing";

    public static final String WORLD_SPAWN_POS =
            "Lnet/minecraft/server/level/ServerLevel;getSharedSpawnPos()Lnet/minecraft/core/BlockPos;";

    private InjectionTargets() {
    }
}
