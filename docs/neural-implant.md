# 🧠 Neuro-Implant & Peripheral Scanning

The Neuro-Implant is the hardware item that unlocks scripting access in Survival mode. In **v1.0.1** the implant lives in a dedicated **Neural Slot** in the player inventory.

## 🎁 Items

| Item | ID | Availability |
|------|----|--------------|
| **Neuro-Implant (Tier 1)** | `kashub:neuro_implant_t1` | Always registered, craftable in Survival |
| **Neuro-Implant (Tier 2)** | `kashub:neuro_implant_t2` | Always registered; recipe and use require ComputerCraft: Tweaked |

**Tier 1 recipe (Survival):**

```
I R I
C G C
I R I
```

- `I` — Iron Ingot
- `R` — Redstone
- `C` — Copper Ingot
- `G` — Glass Pane

**Tier 2 recipe** (requires CC:T; the item cannot be used without it): gold ingots, redstone blocks, CC:T Wired Modems and a Tier 1 implant.

## 🕹️ The Neural Slot

Kashub adds a dedicated **Neural Slot** to the player's inventory screen (chip icon, next to the offhand slot).

1. Open your inventory (`E`).
2. Place a **Neuro-Implant** into the Neural Slot.
3. The implant is persisted with your player data, the injection sequence plays, and the scripting interface unlocks (`K`).

- Removing the implant from the slot drops your implant tier back to 0 (and revokes Survival access).
- Tier is saved in player NBT (`KashubImplantItem` + `KashubImplantTier`) and survives relogging.
- **Curios** is optional: right-clicking with an implant installs it into the Curios `neural` slot when Curios is loaded.

## 🔓 Access Policy

Access is decided by `AccessPolicy.hasAccess()` / `getImplantTier()`:

- **Creative / Spectator**: full access (tier 3).
- **OP (permission level 2+)**: full access.
- **`accessPolicy: "CASUAL"` in config**: full access with Tier 2 features, no implant required.
- **`accessPolicy: "SURVIVAL"` (default)**: requires an installed implant in the Neural Slot (or Curios slot).

## 🔍 Peripheral Scanning (Deep Scan)

Scanning discovers ComputerCraft peripherals and exposes their methods in the in-game documentation panel.

### Requirements
- **ComputerCraft: Tweaked** must be loaded (scanning is disabled otherwise).
- **Tier 2 access** (Tier 2 implant, Creative mode, or `CASUAL` policy) is required.

### How to Scan
1. Look at a block.
2. Hold **Left Alt** (rebindable in Controls → Key Binds → Kashub) for **1 second** while no GUI is open.
3. On completion KasHub sends a scan request to the server; the discovered peripheral type and its methods are saved in `ScannedPeripheralManager`, and the **Peripheral Scan** screen opens.
4. Scanned peripherals appear in the Documentation panel, where you can reopen their details.

### Notes
- Scanned data lives in memory for the current session (there is no persistent "Compendium" database).

---

> [!TIP]
> Scanning is required before establishing a **Neural Link** with a CC:T computer — see [CC:T Integration](cct-integration.md).
