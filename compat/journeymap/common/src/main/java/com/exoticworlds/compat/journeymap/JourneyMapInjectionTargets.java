package com.exoticworlds.compat.journeymap;

public final class JourneyMapInjectionTargets {
    public static final String REGION_COORD_GET_X_OFFSET = "Ljourneymap/client/model/region/RegionCoord;getXOffset(I)I";
    public static final String REGION_COORD_GET_Z_OFFSET = "Ljourneymap/client/model/region/RegionCoord;getZOffset(I)I";
    public static final String REGION_COORD_FROM_CHUNK_POS = "Ljourneymap/client/model/region/RegionCoord;fromChunkPos"
            + "(Ljava/io/File;Ljourneymap/client/model/map/MapType;II)Ljourneymap/client/model/region/RegionCoord;";

    private JourneyMapInjectionTargets() {
    }
}
