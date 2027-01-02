package com.exoticworlds.compat.sable;

import java.util.function.Predicate;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import com.exoticworlds.core.JomlVectors;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;

import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.FreeConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.GenericConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.RotaryConstraintConfiguration;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class SableStaticAnchor {
    private static final Quaterniondc IDENTITY = new Quaterniond();

    private final WorldFold fold;
    private final Predicate<Vector3dc> plots;
    private final PhysicsPipelineBody body;
    private final boolean isFirst;
    private final PhysicsConstraintConfiguration<?> configuration;
    private final Vector3d position = new Vector3d();
    private final Quaterniond orientation = new Quaterniond();
    private final Vector3d bodyAnchor = new Vector3d();

    public SableStaticAnchor(WorldFold fold, Predicate<Vector3dc> plots, PhysicsPipelineBody body, boolean isFirst,
            PhysicsConstraintConfiguration<?> configuration) {
        this.fold = fold;
        this.plots = plots;
        this.body = body;
        this.isFirst = isFirst;
        this.configuration = configuration;
        SableConstraintJoin.Anchors anchors = SableConstraintJoin.anchorsOf(configuration);
        this.position.set(isFirst ? anchors.first() : anchors.second());
        this.bodyAnchor.set(isFirst ? anchors.second() : anchors.first());
        this.orientation.set(orientationOf(configuration, isFirst));
    }

    public static Predicate<Vector3dc> plotsOf(ServerLevel level) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        return container == null ? position -> true : container::inBounds;
    }

    static Vector3dc seat(WorldFold fold, Predicate<Vector3dc> plots, PhysicsPipelineBody body, Vector3dc bodyAnchor,
            Vector3dc raw) {
        if (body.isRemoved()) {
            return raw;
        }

        return SeamFrame.unbound(() -> {
            Vec3 held = SableBodyPose.anchorInWorld(body, bodyAnchor);
            return held == null ? raw : moved(plots, fold.nearestCopyTransformation(held, JomlVectors.read(raw)), raw);
        });
    }

    public Vector3dc place(boolean isFirstFrame, Vector3dc anchor, Quaterniondc orientation) {
        if (isFirstFrame != this.isFirst) {
            this.bodyAnchor.set(anchor);
            return anchor;
        }

        Vector3dc seated = seat(this.fold, this.plots, this.body, this.bodyAnchor, anchor);
        this.position.set(seated);
        this.orientation.set(orientation);
        return seated;
    }

    public boolean tryFollow(DeckTransformation lap) {
        if (this.plots.test(this.position)) {
            return false;
        }

        Vector3dc carried = moved(this.plots, lap, this.position);
        if (carried == this.position) {
            return false;
        }

        this.position.set(carried);
        return true;
    }

    private static Vector3dc moved(Predicate<Vector3dc> plots, DeckTransformation lap, Vector3dc raw) {
        if (lap.isIdentity()) {
            return raw;
        }

        SableRigidShift.requireTranslation(lap);
        Vector3d moved = JomlVectors.write(lap.apply(JomlVectors.read(raw)), new Vector3d());
        return plots.test(moved) ? raw : moved;
    }

    private static Quaterniondc orientationOf(PhysicsConstraintConfiguration<?> configuration, boolean isFirst) {
        return switch (configuration) {
            case FixedConstraintConfiguration config -> isFirst ? config.orientation() : IDENTITY;
            case FreeConstraintConfiguration config -> isFirst ? config.orientation() : IDENTITY;
            case GenericConstraintConfiguration config -> isFirst ? config.orientation1() : config.orientation2();
            case RotaryConstraintConfiguration ignored -> IDENTITY;
        };
    }

    public boolean isRotary() {
        return this.configuration instanceof RotaryConstraintConfiguration;
    }

    public PhysicsConstraintConfiguration<?> getSeatedConfiguration() {
        return SableConstraintJoin.withAnchor(this.configuration, this.isFirst, new Vector3d(this.position));
    }

    public PhysicsPipelineBody getBody() {
        return this.body;
    }

    public boolean isFirst() {
        return this.isFirst;
    }

    public Vector3dc getPosition() {
        return this.position;
    }

    public Quaterniondc getOrientation() {
        return this.orientation;
    }

    WorldFold getFold() {
        return this.fold;
    }

    Vector3dc getBodyAnchor() {
        return this.bodyAnchor;
    }
}
