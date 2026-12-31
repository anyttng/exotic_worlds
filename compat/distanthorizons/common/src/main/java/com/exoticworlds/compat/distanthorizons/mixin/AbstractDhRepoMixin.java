package com.exoticworlds.compat.distanthorizons.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.compat.distanthorizons.DhKeys;
import com.exoticworlds.compat.distanthorizons.DhLattice;
import com.exoticworlds.compat.distanthorizons.DhProbes;
import com.exoticworlds.compat.distanthorizons.DhRepoLevel;
import com.exoticworlds.compat.distanthorizons.DhShapes;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.seibel.distanthorizons.core.level.IDhLevel;
import com.seibel.distanthorizons.core.sql.dto.IBaseDTO;
import com.seibel.distanthorizons.core.sql.repo.AbstractDhRepo;

@Mixin(AbstractDhRepo.class)
public class AbstractDhRepoMixin implements DhRepoLevel {
    @Unique
    private @Nullable IDhLevel exotic_worlds$level;

    @Unique
    private @Nullable Boolean exotic_worlds$isShapePresent;

    @Override
    public void exotic_worlds$bindLevel(IDhLevel level) {
        this.exotic_worlds$level = level;
    }

    @Override
    public @Nullable DhLattice exotic_worlds$getLattice() {
        DhLattice lattice = DhShapes.of(this.exotic_worlds$level);
        boolean isPresent = lattice != null;
        if (this.exotic_worlds$isShapePresent == null || this.exotic_worlds$isShapePresent != isPresent) {
            this.exotic_worlds$isShapePresent = isPresent;
            DhProbes.repoShape(this, this.exotic_worlds$level, isPresent);
        }

        return lattice;
    }

    @WrapMethod(method = "getByKey(Ljava/lang/Object;)Lcom/seibel/distanthorizons/core/sql/dto/IBaseDTO;")
    private @Nullable IBaseDTO<?> exotic_worlds$answerTheAskedKey(Object key, Operation<@Nullable IBaseDTO<?>> original) {
        IBaseDTO<?> dto = original.call(key);
        if (dto != null && this.exotic_worlds$getLattice() != null) {
            DhKeys.reseat(dto, key);
        }

        return dto;
    }
}
