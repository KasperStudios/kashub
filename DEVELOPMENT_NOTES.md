# Kashub DevNotes

> IMPORTANT: This file contains critical project rules, implementation context, and constraints for the author and AI assistants.
> Treat this file as the operational contract of the project.
> If something is unclear, prefer existing code/project patterns over invention.

---

## 0. DevNotes Writing Rules

**DevNotes is an internal operational document, not a marketing page.
Do not add hype, “wow-effect”, promotional language, or exaggerated claims.
Write only what is useful for implementation, review, maintenance, and AI execution.**

This file is operational, not promotional. No marketing language, hype, or “wow-effect” wording. Do not beautify the project or exaggerate maturity/stability. Prefer precise facts over impressive wording.

If a sentence does not change how the project is implemented, reviewed, or maintained — it does not belong in this file.

## 1. Project Overview

### What this project is
Kashub is a scriptable automation and modding framework for Minecraft, designed to provide advanced debugging, profiling, and event-based scripting capabilities within the game.

### Core goal
To create a robust, extensible environment for Minecraft modding and automation that is accessible to a global audience through English-first interfaces.

### Success criteria
- Functional command system with English help text.
- Stable event system for script triggers.
- Reliable cross-platform execution (Windows/Linux).
- High performance with minimal impact on game TPS.

### Project type
- [ ] Web app
- [ ] Website / landing
- [ ] Desktop app
- [ ] Library / framework
- [ ] Bot / automation
- [x] Game / mod
- [ ] API / backend
- [ ] Other: 

---

## 2. Current Status

### Status summary
Current release: v1.0.1 — hotfix (2026-12-19) on top of v1.0.0-FSR (2026-11-22).

### Implemented
- [x] **Stabilized Core Engine (v1.0.0-FSR)**.
- [x] Unified Value system with prototype method support.
- [x] Event system for game events (mixin-based).
- [x] Debug system (breakpoints, profiler).
- [x] Fabric mixins for core game hooks (1.21.1).
- [x] Scripting engine core (KHScript) with recursion protection.
- [x] REST API & DTOs for external integration.

### In progress
- [x] **Core Milestone: Mojang Mappings & Multiloader Baseline** (Fabric + NeoForge compile) ✅
- [x] **FSR Milestone: ComputerCraft Bridge & VFS Integration** ✅
- [x] **FSR Milestone: Access Policy Manager & Sandbox Hardening** ✅
- [x] Stabilizing KHGui integrations (NeoForge parity achieved). ✅

### Removed from v1.0.0-FSR scope
- ~~W2PObject (macro recording/playback)~~ → Deferred to v1.1+
- ~~AutoCraftService~~ → Deferred to v1.1+
- ~~BugReporter~~ → Removed (dead code)
- ~~Package System (import/export, kashub.json, kh install)~~ → Deferred to v1.1+

### Research & Proposals (Not yet canonical)
- [ ] **Dynamic Documentation** (Under discussion) - Advanced implant functionality.

### Fixed (v1.0.0-FSR / KHGui 1.0.11)
- [x] **Tab bar geometry rewritten into one source of truth** — new `KHGui/common/.../core/TabBarLayout.java` computes every tab rect (label ellipsis, close glyph, close hitbox, gap, min/max width) once. `renderTabs`, `mouseClicked`, `mouseScrolled` and `clampTabScroll` in **both** `fabric` and `neoforge` `CodeEditorScreen` now consume `tabRects()` instead of each recomputing `textWidth + tabPadding + 20` locally — that drift was why the `x` slid onto the filename from the 5th tab onward.
- [x] **Tab strip now scrolls instead of overlapping the toolbar** — `getTabStripWidth()` reserves real toolbar space (`editorArea.w - 10 - 4 - buttons*26`), overflow shrinks tabs to `MIN_TAB_WIDTH` and then scrolls horizontally (`TabBarLayout.maxScroll` + wheel over the strip), with a thin accent scrollbar drawn only while overflowing. Strip is scissored so tabs can never paint over the toolbar.
- [x] **Close `x` click no longer switches tabs instead of closing** — hit-testing uses `TabRect.isCloseHit()` (16px hitbox around the 12px glyph). Previously the click fell through to `handleTabSwitch` because the painted and the tested coordinates disagreed.
- [x] **Phantom dirty flag removed (root cause of `• ` prefixes)** — `KashubEditorContext.getContent()` used to return `"\n"` for an empty file while the buffer held `""`, so the very first `updateContent()` marked fresh files dirty. It now returns the stored string verbatim, and `openFile`/`restoreSession` no longer fabricate a newline either.
- [x] **Buffer written into the correct tab on switch/close** — `handleTabSwitch` and `closeTabAt` persist `document.getText()` into `lastTabIndex` (the tab the buffer belongs to), not into the tab being switched to; a refused close (`dirtyFiles` guard) leaves the buffer untouched and no longer corrupts `activeTabIndex`.
- [x] **Content bleeding between tabs fixed** — every path that changes the active tab (`tick` change detection, explorer click, tab switch, close) funnels through one `syncFromContext()` that re-reads content, `lastTabIndex`, `lastFile`, `lastContent` and re-clamps scroll, so a stale index can no longer overwrite a sibling tab's text.
- [x] **`activeTabIndex` keeps the same file selected after close** — closing a tab left of the active one decrements the index instead of silently jumping to a different file.

### Fixed (v1.0.1 / KHGui 1.0.12)
- [x] **Built-in Neural Slot implemented** — `PlayerImplantMixin` implements `IImplantData` + `IImplantInventoryAccess` and persists the implant stack/tier in player NBT (`KashubImplantItem`, `KashubImplantTier`); `InventoryMenuMixin` adds `ImplantSlot` at (77, 44); `ImplantInventory` updates tier, triggers `InjectionService` and sends `ImplantSyncPayload`. `InjectionService.tick(server)` syncs tier on join/change; `handleImplantSync` also sets the client player's tier. Removing the implant resets tier to 0.
- [x] **Rebindable Deep Scan key** — `KashubClient` now reads the registered `scanPeripheralKey` handle (`isPressed()`) instead of hard-coded `GLFW_KEY_LEFT_ALT`.
- [x] **Autocomplete as-you-type** — KHGui 1.0.12 (rebuilt from the `trigger completion as you type and after a dot` commit) opens completion from 2 typed chars or after `.`; `Ctrl+Space` still works.
- [x] **Editor debug keys + breakpoints** — KHGui `IEditorContext` gained `toggleBreakpoint/debugStepOver/debugStepInto/debugStepOut`; `CodeEditorScreen` handles F9/F10/F11/Shift+F11; `KashubEditorContext` wires them to `DebugManager` and exposes `getBreakpoints()`.
- [x] **Ctrl+backslash console alias** — KHGui toggles the console on Ctrl+grave or Ctrl+backslash.
- [x] **Themes applied to editor** — `KhGuiThemeBridge` registers KasHub's 6 `EditorTheme` palettes into KHGui `ThemeManager` and applies the selected theme from Settings (initial + on cycle).

### Known Issues & Bugs
<!-- Testing Phase: UI/GUI reviewed by Kasper; Core Scripting & Terminal dispatched to Crow5431 for stress-testing -->
- **VFS / File Menu Integration**:
  - Top "File" menu disconnected from VFS: Menu actions ("Open...", "Save As...", "Save") currently operate strictly on legacy scripts folder via `ScriptManager.getUserScripts()` / `ScriptManager.saveScript()` instead of navigating and interacting with the Virtual File System (VFS / CC mounted mounts `/mnt/cc/`). "Open..." only lists `.kh` files in user scripts, making it redundant with the sidebar tree and useless for real file system browsing.
- **Task Manager & Process Lifecycle**:
  - Stopped processes retention & ticking uptime: Task Manager retains all terminated/stopped scripts (`State.STOPPED`, `State.FINISHED`, `State.ERROR`) indefinitely in the active list as if it were a persistent historical log, rather than managing currently active/running scripts.
  - Frozen uptime calculation bug: In `Task.java`, `getUptime()` simply computes `System.currentTimeMillis() - startTime` unconditionally without checking if the task is stopped/finished, causing the timer to keep counting up forever even after process termination.
  - Autorun tab UI/UX & layout overlap: The dual-column layout ("Autorun" vs "Available") with middle transfer buttons (`->` / `<-`) has overlapping controls (buttons collide with columns, text gets severely truncated). Redesign needed: replace dual-list transfer with a clean single-view list of configured autorun scripts with per-row action buttons (Run/Remove/Toggle) and an explicit "+ Add Script" action opening a modal/file picker or checkbox list of available scripts.

- ~~**Documentation UI (DocsDialog)**~~ — Resolved: `DocsDialog` has COPY hotspots (`copyHotspots` + `CopyFlash`) for per-method and per-section snippets; they copy to the clipboard.

- ~~**Autocomplete & Code Completion**~~ — Resolved in v1.0.1 / KHGui 1.0.12: completion pops up while typing (2+ identifier chars or after `.`), `Ctrl+Space` remains manual trigger.

- **Pathfinding / Movement**:
  - Creative Mode Navigation & Flight Fallback Strategy:
    - **Current issue**: Pathfinding eagerly activates flight mode and 3D direct flight jumps even during trivial ground traversal, causing unwanted flight triggers, hovering a millimeter off the ground, hanging on block edges, or wall clipping.
    - **Proposed / agreed architecture**: Ground walking/jumping must ALWAYS be the primary pathfinding mode (even in Creative mode). 3D Flight pathfinding should ONLY be activated as a fallback: if and only if standard ground/jump A* fails to find a valid route to the target, and the player has flight ability (Creative / MayFly), it falls back to full 3D aerial pathfinding.
    - **Heel Catching / Hanging on Block Edge**: Even when flight engages, as soon as `dy` drops slightly (`dy <= 0.2` or `Math.abs(dy) <= 0.5`), `KHClientWrapper.setKeyState("jump", false)` cuts vertical thrust prematurely before clearing the block's collision box. Vertical clearance margin required.
    - **Erratic Jitter / Oscillation during Vertical Flight (Ascent & Descent)**: When gaining altitude or descending in flight, the bot twitches back and forth horizontally ("летает туда сюда") instead of ascending or descending vertically in place.
      - **Root cause**: `distSq` calculation at line 311 checks 3D distance (`distSq = dx*dx + dy*dy + dz*dz`). Even when horizontal offset (`dx*dx + dz*dz`) is negligible, huge vertical `|dy|` (both during ascent with `jump` and descent with `sneak`) keeps `distSq > 0.1` true, forcing `setKeyState("forward", true)`. The bot flies forward while trying to climb or dive, overshoots the waypoint horizontally, spins yaw 180°, flies back, causing infinite horizontal zig-zagging instead of pure vertical movement. Horizontal distance must be decoupled: only press "forward" if `(dx*dx + dz*dz) > threshold`.
    - **Flight Waypoint Overshoot / Missed Checkpoint Oscillation**:
      - **Symptom**: In flight, the player moves much faster than walking speed (creative fly inertia), frequently overshooting waypoints on the first pass because the per-tick position jumps past the tight acceptance radius (`wDistSq < 0.64` and `|wdy| < 1.5`).
      - **Behavior**: The waypoint is not registered on the initial fly-by, so the bot turns around, flies back, and usually catches/clears the checkpoint on the second attempt after losing speed on the turn (1-2 overshoot oscillations per fast waypoint).
      - **Root cause clue**: `PathfindingService.java:264-278` waypoint advancement only checks a point-in-radius snapshot per tick rather than ray/segment projection or segment closest point. High flight velocity causes it to overshoot the bubble on pass 1, requiring an unnecessary turn-back before proceeding.
  - Creative mode pathfinding clipping through walls:
    - **Symptom**: In Creative mode, pathfinding generates trajectories directly cutting through walls, solid blocks, and obstacles.
    - **Root cause**: `PathfindingService.java:474-492` implements "Creative Flight movement" with a 3D sphere jump (`r = 4`) checked only by `hasLineOfSight`. In `hasLineOfSight(world, from, to)`, raycast points only check a single point coordinate along the vector without player hitbox clearance (no height check `check.above()` for the 1.8m player body, and float-to-int conversion skips corner blocks), causing the A* graph to connect nodes straight through walls and corners as if the player had noclip (spectator).

### Planned / TODO
- [ ] **File Explorer Drag & Drop**: Drag & drop support in sidebar file tree for moving files between directories / folders in VFS.
- [x] **Neuro-Implant** (Phase 1) — completed in v1.0.1: built-in Neural Slot in `InventoryMenu` + `ImplantSlot`, `IImplantData`/`IImplantInventoryAccess` on `Player` via mixin, NBT persistence, server→client tier sync, Curios reflection install kept as optional path. Trinkets remains unwired; Curios/Trinkets slot tags stay load-conditioned on `computercraft`.
- [ ] **Advanced Interaction Reach** - Hand-reach based detection (max 10-15 blocks).
- [ ] **ComputerCraft Integrated Documentation** - KHScript tutorials inside CC terminal.
- [ ] Marketplace & Community features (v1.1.0).
- [x] Full stable release (v1.0.0-FSR). ✅

### Not in scope right now
- Major UI overhauls not related to core functionality.
- Support for Minecraft versions older than 1.21.1.
- Skill trees/RPG mechanics for KasHub (planned for later versions).

---

## 3. Tech Stack

### Core stack
- Runtime: Minecraft 1.21.1 (Fabric)
- Language(s): Java 21
- Framework(s): Fabric API, NeoForge API, Architectury API, KHGui, KHWrapper
- Build tools: Gradle
- Storage / DB: Local files (VFS) / Configs
- External services: REST API support

### Versions
- Minecraft: 1.21.1
- Fabric Loader: >=0.16.0 declared in `fabric.mod.json` (build uses `loader_version=0.16.10`). NOTE: an earlier revision of this file stated >=0.18.4 for KHGui/Architectury compatibility — reconcile with a real launch test before raising the dependency.
- Architectury API: 13.0.8+
- Java: 21

### Versioning Scheme (v1.1+)
- **`vX.Y.Z-N`** — build N of version X.Y.Z, released as GitHub **pre-release** (e.g. `v1.1.0-1`, `v1.1.0-2`)
- **`vX.Y.Z`** — final release without build number, published to all distribution channels
- Commits are frequent and incremental (no single mega-commit). Successful builds are tagged and pre-released.
- v1.0.0-FSR is a special case: first stable release, no build numbers applied retroactively.
- Hotfix releases use **`vX.Y.Z`** (final format, no build number), e.g. `v1.0.1` (hotfix on top of v1.0.0-FSR).

---

## 4. Architecture Notes

### High-level architecture
Fabric mod with a custom internal engine for commands, events, and scripting. Uses Mixins for deep integration with Minecraft internals.

### Main modules / layers
1. `core/` - Engine core (Parser, Registry, Context, Value).
2. `core/commands/` - Script command implementations.
3. `core/objects/` - Script-exposed OO wrappers (Player, System, etc.).
4. `api/` - REST API and data transfer objects.
5. `mixin/` - Fabric mixins for bytecode manipulation.
6. `debug/` - Debugger and profiler logic.

### Platform Abstraction Layer (KHWrapper / KHGui)

Kashub core **MUST NOT** depend directly on Fabric, NeoForge or any loader‑specific APIs.

All platform‑specific code is isolated behind `KHWrapper` and UI is isolated behind `KHGui`. Architectury's `ExpectPlatform` implementations must reside in platform-specific subpackages (e.g., `.neoforge` or `.fabric`) for correct runtime discovery.

#### Platform boundaries

- Core code (`kasperstudios.kashub.core`, `debug`, `services`):
  - NO direct imports of `net.fabricmc.*`, `net.neoforge.*` or other loader‑specific classes.
  - All platform operations (paths, lifecycle, input, networking, commands) go through `KHWrapper`.

- Platform adapters:
  - `khwrapper` provides `IPlatformWrapper` interface plus concrete implementations per loader.
  - Fabric and NeoForge specific bootstraps live **outside** `kashub` core module.

#### KHWrapper responsibilities (stable contract)

`IPlatformWrapper` is the only allowed entry point for:

1. Loader & lifecycle:
   - `onModInit(Runnable callback)`
   - `onClientInit(Runnable callback)`
   - `onClientTick(Runnable callback)`
   - `onClientStopping(Runnable callback)`

2. Paths & filesystem:
   - `Path getConfigDir()`
   - `Path getGameDir()`
   - `Path getModsDir()`
   - `Collection<ModInfo> getAllMods()`
   - `boolean isModLoaded(String modId)`

3. Input / keybindings:
   - Keybinding registration via wrapper (no direct `KeyBindingHelper` / `KeyMapping` in core).
   - Key state checks via wrapper (no direct GLFW / InputUtil calls).

4. Networking:
   - Packet registration, send/receive and client join events through wrapper abstraction only.
   - `playBidirectional` is the standard for high-performance cross-platform packet handling.
   - No direct `ClientPlayNetworking` / `PayloadTypeRegistry` / NeoForge equivalents in core.

5. Commands / client commands:
   - Client command registration via wrapper‑level abstraction (no direct Brigadier / Fabric client command APIs in core).

#### KHGui responsibilities

- All editor/UI code must go through `KHGui` abstractions.
- Core logic must not depend on concrete rendering or widget implementations.
- Any GUI behaviour that requires platform APIs must be implemented inside KHGui, not inside Kashub.

#### Platform review rule

Any new usage of loader APIs (`Fabric`, `NeoForge`, `MinecraftClient` client hooks) MUST be checked:
- if it belongs to core logic → it must be moved behind `KHWrapper` or `KHGui`.
- direct imports are allowed only in platform bootstrap or adapter modules.

### Access Philosophy & ComputerCraft Integration
The access model is based on three main modes:
- **Survival**: Gated by **Neuro-Implant** (required to see the UI). Interaction radius is based on player's effective hand reach (`min(reach, 10-15 blocks)`).
- **Casual**: Configurable toggle to skip progression gates (immediate UI access, hand reach radius).
- **Creative**: Remote access to all computers in loaded chunks via a dropdown selection list.

#### ComputerCraft Bridge
- **KHinux Integration**: CC File System is mounted to `/mnt/cc/<id>/`.
- **Dual Runtime**: CC capabilities exposed to both Lua and KHScript.
- **Connection UX**: Contextual "Connect/Exit" button instead of magic overlays.
- **Built-in Docs**: Integrated documentation for KHScript inside the CC environment.

### Dependency direction
```txt
[core/commands] -> [core]
[core/objects] -> [core]
[core] -> [util/VirtualFileSystem]
[Mixin] -> [core/Minecraft internals]
```

### Important boundaries
- `ScriptLogger` must be used for ALL user-facing messages.
- Async operations must be confined to managed thread pools (executor in `TerminalManager`).
- Value objects must be immutable or handle mutability explicitly (List/Map).

---

## 5. Project Structure

```txt
kashub/
├── src/main/java/kasperstudios/kashub/
│   ├── core/                  # Core Engine
│   │   ├── commands/          # Script commands (if, while, let...)
│   │   ├── objects/           # Script API objects (Player, System...)
│   │   ├── Parser.java        # Expression & Script parser
│   │   ├── Registry.java      # Command registry
│   │   └── Value.java         # Unified type system
│   ├── debug/                 # Debug system (profiler, breakpoints)
│   ├── api/                   # REST API & DTOs
│   ├── mixin/                 # Fabric mixins
│   ├── util/                  # Utilities (VFS, Logger)
│   └── services/              # High-level services (Pathfinding, Integration)
├── docs/                      # User documentation (English)
└── config/kashub/             # Config files
```

### Structure rules
- New script commands must be registered in `Registry.java`.
- API objects should inherit from `Value` and implement `getMember`.

---

## 6. Language & Text Rules

### User-facing language
- **ALL user-facing text MUST be in ENGLISH.**

---

## 7. Code Rules

### General style
- Follow the `Command` interface for interpreter extensions.
- Add null checks for `MinecraftClient.getInstance().player`.

### Logging
- In KHScript: `print` (System.print) for chat, `log` (System.log) for console only.

### Async / threading / concurrency
- Use `CompletableFuture.runAsync()` ONLY with the mod's specific executor or `client.execute()` for main thread tasks.

---

## 8. Critical Rules

1. **Language:** All user-facing text must be English.
2. **Registry:** Use `Registry.java` for script commands.
3. **Files:** Do not create any new `.md` files; only edit existing ones.

---

## 9. AI Assistant Context (Local Repositories)

These paths describe the **local layout on the author’s machine** and are provided
for AI assistants as context only. They MUST NOT be used as hardcoded paths in code
or build scripts.

### 9.1 Related local projects

The following directories contain adjacent projects used by Kashub:

- `C:\Users\kasperenok\Desktop\projects\experiments\khwrapper`
  - Local working copy of **KHWrapper** (platform abstraction / loader bridge).
  - Used as the source for the `khwrapper` library consumed by Kashub.

- `C:\Users\kasperenok\Desktop\projects\KHGui`
  - Local working copy of **KHGui** (UI abstraction and editor components).
  - Used as the source for the `khgui` library consumed by Kashub.

### 9.2 Rules for AI assistants

- These paths are **hints only** for reading/editing code during local sessions.
- Do NOT:
  - hardcode these paths into Java code, configs, or Gradle scripts;
  - assume they exist on other machines or CI.
- When referring to KHWrapper or KHGui in code:
  - use Gradle dependencies and module names,
  - treat the local folders as implementation detail, not part of the public contract.

---

## 10. Live In-Game Testing Pipeline (UnAI Integration)

> **Scope & Availability:** UnAI is an author-local testing harness (configured on the author's workstation at `~/.unai` or cloned from the author's GitHub). It is **optional** and **not** a hard dependency for CI or third-party builds. If `~/.unai` or the `unai` MCP server is absent, CI and external contributors fall back to the standard `./gradlew test` suite and manual verification.

To test features that cannot be verified by headless unit tests (GUI, pathfinding, movement, live network packet events, client crashes), use the local **UnAI** Minecraft automation platform when available.

### 10.1 UnAI Environment & Architecture
- **UnAI Root:** `~/.unai/minecraft/`
  - Config: `config.toml` (launcher daemon listening on port `25585`).
  - Instances: `~/.unai/minecraft/instances/` (e.g. `kvr-test-1.21.1` — Fabric 1.21.1 instance configured for Kashub testing).
  - Server: `~/.unai/minecraft/server-1.21.1/` (Paper/Fabric test server).
- **UnAI MCP Tools (`unai` server):**
  - Instance control: `minecraft.instances.launch`, `minecraft.instances.stop`, `minecraft.instances.status`.
  - In-game interaction: `minecraft.status`, `minecraft.actions.chat`, `minecraft.actions.move`, `minecraft.actions.look`, `minecraft.actions.use`, `minecraft.actions.inventory`.
- **Kashub In-Game API:**
  - HTTP Server: `http://localhost:25566`
    - `POST /api/run` — execute script code in-game.
    - `POST /api/validate` — syntax and command validation.
    - `GET /api/tasks` — live running task list and states.
    - `GET /api/status` — game engine and player state.
  - WebSocket Server: `ws://localhost:25567` (log streaming, DAP debug events, peripheral scans).

### 10.2 Live Testing Rules for AI Assistants
1. **Deploy Fresh Build:**
   Before running in-game tests, build the mod (`./gradlew build`) and copy `build/libs/kashub-1.0.1.jar` into the test instance `mods/` directory (`~/.unai/minecraft/instances/kvr-test-1.21.1/mods/`).
2. **Launch & Verify Port Binding:**
   - Launch instance via UnAI tool `minecraft.instances.launch(instance="kvr-test-1.21.1")` or daemon API.
   - Wait until instance status indicates ready and verify port 25566 responds (`curl http://localhost:25566/api/status`).
   - If port 25566 is occupied by an orphaned process, do not launch a second client; stop the existing instance first.
3. **Execute & Assert:**
   - Execute test KHScript scripts via `/api/run` or chat commands.
   - Assert expected output by reading instance logs (`~/.unai/minecraft/instances/kvr-test-1.21.1/logs/latest.log` or MCP tool `get_logs`).
4. **Clean Teardown:**
   - Always stop the test client when testing concludes (`minecraft.instances.stop`) to release API ports 25566/25567 and prevent resource leaks.

---

## 23. Stable Runtime Surface (v1.0.0-FSR)

The following API surface is considered stable and normalized as of Phase 0.5 stabilization.

### Core Commands
- `let`, `var` : Declaration. Supports `let x = 5` or `let x`.
- `if [condition] { block }` : Conditional block. Parentheses are optional.
- `while [condition] { block }` : Loop. Parentheses are optional. Safe against infinite spinning (Thread interrupt check).
- `for (init; cond; update) { block }` / `for item of list { block }` : Parentheses are optional for the `of` form.
- `fn name(args) { block }` : Function declaration.
- `assignment` : Supports deep updates: `obj.prop = value`.

> Flow headers accept both `while (i < 3) {` and `while i < 3 {`. A `{`-line that matches no
> command now raises `Unknown block command` instead of silently dropping the block, and the
> command regexes use a negative lookahead so identifiers (`whilex`, `iffy`, `format`) do not match.

### Script Storage Rules
- Script names arrive from editor tabs as VFS paths (`~/name.kh`). `ScriptManager` strips the
  `~/`/`~` prefix before resolving and rejects names that escape `SCRIPTS_DIR` via `..`.
- Never pass a `~`-prefixed path straight into `Path.resolve`: it creates a literal `~` directory
  that the script list does not show.

### Integration Gates
- ComputerCraft-dependent features must check `KHWrapper.get().isModLoaded("computercraft")` on
  **both** sides. The client key gate alone is not enough: the server handler answered
  "Not a CC:T Peripheral" for ordinary blocks in packs without CC.

### Verified Global Objects
- **System** : `print`, `log`, `wait(ms)`, `time()`, `exit()`, `openFile(path)`, `memory()`, `gc()`, `console(cmd)`.
- **player** : `getPos()`, `getHealth()`, `getHunger()`, `getName()`, `moveTo(x,y,z)`, `input(action, type)`, `attack(entity?)`, `breakBlock()`, `placeBlock(name)`, `sprint(bool)`, `lookAt(x,y,z)`, `chat(msg)`.
- **VFS** : `read(path)`, `write(path, data)`, `list(path)`, `exists(path)`, `delete(path)`, `mkdir(path)`.

### Variable Scoping
- Variables starting with `$` are redirected to the `Environment` singleton (read-only for scripts unless set via specific commands).
- Local variables (let/var) take precedence over parent scope.

### Dynamic Documentation (Not yet canonical)
- **Proposed**: Advanced Neuro-Implant feature to display block methods and code examples in real-time.
- **Toggle**: Keybind-based overlay to prevent UI clutter.

---

**Last Updated:** 2026-12-19
**Project Status:** v1.0.1 released (Fabric + NeoForge 1.21.1; KHGui 1.0.12)
**DevNotes Version:** v1.0.1
