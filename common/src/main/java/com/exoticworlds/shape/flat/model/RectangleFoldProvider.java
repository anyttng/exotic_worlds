package com.exoticworlds.shape.flat.model;

import com.exoticworlds.core.fold.UnwrappedFoldProvider;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.option.ShapeOptions;

public final class RectangleFoldProvider implements UnwrappedFoldProvider {
    @Override
    public WorldFold createUnwrappedFold() {
        return FlatShape.rectangle().createFold(ShapeOptions.DEFAULT);
    }
}
