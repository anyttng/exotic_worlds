package com.exoticworlds.shape.cuboid.seam;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPassages;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidEdge;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFold;

public record EdgePassages(List<EdgePassage> edges) implements SeamPassages {
    private static final String LIST_SEPARATOR = ",";

    public static EdgePassages of(CuboidFold fold) {
        CuboidAtlas atlas = fold.getAtlas();
        List<EdgePassage> edges = new ArrayList<>();
        for (CuboidEdge edge : atlas.edges()) {
            if (!edge.transform().isIdentity()) {
                edges.add(new EdgePassage(fold, atlas, edge, faceOf(atlas, edge.first())));
            }
        }

        return new EdgePassages(List.copyOf(edges));
    }

    private static CuboidFace faceOf(CuboidAtlas atlas, CuboidFace.Side side) {
        for (CuboidFace face : atlas.faces()) {
            if (face.side() == side) {
                return face;
            }
        }

        throw new IllegalArgumentException("The atlas has no " + side + " face");
    }

    @Override
    public List<SeamPassage> getAll() {
        return List.copyOf(this.edges);
    }

    @Override
    public String describe() {
        return "edges=" + this.edges.size();
    }

    @Override
    public String describeBroken(List<SeamPassage> broken) {
        String names = broken.stream()
                .filter(EdgePassage.class::isInstance)
                .map(EdgePassage.class::cast)
                .map(EdgePassage::getFaceNames)
                .distinct()
                .collect(Collectors.joining(LIST_SEPARATOR));
        return describe() + " broken_edges=" + names;
    }
}
