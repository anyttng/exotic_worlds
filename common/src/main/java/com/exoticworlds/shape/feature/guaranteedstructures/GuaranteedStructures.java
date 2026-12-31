package com.exoticworlds.shape.feature.guaranteedstructures;

import java.util.List;

import com.exoticworlds.core.feature.StructureStartsFeature;
import com.exoticworlds.core.gen.AddedStart;
import com.exoticworlds.core.gen.StructureStartSet;
import com.exoticworlds.core.option.ShapeOption;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.feature.OptionFeature;
import com.mojang.serialization.Codec;

public final class GuaranteedStructures extends OptionFeature<ChosenStructures> implements StructureStartsFeature {
    public static final String KEY = "guaranteed_structures";
    public static final String CAPTION_KEY = "gui.exotic_worlds.world_shape_settings.guaranteed_structures";

    private static final String FORMER_KEY = "guaranteed_nether_complexes";
    private static final Codec<ChosenStructures> FORMER_CODEC = Codec.BOOL.xmap(
            isOn -> isOn ? ChosenStructures.FORTRESS_AND_BASTION : ChosenStructures.NONE,
            chosen -> !chosen.keys().isEmpty());

    private static final int POSITION = 2;

    public static final GuaranteedStructures FEATURE = new GuaranteedStructures();

    private GuaranteedStructures() {
        super(new ShapeOption<>(KEY, POSITION, ChosenStructures.CODEC, ChosenStructures.NONE,
                new ShapeOption.Former<>(FORMER_KEY, FORMER_CODEC)), CAPTION_KEY, List.of());
    }

    @Override
    public boolean isOn(ShapeOptions options) {
        return !options.get(getOption()).keys().isEmpty();
    }

    @Override
    public List<AddedStart> startsIn(StructureStartSet set) {
        return GuaranteedStarts.starts(set, set.getOptions().get(getOption()));
    }
}
