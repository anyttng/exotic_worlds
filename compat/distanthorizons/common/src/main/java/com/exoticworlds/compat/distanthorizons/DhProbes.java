package com.exoticworlds.compat.distanthorizons;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.lod.AlignedPeriod;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.seibel.distanthorizons.core.level.IDhLevel;
import com.seibel.distanthorizons.core.pos.DhSectionPos;
import com.seibel.distanthorizons.core.pos.blockPos.DhBlockPos;

import net.minecraft.core.Direction;

public final class DhProbes {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NONE = "none";

    private static final Set<String> SEEN_KEY_PERIODS = ConcurrentHashMap.newKeySet();
    private static final Set<DhSeamSql.Site> SEEN_SEAM_SQL_SITES = ConcurrentHashMap.newKeySet();

    @SuppressWarnings("ImmutableEnumChecker")
    enum Key {
        SECTION("section"),
        CHUNK("chunk"),
        BEACON("beacon");

        private final String label;
        private final AtomicInteger lines = new AtomicInteger();
        private final LongAdder kept = new LongAdder();

        Key(String label) {
            this.label = label;
        }

        private boolean tryClaimFirstFold() {
            return this.lines.get() == 0 && this.lines.getAndIncrement() == 0;
        }
    }

    public static void keyPeriod(DhLattice lattice, byte leafDetailLevel) {
        PeriodicFold fold = lattice.fold();
        String widthX = widthValue(fold, Direction.Axis.X);
        String widthZ = widthValue(fold, Direction.Axis.Z);
        if (!SEEN_KEY_PERIODS.add(widthX + ":" + widthZ + ":" + lattice.skewBlocks())) {
            return;
        }

        AlignedPeriod period = DhFold.period(lattice, leafDetailLevel);
        LOGGER.info("[ew/dh-compat] key_period width_x_blocks={} period_x_blocks={} laps_x={}"
                + " width_z_blocks={} period_z_blocks={} laps_z={} skew_blocks={} shift_x_blocks={}",
                widthX, periodValue(fold, Direction.Axis.X, period.xBlocks()),
                lapsValue(fold, Direction.Axis.X, period),
                widthZ, periodValue(fold, Direction.Axis.Z, period.zBlocks()),
                lapsValue(fold, Direction.Axis.Z, period),
                lattice.skewBlocks(), period.xShiftBlocks());
    }

    static String widthValue(PeriodicFold fold, Direction.Axis axis) {
        return fold.isLooped(axis) ? String.valueOf(fold.getWidthBlocks(axis)) : NONE;
    }

    static String periodValue(PeriodicFold fold, Direction.Axis axis, long periodBlocks) {
        return fold.isLooped(axis) ? String.valueOf(periodBlocks) : NONE;
    }

    static String lapsValue(PeriodicFold fold, Direction.Axis axis, AlignedPeriod period) {
        return fold.isLooped(axis) ? String.valueOf(period.laps(fold, axis)) : NONE;
    }

    public static void repoShape(Object repo, @Nullable IDhLevel level, boolean isPresent) {
        LOGGER.info("[ew/dh-compat] repo_shape repo={} level={} fold={}",
                repo.getClass().getSimpleName(), levelName(level), isPresent ? "present" : "absent");
    }

    private static String levelName(@Nullable IDhLevel level) {
        return level == null ? NONE : level.getLevelWrapper().getDhIdentifier();
    }

    static void sectionKeyFolded(long raw, long folded) {
        if (Key.SECTION.tryClaimFirstFold()) {
            LOGGER.info(foldedKeyLine(Key.SECTION, DhSectionPos.toString(raw), DhSectionPos.toString(folded)));
        }
    }

    static void chunkKeyFolded(int rawX, int rawZ, int foldedX, int foldedZ) {
        if (Key.CHUNK.tryClaimFirstFold()) {
            LOGGER.info(foldedKeyLine(Key.CHUNK, chunkValue(rawX, rawZ), chunkValue(foldedX, foldedZ)));
        }
    }

    static void beaconKeyFolded(DhBlockPos raw, DhBlockPos folded) {
        if (Key.BEACON.tryClaimFirstFold()) {
            LOGGER.info(foldedKeyLine(Key.BEACON, beaconValue(raw), beaconValue(folded)));
        }
    }

    static void keyKept(Key key) {
        key.kept.increment();
    }

    static String foldedKeyLine(Key key, String raw, String folded) {
        return "[ew/dh-compat] folded_key key_type=" + key.label
                + " raw=" + raw + " folded=" + folded + " unchanged_keys=" + key.kept.sum();
    }

    static String chunkValue(int x, int z) {
        return x + "," + z;
    }

    static String beaconValue(DhBlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    static void seamSql(DhSeamSql.Site site, boolean isMatched) {
        if (SEEN_SEAM_SQL_SITES.add(site)) {
            LOGGER.info(seamSqlLine(site, isMatched));
        }
    }

    static String seamSqlLine(DhSeamSql.Site site, boolean isMatched) {
        return "[ew/dh-compat] seam_sql site=" + site.label + " matched=" + isMatched;
    }

    static int getFoldedKeyLines(Key key) {
        return key.lines.get();
    }

    static long getUnchangedKeys(Key key) {
        return key.kept.sum();
    }

    static void resetKeyGates() {
        for (Key key : Key.values()) {
            key.lines.set(0);
            key.kept.reset();
        }
    }

    private DhProbes() {
    }
}
