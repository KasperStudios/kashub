# 📡 Scanner Object

The `scanner` object allows for bulk detection of blocks and entities in a radius around the player. It is powered by the **Neural Implant**.

## Methods

### `scanner.blocks(id, [radius])`
Searches for blocks whose ID contains `id` within the specified radius (default 32; `*` matches all blocks).
- **Parameters:** `id` (string), `radius` (number)
- **Returns:** List of block data objects `{id, x, y, z, dist}`, sorted by distance.

### `scanner.entities(id, [radius])`
Searches for entities matching the ID within the specified radius (default 32; supports `*`, `living`, `monsters`, `players` or an entity ID).
- **Parameters:** `id` (string), `radius` (number)
- **Returns:** List of entity data objects `{type, id, x, y, z, health?}`.

### `scanner.getBlock(x, y, z)`
Returns the block ID string at the given coordinates.

### `scanner.isSolid(x, y, z)`
Returns `true` if the block at the given coordinates is solid.

### `scanner.isAir(x, y, z)`
Returns `true` if the block at the given coordinates is air.

---

## Example: Diamond Hunter
```javascript
let ores = scanner.blocks("diamond_ore", 16);
if (ores.length() > 0) {
    System.print("Found " + ores.length() + " diamond ores nearby!");
    player.moveTo(ores.get(0).x, ores.get(0).y, ores.get(0).z);
}
```
