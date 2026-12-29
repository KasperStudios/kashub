# Kashub Documentation

Welcome to the complete Kashub documentation! This guide will help you master the KHScript language and automate your Minecraft gameplay.

## 📚 Documentation Index

### Getting Started
- [Installation Guide](installation.md) - How to install and set up Kashub
- [Quick Start](quick-start.md) - Your first script in 5 minutes
- [Editor Guide](editor-guide.md) - Using the built-in code editor
- [Neural Implant & Scanning](neural-implant.md) - Neuro-Implant items, Neural Slot and peripheral scanning

### Language Reference
- [KHScript Syntax](khscript-syntax.md) - Complete language reference

### API Reference
- [API Overview](api-overview.md) - Core objects and quick reference
- [System Object](api/system-object.md) - Global utilities and I/O
- [Player Object](api/player-object.md) - Player actions and info
- [Scanner Object](api/scanner-object.md) - Block and entity scanning
- [Vision Object](api/vision-object.md) - Targeting and vision
- [Inventory Object](api/inventory-object.md) - Inventory management
- [World Object](api/world-object.md) - World information
- [Game Object](api/game-object.md) - Game settings
- [Terminal Object](api/terminal-object.md) - Khinux Terminal DSL
- [VFS Object](api/vfs-object.md) - Virtual File System
- [Math Object](api/math-object.md) - Mathematical helpers
- [Tag Object](api/tag-object.md) - Item and block tag checks

> `CC` and `w2p` script objects are **not available in v1.0.1** — their pages are kept only as reference for planned v1.1 work:
> [CC Object (planned)](api/cct-object.md) · [W2P Object (deferred)](api/w2p-object.md)

### Guides
- [Khinux Terminal Guide](khinux-terminal.md) - Understanding the OS layer
- [CC:T Integration](cct-integration.md) - Connecting to ComputerCraft
- [Pathfinding Guide](pathfinding-guide.md) - Movement and navigation
- [Example Scripts](examples/README.md) - Ready-to-use script collection

### Concepts
- [Roadmap](concepts/ROADMAP_FUTURE.md) - Future plans
- [KasHub OS Layer Concept](concepts/KASHUB_OS_LAYER_CONCEPT.md)
- [Package System Concept](concepts/PACKAGE_SYSTEM_CONCEPT.md)
- [SCS](concepts/SCS.md)

### Other Languages
- [Русская документация](ru/README.md) - Russian documentation

## 🚀 Quick Links

- **Need help?** Join our [Discord Community](https://discord.gg/gFeWtpEKN9)
- **Found a bug?** Report it on [GitHub Issues](https://github.com/KasperStudios/Kashub/issues)
- **Want to contribute?** Check out the [GitHub Repository](https://github.com/KasperStudios/Kashub)

## 📖 What is Kashub?

Kashub is an in-game scripting mod for Minecraft that lets you automate repetitive tasks, create custom behaviors, and extend your gameplay experience. The built-in VSCode-style editor lets you write, run, and debug scripts without leaving Minecraft.

### Key Features

- **Built-in Code Editor** - Syntax highlighting, auto-completion (as-you-type + `Ctrl+Space`), 6 themes, multi-tab editing, F9/F10/F11 debugging
- **Modern Scripting Language** - KHScript with object-oriented syntax inspired by JavaScript and Lua
- **Terminal & VFS** - Local shell, Virtual File System, and CC:Tweaked peripheral mounting (`/mnt/cc/<id>/`)
- **Khinux OS Layer** - Background processes, VFS, and system management
- **Core API Objects** - `System`, `player`, `scanner`, `vision`, `inventory`, `world`, `game`, `Terminal`, `VFS`, `Math`, `tag`
- **Safety Features** - CrashGuard protection, FPS monitoring, and timeout handling
- **Developer Tools** - VS Code extension with DAP debugger (breakpoints, step-through, variable inspection)
- **Server-Friendly** - Access policies and optional server-side plugin for authoritative control

## 🎯 Who is this for?

- **Beginners** - Easy-to-learn syntax with helpful examples
- **Automation Enthusiasts** - Automate farming, mining, and grinding
- **Developers** - Professional tools for complex automation
- **Server Players** - Respectful automation that works with server rules

## 📝 Version Information

This documentation is for **Kashub v1.0.1** (Minecraft 1.21.1, Fabric/NeoForge)

---

Made with ❤️ by KasperStudios
