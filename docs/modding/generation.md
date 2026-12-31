# Generating Terrain Outside the Chunk Map

Part of [Exotic Worlds from Another Mod](../modding.md).

A mod that computes terrain itself (an LOD generator sampling noise on its own worker threads, a preview, a pre-generator) sees an unbounded vanilla world on a toroidal level. The API has no call that makes such a sample match the world a player walks into. Where `WorldGeometriesV2.of(level)` is not empty, read the height and the biome from the level's generated chunks instead.

**Key by the folded position.** A column past the world's edge is a copy of one inside it. Store and look it up by `fold`, as [Which operation to reach for](../modding.md#which-operation-to-reach-for) describes.

**What the API does not cover.** Features, structures and End spikes a mod places with its own code miss what a toroidal level changes about them.
