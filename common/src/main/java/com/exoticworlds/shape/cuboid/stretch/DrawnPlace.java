package com.exoticworlds.shape.cuboid.stretch;

import org.joml.Vector2d;
import org.joml.Vector2dc;

import net.minecraft.world.phys.Vec3;

public record DrawnPlace(Vector2dc ground, Vector2dc drawn, double rotation) {
    static final double FACING_BLOCKS = 1.0;
    private static final double FULL_TURN = 2.0 * Math.PI;
    private static final double QUARTER_TURN = Math.PI / 2.0;

    public static DrawnPlace of(CornerStretch stretch, Vector2dc towardPlayer, Vector2dc fromVertex,
            Vector2dc chunkCenter, CutSeat seat) {
        Vector2d seated = seat.apply(fromVertex);
        double centerAngle = CornerStretch.angleBetween(towardPlayer, seat.apply(chunkCenter));
        double angle = centerAngle + Math.IEEEremainder(
                CornerStretch.angleBetween(towardPlayer, seated) - centerAngle, FULL_TURN);
        double turn = stretch.rotationAt(angle);
        double facing = turn * CornerStretch.smoothed(fromVertex.length() / FACING_BLOCKS);
        return new DrawnPlace(fromVertex, CornerStretch.turned(seated, turn),
                facing + seat.quarterTurns() * QUARTER_TURN);
    }

    public DrawnPlace moved(Vector2dc groundOrigin, Vector2dc drawnOrigin) {
        return new DrawnPlace(this.ground.add(groundOrigin, new Vector2d()),
                this.drawn.add(drawnOrigin, new Vector2d()), this.rotation);
    }

    public Vec3 toPicture(Vec3 onGround) {
        Vector2d fromPlace = CornerStretch.turned(
                new Vector2d(onGround.x, onGround.z).sub(this.ground), this.rotation);
        return new Vec3(this.drawn.x() + fromPlace.x, onGround.y, this.drawn.y() + fromPlace.y);
    }

    public Vec3 toGround(Vec3 inPicture) {
        Vector2d fromPlace = CornerStretch.turned(
                new Vector2d(inPicture.x, inPicture.z).sub(this.drawn), -this.rotation);
        return new Vec3(this.ground.x() + fromPlace.x, inPicture.y, this.ground.y() + fromPlace.y);
    }
}
