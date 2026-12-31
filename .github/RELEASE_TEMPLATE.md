# 🎮 KasHub v{VERSION}

## What's New
<!-- Summarize key highlights, fixes, and features for players and scripters -->

- ✨ ...
- 🐛 ...

## 📦 Installation & Requirements

### Fabric (Minecraft 1.21.1)
- [Fabric Loader](https://fabricmc.net/use/) `0.16.0+`
- [Fabric API](https://modrinth.com/mod/fabric-api) `0.100.0+`
- Java `21+`

### NeoForge (Minecraft 1.21.1)
- [NeoForge](https://neoforged.net/) `21.1.x+`
- [Architectury API](https://modrinth.com/mod/architectury-api) `13.0.8+`
- Java `21+`

### Optional Integrations
- **Curios** — optional `neural` accessory slot (right-click install; the built-in Neural Slot always works without Curios)
- **ComputerCraft: Tweaked** — peripheral Deep Scan, `/mnt/cc/<id>/` mounting, Tier 2 Neuro-Implant recipe/use (the item itself is always registered), and Neural Link
- **KasHub Server Plugin** (`kashub-server-plugin`) — Paper/Spigot server-side control

## 🚀 Quick Start
1. Drop the jar for your loader into `mods/` (plus required dependencies):
   - Fabric: `kashub-{VERSION}.jar`
   - NeoForge: `kashub-neoforge-{VERSION}.jar`
2. Unlock scripting access: Creative mode, OPs and the `CASUAL` access policy grant it automatically. In Survival with the default `SURVIVAL` policy, craft a **Neuro-Implant (Tier 1)** and place it into the built-in **Neural Slot** in your inventory (or right-click to install into Curios when available; see [Neural Implant & Deep Scan](https://github.com/KasperStudios/Kashub/blob/main/docs/neural-implant.md)).
3. Press `K` to open the editor, create a script (`Ctrl+N`), and run it with `F5`:

```javascript
crashguard(timeout=10000, minFps=25) {
    let health = player.getHealth()
    System.print("Hello from KasHub! Health: " + health)
}
```

## 🔗 Links
- 📚 [Documentation (EN)](https://github.com/KasperStudios/Kashub/blob/main/docs/README.md) & [Документация (RU)](https://github.com/KasperStudios/Kashub/blob/main/docs/ru/README.md)
- 📋 [Full Changelog](https://github.com/KasperStudios/Kashub/blob/main/CHANGELOG.md)
- 💬 [Discord Community](https://discord.gg/gFeWtpEKN9)
- 🐛 [Report Issues](https://github.com/KasperStudios/Kashub/issues)

---
Made with ❤️ by KasperStudios
