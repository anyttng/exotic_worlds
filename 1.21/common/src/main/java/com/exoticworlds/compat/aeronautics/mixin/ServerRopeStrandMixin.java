package com.exoticworlds.compat.aeronautics.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.compat.sable.SableRope;
import com.exoticworlds.compat.sable.SableRopeEnd;

import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachment;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachmentPoint;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;

@Mixin(value = ServerRopeStrand.class, remap = false)
public abstract class ServerRopeStrandMixin implements SableRope {
    @Shadow
    public abstract @Nullable RopeAttachment getAttachment(RopeAttachmentPoint point);

    @Override
    public @Nullable SableRopeEnd exotic_worlds$getRopeEnd(RopeHandle.AttachmentPoint point) {
        RopeAttachment attachment = getAttachment(point == RopeHandle.AttachmentPoint.END
                ? RopeAttachmentPoint.END : RopeAttachmentPoint.START);
        return attachment == null ? null : new SableRopeEnd(attachment.subLevelID(), attachment.blockAttachment());
    }
}
