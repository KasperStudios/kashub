# Editor Guide

Guide to the built-in Kashub code editor in v1.0.1.

## Opening the Editor

Press `K` (default keybind) to open the editor. You can rebind `K` (and `Z`) in **Options → Controls → Key Binds → Kashub**.

## Editor Layout

- **Script browser / file panel (left)** — lists scripts and VFS files; click to open.
- **Code editor (center)** — multi-tab editing with syntax highlighting, line numbers, undo/redo.
- **Console / Terminal (bottom)** — script output and the Khinux Terminal. Toggle with ``Ctrl + ` `` or `Ctrl + \`.

## Shortcuts (in-editor)

| Shortcut | Action |
|----------|--------|
| `Ctrl+N` | New script |
| `Ctrl+S` | Save script |
| `Ctrl+Z` / `Ctrl+Y` | Undo / Redo |
| `Ctrl+X` / `Ctrl+C` / `Ctrl+V` | Cut / Copy / Paste |
| `Ctrl+A` | Select all |
| `Ctrl+D` | Duplicate line |
| `Ctrl+Shift+K` | Delete line |
| `Ctrl+Space` | Trigger auto-completion |
| ``Ctrl + ` `` / `Ctrl + \` | Toggle console / Khinux Terminal |
| `F5` | Run script |
| `F9` | Toggle breakpoint at cursor line |
| `F10` / `F11` / `Shift+F11` | Step over / Step into / Step out (while paused) |
| `Esc` | Close editor |

## Auto-Completion

Completion opens **while you type**:

- after **two identifier characters** (`wh` → suggests `while`),
- immediately after a **dot** (`player.` lists every member of `player`).

Keep typing to filter; `Tab` or `Enter` accepts the highlighted entry, `Esc` dismisses the popup. `Ctrl+Space` opens the same popup manually.

## Documentation Panel

The in-game documentation viewer (`DocsDialog`) has **COPY** buttons for method examples and sections containing code blocks. One click copies the snippet to the clipboard; the button briefly confirms with `COPIED`.

## Breakpoints & Debugging

- Click the editor gutter next to a line number (or press `F9`) to toggle a breakpoint. Breakpoints are shown in the gutter.
- Press `F5` to run; when a breakpoint is hit the script pauses on that line.
- While paused: `F10` steps over, `F11` steps into, `Shift+F11` steps out.
- Step over / step into / variable inspection are also available from the **VS Code extension** (`kashub-vscode`) over DAP.

## Themes

The theme picker in **Settings** cycles the built-in themes (`Catppuccin Mocha`, `Tokyo Night`, `Dracula`, `One Dark Pro`, `Cyberpunk`, `Midnight Blue`), stored as `editorTheme` in `config/kashub/config.json`. The selected theme is applied to both the editor and KasHub dialogs:

```json
{
  "editorTheme": "dracula"
}
```

## Script Management

- New scripts are created with `Ctrl+N` / the **New Script** button and saved to `config/kashub/scripts/`.
- Scripts keep running after the editor is closed; press `Z` in-game to stop all running scripts.

## Neural Link (CC:T)

When ComputerCraft: Tweaked is installed and you have Tier 2 access (Tier 2 Neuro-Implant, Creative mode or `CASUAL` policy), Deep Scan a computer (hold `Left Alt` for 1 second) to discover it, then connect via the Neural Link UI. Linked files appear under `/mnt/cc/<id>/` in the file panel. See [CC:T Integration](cct-integration.md).

## See Also

- [Quick Start Guide](quick-start.md)
- [KHScript Syntax](khscript-syntax.md)
- [Khinux Terminal Guide](khinux-terminal.md)
- [Neural Implant & Scanning](neural-implant.md)
