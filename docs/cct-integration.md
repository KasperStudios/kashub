# 🔗 ComputerCraft: Tweaked Integration

Kashub v1.0.1 features deep integration with the **ComputerCraft: Tweaked (CC:T)** mod. This allows you to use the Kashub IDE as a professional development environment for your CC:T computers, turtles, and peripherals.

## 📡 Establishing a Neural Link

To connect to a CC:T computer:
1. **Deep Scan** the computer block (hold `Left Alt` for 1 second; requires CC:T and Tier 2 access — Tier 2 implant, Creative mode or `CASUAL` policy).
2. Open the Kashub IDE.
3. Click the **Neural Link** button in the top-right toolbar.
4. Select the computer from the list of discovered devices.

Once linked, the icon will turn green, indicating a bidirectional connection is active.

## 💻 Remote Scripting

When a Neural Link is active, the Kashub IDE behaves as a remote frontend for the CC:T computer:

- **File Synchronization**: The `FilePanel` on the left will show the files stored on the CC:T computer under the `/remote/` or `/mnt/cc/` path.
- **Remote Editing**: Open, edit, and save `.lua` files directly on the CC:T computer.
- **Terminal Proxying**: The IDE Terminal sends commands directly to the CC:T Lua shell.
- **One-Click Run**: Press `F5` to execute the current Lua script on the linked computer.

## 📦 The `cc` Scripting Object

> [!NOTE]
> The KHScript `cc` object (`cc.scan()`, `cc.connect()`, `cc.disconnect()`) is **not available in v1.0.1** — it is not registered by the interpreter. Neural Link setup is available through the in-game UI only. See [CC Object (planned)](api/cct-object.md) for the design reference.

## 💾 File Pushing

You can easily move files between your local Kashub storage and the CC:T computer. 
- Right-click a local file in the `FilePanel` and select **Push to CC:T**.
- This will automatically upload the script to the root directory of the connected computer.

---

> [!IMPORTANT]
> The CC:T bridge requires **Tier 2 access**: a Tier 2 Neuro-Implant, Creative mode, or the `CASUAL` access policy. Tier 1 implants cannot maintain a remote Neural Link.
