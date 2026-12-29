# 👤 Player Object

The `player` object provides methods for controlling the local player, querying their state, and performing actions like movement and interaction.

## Methods

### `player.getPos()`
Returns the player's current world position (aliases: `getX()`, `getY()`, `getZ()`).
- **Returns:** `{x: number, y: number, z: number}`

### `player.getName()`
Returns the player's username.
- **Returns:** `string`

### `player.getHealth()`
Returns the player's current health (0–20).
- **Returns:** `number`

### `player.getHunger()`
Returns the player's current hunger level (0–20).
- **Returns:** `number`

### `player.jump()`
Makes the player perform a single jump.
- **Returns:** `null`

### `player.moveTo(x, y, z)`
Starts the A* pathfinding engine to navigate to the specified coordinates.
- **Parameters:** `x, y, z` (numbers)
- **Returns:** `true` if pathfinding started successfully.

### `player.stopMove()`
Stops any active pathfinding task immediately.
- **Returns:** `null`

### `player.lookAt(x, y, z)`
Rotates the player's head to look directly at the target coordinates.
- **Parameters:** `x, y, z` (numbers)
- **Returns:** `null`

### `player.attack([entity])`
Attacks the specified entity or the entity currently in the player's crosshairs.
- **Parameters:** `entity` (optional object)
- **Returns:** `null`

### `player.interact()`
Simulates a right-click interaction with the block or entity in the player's crosshairs.
- **Returns:** `null`

### `player.getYaw()`
Returns the player's current horizontal rotation.
- **Returns:** `number`

### `player.getPitch()`
Returns the player's current vertical rotation.
- **Returns:** `number`

### `player.sprint(state)`
Toggles sprinting.
- **Parameters:** `state` (boolean)
- **Returns:** `null`

### `player.input(action, type)`
Simulates a movement/input action.
- **Parameters:** `action` — `forward`/`w`, `back`/`s`, `left`/`a`, `right`/`d`, `jump`/`space`, `sneak`/`shift`, `sprint`, `attack`/`leftclick`, `use`/`rightclick`; `type` — `press` or `tap`
- **Returns:** `boolean`

### `player.breakBlock()`
Breaks the block currently at the player's crosshair.
- **Returns:** `boolean`

### `player.placeBlock(name)`
Places the specified block from the hotbar at the current target.
- **Returns:** `boolean`

---

## Example: Combat & Movement
```javascript
let enemy = vision.nearest("zombie", 10);
if (enemy != null) {
    player.lookAt(enemy.pos.x, enemy.pos.y, enemy.pos.z);
    player.attack(enemy);
} else {
    player.moveTo(0, 64, 0); // Return to base
}
```
