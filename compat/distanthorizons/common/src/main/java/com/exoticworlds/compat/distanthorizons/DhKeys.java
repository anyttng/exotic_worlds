package com.exoticworlds.compat.distanthorizons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.world.ChunkPositions;
import com.seibel.distanthorizons.core.pos.DhChunkPos;
import com.seibel.distanthorizons.core.pos.DhSectionPos;
import com.seibel.distanthorizons.core.pos.blockPos.DhBlockPos;
import com.seibel.distanthorizons.core.sql.dto.BeaconBeamDTO;
import com.seibel.distanthorizons.core.sql.dto.ChunkHashDTO;
import com.seibel.distanthorizons.core.sql.dto.FullDataSourceV2DTO;
import com.seibel.distanthorizons.core.sql.dto.IBaseDTO;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;

public final class DhKeys {
    public static final byte LEAF = DhSectionPos.SECTION_MINIMUM_DETAIL_LEVEL;

    public static long foldSection(@Nullable DhLattice lattice, long pos) {
        if (lattice == null) {
            return pos;
        }

        byte detail = DhSectionPos.getDetailLevel(pos);
        int rawX = DhSectionPos.getX(pos);
        int rawZ = DhSectionPos.getZ(pos);
        int x = DhFold.foldSectionX(lattice, detail, rawX, rawZ);
        int z = DhFold.foldSectionZ(lattice, detail, rawZ);
        if (x == rawX && z == rawZ) {
            DhProbes.keyKept(DhProbes.Key.SECTION);
            return pos;
        }

        long folded = DhSectionPos.encode(detail, x, z);
        DhProbes.sectionKeyFolded(pos, folded);
        return folded;
    }

    public static DhChunkPos foldChunk(@Nullable DhLattice lattice, DhChunkPos pos) {
        return foldChunk(lattice, pos, pos.getX(), pos.getZ(), DhChunkPos::new);
    }

    public static <V> Map<DhChunkPos, V> foldChunkKeys(@Nullable DhLattice lattice, Map<DhChunkPos, V> byChunk) {
        if (lattice == null) {
            return byChunk;
        }

        Map<DhChunkPos, V> folded = new HashMap<>(byChunk.size());
        boolean isMoved = false;
        for (Map.Entry<DhChunkPos, V> entry : byChunk.entrySet()) {
            DhChunkPos pos = foldChunk(lattice, entry.getKey());
            isMoved |= pos != entry.getKey();
            folded.put(pos, entry.getValue());
        }

        return isMoved ? folded : byChunk;
    }

    public static ChunkPos foldChunk(@Nullable DhLattice lattice, ChunkPos pos) {
        return foldChunk(lattice, pos, ChunkPositions.getX(pos), ChunkPositions.getZ(pos), ChunkPos::new);
    }

    private static <P> P foldChunk(@Nullable DhLattice lattice, P pos, int rawX, int rawZ, ChunkFactory<P> factory) {
        if (lattice == null) {
            return pos;
        }

        int x = DhFold.foldChunkX(lattice, LEAF, rawX, rawZ);
        int z = DhFold.foldChunkZ(lattice, LEAF, rawZ);
        if (x == rawX && z == rawZ) {
            DhProbes.keyKept(DhProbes.Key.CHUNK);
            return pos;
        }

        DhProbes.chunkKeyFolded(rawX, rawZ, x, z);
        return factory.at(x, z);
    }

    public static DhBlockPos foldBlock(@Nullable DhLattice lattice, DhBlockPos pos) {
        if (lattice == null) {
            return pos;
        }

        BlockPos raw = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
        BlockPos block = lattice.fold().fold(raw);
        if (block == raw) {
            DhProbes.keyKept(DhProbes.Key.BEACON);
            return pos;
        }

        DhBlockPos folded = new DhBlockPos(block.getX(), block.getY(), block.getZ());
        DhProbes.beaconKeyFolded(pos, folded);
        return folded;
    }

    public static boolean isContainingACopy(DhLattice lattice, long sectionPos, long copyPos) {
        return DhFold.isContainingACopy(lattice, DhSectionPos.getDetailLevel(sectionPos), DhSectionPos.getX(sectionPos),
                DhSectionPos.getZ(sectionPos), DhSectionPos.getDetailLevel(copyPos), DhSectionPos.getX(copyPos),
                DhSectionPos.getZ(copyPos));
    }

    public static long nearestSection(@Nullable DhLattice lattice, int refBlockX, int refBlockZ, long pos) {
        if (lattice == null) {
            return pos;
        }

        byte detail = DhSectionPos.getDetailLevel(pos);
        int rawX = DhSectionPos.getX(pos);
        int rawZ = DhSectionPos.getZ(pos);
        DhFold.Section nearest = DhFold.nearestSection(lattice, snapLevel(lattice), detail, refBlockX, refBlockZ,
                rawX, rawZ);
        if (nearest.x() == rawX && nearest.z() == rawZ) {
            return pos;
        }

        return DhSectionPos.encode(detail, nearest.x(), nearest.z());
    }

    public static boolean isNearestCopy(@Nullable DhLattice lattice, int refBlockX, int refBlockZ, long pos) {
        if (lattice == null) {
            return true;
        }

        byte snap = snapLevel(lattice);
        byte detail = DhSectionPos.getDetailLevel(pos);
        return DhFold.isNearestSection(lattice, Direction.Axis.X, snap, detail, refBlockX, DhSectionPos.getX(pos))
                && DhFold.isNearestSection(lattice, Direction.Axis.Z, snap, detail, refBlockZ, DhSectionPos.getZ(pos));
    }

    public static boolean isNearestBeam(DhLattice lattice, int refBlockX, int refBlockZ, DhBlockPos beam) {
        int widthBlocks = DhFold.sectionWidthBlocks(LEAF);
        long leaf = DhSectionPos.encode(LEAF, Math.floorDiv(beam.getX(), widthBlocks), Math.floorDiv(beam.getZ(), widthBlocks));
        return isNearestCopy(lattice, refBlockX, refBlockZ, leaf);
    }

    public static void keepNearestBeams(@Nullable DhLattice lattice, int refBlockX, int refBlockZ,
            @Nullable List<BeaconBeamDTO> beams) {
        if (lattice != null && beams != null) {
            beams.removeIf(beam -> !isNearestBeam(lattice, refBlockX, refBlockZ, beam.blockPos));
        }
    }

    public static boolean isSectionDrawn(@Nullable DhLattice lattice, int refBlockX, int refBlockZ, long pos) {
        if (lattice == null) {
            return true;
        }

        return isComplete(lattice, pos) && isNearestCopy(lattice, refBlockX, refBlockZ, pos);
    }

    public static byte completeDetail(@Nullable DhLattice lattice, long pos, byte expected) {
        if (lattice == null) {
            return expected;
        }

        byte detail = DhSectionPos.getDetailLevel(pos);
        if (!isComplete(lattice, pos)) {
            return atMost(expected, (byte) (detail - 1 - LEAF));
        }

        if (!isComplete(lattice, DhSectionPos.getParentPos(pos))) {
            return atMost(expected, (byte) (detail + 1 - LEAF));
        }

        return expected;
    }

    private static boolean isComplete(DhLattice lattice, long pos) {
        return DhFold.isCompleteSection(lattice, LEAF, DhSectionPos.getDetailLevel(pos), DhSectionPos.getX(pos),
                DhSectionPos.getZ(pos));
    }

    public static byte straddlerDetail(@Nullable DhLattice lattice, int refBlockX, int refBlockZ, long pos,
            byte expected) {
        if (lattice == null) {
            return expected;
        }

        if (isStraddlingNearestCopy(lattice, refBlockX, refBlockZ, pos)) {
            return atMost(expected, (byte) (snapLevel(lattice) - LEAF));
        }

        if (isStraddlingNearestCopy(lattice, refBlockX, refBlockZ, DhSectionPos.getParentPos(pos))) {
            return atMost(expected, (byte) (DhSectionPos.getDetailLevel(pos) + 1 - LEAF));
        }

        return expected;
    }

    private static byte atMost(byte expected, byte cap) {
        return expected <= cap ? expected : cap;
    }

    public static List<WorldCopies.Piece> beamPieces(DhLattice lattice, int minX, int maxX, int minZ, int maxZ) {
        List<WorldCopies.Piece> pieces = new ArrayList<>();
        for (WorldCopies.Piece piece : WorldCopies.pieces(lattice.fold(), minX, minZ, maxX + 1, maxZ + 1)) {
            pieces.add(new WorldCopies.Piece(piece.copy(), piece.minX(), piece.minZ(), piece.maxX() - 1,
                    piece.maxZ() - 1));
        }

        return pieces;
    }

    public static boolean isStraddlingNearestCopy(DhLattice lattice, int refBlockX, int refBlockZ, long pos) {
        byte snap = snapLevel(lattice);
        byte detail = DhSectionPos.getDetailLevel(pos);
        int x = DhSectionPos.getX(pos);
        int z = DhSectionPos.getZ(pos);
        return DhFold.isOverlappingNearestWindow(lattice, Direction.Axis.X, snap, detail, refBlockX, x)
                && DhFold.isOverlappingNearestWindow(lattice, Direction.Axis.Z, snap, detail, refBlockZ, z)
                && !isNearestCopy(lattice, refBlockX, refBlockZ, pos);
    }

    public static byte snapLevel(DhLattice lattice) {
        return DhFold.snapDetailLevel(lattice, LEAF);
    }

    public static Object foldKey(@Nullable DhLattice lattice, Object key) {
        if (key instanceof Long pos) {
            return foldSection(lattice, pos);
        } else if (key instanceof DhChunkPos pos) {
            return foldChunk(lattice, pos);
        } else if (key instanceof DhBlockPos pos) {
            return foldBlock(lattice, pos);
        }

        return key;
    }

    public static Object seatFolded(@Nullable DhLattice lattice, IBaseDTO<?> dto) {
        Object raw = dto.getKey();
        reseat(dto, foldKey(lattice, raw));
        return raw;
    }

    public static void reseat(IBaseDTO<?> dto, Object key) {
        if (dto instanceof FullDataSourceV2DTO section && key instanceof Long pos) {
            section.pos = pos;
        } else if (dto instanceof ChunkHashDTO chunk && key instanceof DhChunkPos pos) {
            chunk.pos = pos;
        } else if (dto instanceof BeaconBeamDTO beam && key instanceof DhBlockPos pos) {
            beam.blockPos = pos;
        }
    }

    private interface ChunkFactory<P> {
        P at(int x, int z);
    }

    private DhKeys() {
    }
}
