# KasHub

<p align="center">
  <img src="src/main/resources/assets/kashub/banner.png" alt="KasHub Banner" width="800"/>
</p>

<p align="center">
  <strong>v1.0.1</strong> &nbsp;•&nbsp; <strong>Minecraft 1.21.1</strong> &nbsp;•&nbsp; <strong>Fabric &amp; NeoForge</strong>
</p>

<p align="center">
  <em>Automate Minecraft gameplay with an in-game VSCode-style IDE, Khinux terminal, and safe KHScript engine.</em>
</p>

<p align="center">
  <a href="docs/README.md">📚 Documentation</a> &nbsp;•&nbsp;
  <a href="docs/ru/README.md">🇷🇺 Русская документация</a> &nbsp;•&nbsp;
  <a href="https://modrinth.com/mod/kashub">🟢 Modrinth</a> &nbsp;•&nbsp;
  <a href="https://discord.gg/gFeWtpEKN9">💬 Discord</a>
</p>

---

**KasHub** turns repetitive Minecraft tasks into clean, reliable scripts — right inside the game. Press `K` to open a full VSCode-style code editor with syntax highlighting, auto-completion (`Ctrl+Space`), built-in interactive docs, and an integrated terminal — no external tools required.

---

## ✨ Key Features

- **🖥️ Built-In VSCode-Style IDE**
  - Scrollable multi-tab editor with 6 selectable themes (`Catppuccin Mocha`, `Tokyo Night`, `Dracula`, `One Dark Pro`, `Cyberpunk`, `Midnight Blue`), line numbers, undo/redo, and auto-completion (pops up while typing from 2 characters or after `.`, or manually with `Ctrl+Space`).
  - Dynamic **In-Game Documentation** panel generated from live game objects with one-click `COPY` snippets.
- **⚡ Modern KHScript Engine (V2)**
  - Familiar JavaScript/Lua-inspired syntax with `let`/`const`, `fn`, loops, `i++`, compound assignments, and live game events (`onEvent onTick`, `onDamage`, `onHeal`, `onDeath`, etc.).
  - Built-in **A\* Pathfinding** (`player.moveTo`), block/entity scanning (`scanner`), line-of-sight targeting (`vision`), and inventory automation (`inventory`).
- **🛡️ CrashGuard Safety**
  - Wrap risky loops in `crashguard(timeout=10000, minFps=25) { ... }` to automatically stop runaway scripts and protect your FPS.
- **🧠 Neuro-Implant & Peripheral Scanning**
  - Survival access gating via **Neuro-Implant** items: **Tier 1** (craftable) and **Tier 2** (crafting/using requires ComputerCraft: Tweaked), placed in a dedicated **Neural Slot** in the player inventory. Creative mode, OPs and the `CASUAL` access policy grant access without an implant.
  - With ComputerCraft: Tweaked installed and Tier 2 access, hold the **Deep Scan** key (default `Left Alt`, rebindable) while looking at a block to **Deep Scan** the targeted peripheral.
- **💻 Khinux Terminal & ComputerCraft Bridge**
  - Integrated shell (``Ctrl + ` `` or `Ctrl + \`) with Virtual File System (`~` scripts folder and `/mnt/cc/<id>/` for CC:Tweaked peripherals).
  - Connect to **ComputerCraft: Tweaked** computers via **Neural Link** to edit and run remote scripts directly from KasHub.
- **⚖️ Fair-Play & Server Control**
  - Designed for multiplayer: Survival/Casual/Creative access policies, sandbox limits, and optional **Paper/Spigot server plugin** (`kashub-server-plugin`) so server admins stay in full control.

---

## 📦 Requirements & Optional Integrations

### Required
- **Minecraft:** `1.21.1` (Java `21+`)
- **If using Fabric:** [Fabric Loader](https://fabricmc.net/) `0.16.0+` and [Fabric API](https://modrinth.com/mod/fabric-api) `0.100.0+`
- **If using NeoForge:** [NeoForge](https://neoforged.net/) `21.1.x+` and [Architectury API](https://modrinth.com/mod/architectury-api) `13.0.8+`

### Optional Integrations
- **Curios** — optional `neural` accessory slot (installs via right-click when Curios is loaded; the built-in Neural Slot always works without Curios).
- **ComputerCraft: Tweaked (CC:T)** — enables peripheral Deep Scan, `/mnt/cc/` mounting, the Tier 2 Neuro-Implant item, and remote Neural Link.
- **KasHub Server Plugin** (`kashub-server-plugin`) — optional Paper/Spigot plugin for server-authoritative permissions and command rules.
- **KasHub VS Code Extension** (`kashub-vscode`) — edit scripts in VS Code with IntelliSense and live DAP step-through debugging.

---

## 🚀 Quick Start

1. **Install the mod:** Drop the KasHub `.jar` (and required dependencies for Fabric or NeoForge) into your `mods` folder and launch Minecraft `1.21.1`.
2. **Unlock access:**
   - **Creative** (and OPs): scripting access is granted automatically.
   - **Survival**: craft a **Neuro-Implant (Tier 1)** and place it into the **Neural Slot** in your inventory (chip icon, next to the offhand slot) — or right-click to install into Curios when available. Setting `accessPolicy` to `CASUAL` grants Tier 2 access without hardware.
3. **Open the Editor:** Press `K` to launch the IDE.
4. **Create & Run your first script:** Click **New Script** (`Ctrl+N`), paste this code, and press `F5`:
   ```javascript
   let name = player.getName()
   let health = player.getHealth()
   let pos = player.getPos()

   System.print("Hello, " + name + "!")
   System.print("Health: " + health + " | Pos: " + pos.x + ", " + pos.y + ", " + pos.z)

   if (health < 10) {
       System.print("Low health! Be careful!")
   }
   ```

> [!TIP]
> `K`, `Z` and `Left Alt` can be rebound in **Options → Controls → Key Binds → Kashub**.

---

## 💡 Example Scripts

### Safe Ore Finder (with CrashGuard)
```javascript
crashguard(timeout=10000, minFps=25) {
    System.print("Scanning for diamonds...")
    let ores = scanner.blocks("diamond_ore", 32)

    if (ores.length > 0) {
        let nearest = ores[0]
        System.print("Found " + ores.length + " ore(s)! Nearest at " + nearest.x + ", " + nearest.y + ", " + nearest.z)
        player.moveTo(nearest.x, nearest.y, nearest.z)
    } else {
        System.print("No diamond ore nearby.")
    }
}
```

### Auto-Heal Monitor
```javascript
while (true) {
    let health = player.getHealth()

    if (health < 10 && inventory.has("golden_apple")) {
        System.print("Low health! Using golden apple...")
        inventory.use("golden_apple")
        System.wait(5000)
    }

    System.wait(500)
}
```

### Auto-Defense
```javascript
crashguard(minFps=30) {
    while (true) {
        let enemy = vision.nearest("hostile", 5, "head")

        if (enemy != null) {
            player.lookAt(enemy.pos.x, enemy.pos.y, enemy.pos.z)
            player.attack(enemy)
        }

        System.wait(150)
    }
}
```

### Event Hook (`onDamage`)
```javascript
onEvent onDamage {
    System.print("Took " + event_damage + " damage! Remaining HP: " + event_health)
}
```

---

## 🎹 Controls

| Key | Action |
|-----|--------|
| `K` | Open Script Editor |
| `Z` | Stop all running scripts |
| `Left Alt` | Deep Scan targeted peripheral (hold 1s; requires CC:T and Tier 2 access) |
| `Ctrl + Space` | Auto-complete (in editor; also pops up while typing) |
| ``Ctrl + ` `` / `Ctrl + \` | Toggle Console / Khinux Terminal (in editor) |
| `F5` | Run script (in editor) |
| `F9` | Toggle breakpoint at current line (in editor) |
| `F10` / `F7` / `Shift + F7` | Step over / Step into / Step out (while paused in debug) |

Debugging is also available from the VS Code extension over DAP (breakpoints, stepping, variable inspection).

---

## 📚 Documentation & Links

- **[Full Documentation Index (EN)](docs/README.md)**
- **[Документация на русском (RU)](docs/ru/README.md)**
- **[Installation Guide](docs/installation.md)** & **[Quick Start](docs/quick-start.md)**
- **[Neural Implant & Deep Scan](docs/neural-implant.md)** & **[CC:T Integration](docs/cct-integration.md)**
- **[Editor Guide](docs/editor-guide.md)** & **[KHScript Syntax](docs/khscript-syntax.md)**
- **[Khinux Terminal](docs/khinux-terminal.md)** & **[Pathfinding Guide](docs/pathfinding-guide.md)**
- **[Changelog](CHANGELOG.md)** & **[Roadmap](docs/concepts/ROADMAP_FUTURE.md)**

---

<details>
<summary><b>Quick Core Objects Reference</b></summary>

- **`System`** — `print(msg)`, `log(msg)`, `wait(ms)`, `time()`, `memory()`, `exit()` ([docs](docs/api/system-object.md))
- **`player`** — `getName()`, `getHealth()`, `getHunger()`, `getPos()`, `moveTo(x, y, z)`, `stopMove()`, `lookAt(x, y, z)`, `attack([entity])`, `jump()`, `sprint(bool)`, `input(action, type)` ([docs](docs/api/player-object.md))
- **`scanner`** — `blocks(id, radius)`, `entities(type, radius)`, `getBlock(x, y, z)`, `isSolid(x, y, z)`, `isAir(x, y, z)` ([docs](docs/api/scanner-object.md))
- **`vision`** — `getTarget()`, `getNearest(type, dist, part)`, `nearest(...)`, `isLookingAt(id, dist)`, `count(type, dist)`, `canSee(type, dist)` ([docs](docs/api/vision-object.md))
- **`inventory`** — `count(id)`, `has(id)`, `find(id)`, `use(id)`, `select(itemName)`, `equip(slot)`, `drop(slot, all)`, `getItems()`, `getEmptySlots()` ([docs](docs/api/inventory-object.md))
- **`world` / `game` / `Terminal` / `VFS` / `Math` / `tag`** — see [API Overview](docs/api-overview.md).

</details>

<details>
<summary><b>Developer Tools: VS Code Extension & Configuration</b></summary>

### VS Code Integration (`kashub-vscode`)
- **DAP Debugger**: Set breakpoints, inspect variables, and step through live scripts directly from VS Code.
- **IntelliSense & Live Console**: Syntax highlighting, completion, and streaming script logs.

### Configuration
Config file: `config/kashub/config.json`
```json
{
  "editorTheme": "dracula",
  "editorFontSize": 12,
  "accessPolicy": "SURVIVAL",
  "neuroImplantGating": true,
  "sandboxMode": true,
  "maxLoopIterations": 10000
}
```

</details>

---

## 🛠️ Community & Support

- **GitHub:** [KasperStudios/Kashub](https://github.com/KasperStudios/Kashub)
- **Modrinth:** [modrinth.com/mod/kashub](https://modrinth.com/mod/kashub)
- **Discord:** [Join KasHub Community](https://discord.gg/gFeWtpEKN9)
- **License:** [MIT](LICENSE)

<p align="center">Made with ❤️ by KasperStudios</p>
