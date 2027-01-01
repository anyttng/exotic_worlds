package com.exoticworlds.compat.embersatlas;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.AxisCopies;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class WorldMapSeat {
    private @Nullable WorldFold fold;
    private @Nullable MapCopies copies;
    private WorldCopies.Copy home = WorldCopies.IDENTITY;

    public Seated hold(WorldFold fold, MapCopies copies, @Nullable Vec3 player, boolean isFollowing,
            WorldMapFrame view) {
        Vec3 camera = new Vec3(view.centerX(), 0.0, view.centerZ());
        WorldCopies.Copy nextHome = homeOf(fold, player);
        boolean isKept = fold == this.fold && copies == this.copies && !isFollowing;
        Vec3 seated = copies == MapCopies.SINGLE && isKept
                ? camera.add(nextHome.dx() - this.home.dx(), 0.0, nextHome.dz() - this.home.dz())
                : seat(fold, copies, player, camera);
        this.fold = fold;
        this.copies = copies;
        this.home = nextHome;
        double heldX = seated.x;
        double heldZ = seated.z;
        if (copies == MapCopies.SINGLE) {
            heldX = nextHome.dx() + AxisCopies.of(fold, Direction.Axis.X)
                    .clampView(seated.x - nextHome.dx(), view.halfWidth());
            heldZ = nextHome.dz() + AxisCopies.of(fold, Direction.Axis.Z)
                    .clampView(seated.z - nextHome.dz(), view.halfHeight());
        }

        return new Seated(heldX, heldZ, (int) Math.round(seated.x - camera.x), (int) Math.round(seated.z - camera.z));
    }

    public static Vec3 seat(WorldFold fold, MapCopies copies, @Nullable Vec3 player, Vec3 point) {
        if (copies == MapCopies.REPEATED && player != null) {
            return fold.nearestCopy(new Vec3(player.x, 0.0, player.z), point);
        }

        WorldCopies.Copy home = copies == MapCopies.SINGLE ? homeOf(fold, player) : WorldCopies.IDENTITY;
        return ClientFolds.fold(fold, point).add(home.dx(), 0.0, home.dz());
    }

    private static WorldCopies.Copy homeOf(WorldFold fold, @Nullable Vec3 player) {
        return player == null ? WorldCopies.IDENTITY : EmbersAtlasFold.copyAt(fold, player.x, player.z);
    }

    public record Seated(double x, double z, int lapX, int lapZ) {
    }
}
