package com.exoticworlds.compat.journeymap;

import com.exoticworlds.core.fold.transform.FoldOrientation;

import journeymap.client.texture.ComparableNativeImage;

public final class ChunkImageTurn {
    private static final int CHUNK_PIXELS = 16;

    public static ComparableNativeImage toClient(ComparableNativeImage canonical, FoldOrientation toCanonical) {
        int[] seats = toCanonical.localIndexTable(CHUNK_PIXELS);
        ComparableNativeImage client = new ComparableNativeImage(canonical.format(), CHUNK_PIXELS, CHUNK_PIXELS);
        for (int cell = 0; cell < seats.length; cell++) {
            client.setPixel(pixelX(cell), pixelY(cell), canonical.getPixel(pixelX(seats[cell]), pixelY(seats[cell])));
        }

        client.setChanged(false);
        return client;
    }

    public static ComparableNativeImage toCanonical(ComparableNativeImage client, FoldOrientation toCanonical) {
        int[] seats = toCanonical.localIndexTable(CHUNK_PIXELS);
        ComparableNativeImage canonical = new ComparableNativeImage(client.format(), CHUNK_PIXELS, CHUNK_PIXELS);
        for (int cell = 0; cell < seats.length; cell++) {
            canonical.setPixel(pixelX(seats[cell]), pixelY(seats[cell]), client.getPixel(pixelX(cell), pixelY(cell)));
        }

        canonical.setChanged(client.isChanged());
        return canonical;
    }

    private static int pixelX(int cell) {
        return cell % CHUNK_PIXELS;
    }

    private static int pixelY(int cell) {
        return cell / CHUNK_PIXELS;
    }

    private ChunkImageTurn() {
    }
}
