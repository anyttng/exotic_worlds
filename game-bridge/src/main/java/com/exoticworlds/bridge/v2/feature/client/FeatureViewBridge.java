package com.exoticworlds.bridge.v2.feature.client;

import com.exoticworlds.api.v2.feature.OptionFeatureV2;
import com.exoticworlds.api.v2.feature.client.LineViewV2;
import com.exoticworlds.bridge.v2.feature.FeatureBridge;
import com.exoticworlds.bridge.v2.geometry.ShapeSpansAdapter;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.feature.client.FeatureViews;
import com.exoticworlds.shape.feature.client.LineView;

import net.minecraft.network.chat.Component;

public final class FeatureViewBridge {
    public static <T> void registerLine(OptionFeatureV2<T> feature, LineViewV2<T> line) {
        FeatureViews.register(FeatureBridge.optionOf(feature), toInternal(line));
    }

    public static <T> LineView<T> toInternal(LineViewV2<T> line) {
        return new LineView<>((value, spans) -> spans instanceof FlatShape flat
                ? line.line(value, ShapeSpansAdapter.loopSpans(flat))
                : Component.empty());
    }

    private FeatureViewBridge() {
    }
}
