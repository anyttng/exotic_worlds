# Listing Your Structures

Part of [Exotic Worlds from Another Mod](../modding.md).

On a toroidal world the player picks structures each dimension must have at least one of. Your structures are in that list already if a structure set with `minecraft:random_spread` placement holds them and the dimension has a biome for them. Without the file below they stand under your mod's name, titled by their ids, and grouped by structure set where a set holds several.

To set the names and the groups yourself, ship a data file in your jar or datapack.

`data/<your namespace>/exotic_worlds/structures/<mod id>.json`

The file is named after the mod whose structures it lists. For your own mod both parts are your mod id, as in `data/your_mod/exotic_worlds/structures/your_mod.json`.

```json
{
  "title": "Your Mod",
  "structures": [
    { "id": "your_mod:lighthouse", "title": "Lighthouse" }
  ],
  "groups": [
    {
      "title": { "translate": "structure_group.your_mod.castles", "fallback": "Castles" },
      "structures": [
        { "id": "your_mod:ruined_castle", "title": "Ruined Castle" },
        { "id": "your_mod:snowy_castle" }
      ]
    }
  ]
}
```

| Key | What it sets |
| --- | --- |
| `title` | The heading over all your structures. Left out, it is your mod's name. |
| `structures` | Structures that stand right under that heading, in this order. |
| `groups` | Groups below them, each with a `title` and its own `structures`. |
| `id` | The structure, as `/locate structure` spells it. The one required key of an entry. |
| `title` of an entry | The name in the list and in the chat message. Left out, it is made from the id. |

A title is plain text or a text component. Use `translate` with a key from your language file to have it translated, and add a `fallback` for a player without your mod.

- A structure the dimension has no biome for is left out of its list, so one file serves every dimension and game version.
- A group shows its heading only where the list holds two or more of its structures.

## Structures of another mod

A file may list another mod's structures. Put it under your own namespace and name it after that mod, as in `data/your_pack/exotic_worlds/structures/other_mod.json`. It adds to that mod's own file. Where both name a structure or a heading, the mod's own file is used. Groups with the same `title` become one.
