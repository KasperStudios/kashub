# kashub-server-plugin — live test results

Tested on a dedicated Paper 1.21.1 (build 133) server, not on a production node.
Server: `~/kashub-test-server` on truemain.kasperstudios.xyz, port 25599 (localhost only).

## Build

`./gradlew build` fails on a JDK 27 default JVM: `Unsupported class file major version 71`.
Gradle 8.14 cannot read JDK 27 class files. Build with Java 21 explicitly:

```
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew build
```

`gradlew` was committed without the executable bit (`100644`), so `./gradlew` failed with
"Permission denied" on a fresh clone. Fixed with `git update-index --chmod=+x`.

There are no tests in this project — `./gradlew test` reports `NO-SOURCE`.

## Plugin load

```
[KasHubServerPlugin] Enabling KasHubServerPlugin v1.0.0-FSR
[KasHubServerPlugin] Configuration loaded: {"enabled":true,"mode":"FULL",...}
[KasHubServerPlugin] KasHub v1.0.0-FSR Server Bridge enabled!
```

Outgoing channels registered with the server: `kashub:handshake`, `kashub:log`,
`kashub:script_mgmt`, `kashub:script_exec`, `kashub:config`.

## Commands

`/kashub` → `KasHub Server Control v1.0.0-FSR` / `Usage: /kashub <reload | info <player>>`
`/kashub reload` → reloads config and re-sends it to connected clients.
`/kashub info` → `Usage: /kashub info <player>` (requires a player argument).

## Handshake, verified end-to-end

A minimal protocol client (handshake → login → configuration → play, protocol 767) logged in
and exchanged the Kashub handshake. Server log:

```
[KasHubServerPlugin] KasHub Client connected: KashubTester (v1.0.0-FSR)
```

Client received the config reply:

```
[+] S2C plugin message: kashub:config
[+] kashub:config -> {"enabled":true,"mode":"FULL","allowEditor":true,...}
```

### Protocol details worth knowing

- Protocol state machine needs the **login acknowledged** packet (0x03) after Login Success,
  otherwise the server stays in the login state and decodes the next packet as a Login Start.
- 1.21.1 Client Information has 8 fields. `particleStatus` only exists from 1.21.2 — sending it
  makes the decoder reject the packet.
- In play, settings are 0x0A and client_command is 0x09; sending settings as 0x09 is silently wrong.
- The server only delivers `kashub:config` if the client first announces the channel through
  `minecraft:register`. Another client that connects without registering gets nothing and the
  handshake looks half-broken from its side.
- The handshake payload is JSON (`KasHubClientInfo`, e.g. `{"version":"1.0.0-FSR"}`), not a bare
  version string, despite the comment in `HandshakeListener`.

## script_mgmt channel, live-verified

Tested over the real plugin channel with a protocol-767 client with op (`/op KashubTester`).
Protocol: `[Action: Byte][Payload: VarInt-length JSON string]`, responses mirror the action byte.

| Action | Result |
|---|---|
| 0 LIST | works — `["probe_v2.kh","probe_legacy.kh"]` |
| 1 SAVE | works — returns `OK`, file appears in the list |
| 2 DELETE | works — returns `OK`, file disappears from the list |
| 3 RUN | returns `Executed` — **but only legacy syntax actually runs** (see below) |
| 4 READ | works — returns the exact file contents |
| 5 METADATA | **always returns `[]`** (see below) |

Non-op clients are rejected with `Unauthorized script access attempt by <name>` in the server log,
which is correct behaviour.

### Bug: RUN reports success for v2 syntax that does nothing

`RUN` executes through the legacy `ServerScriptInterpreter`, which understands `print <text>` but
not the v2 `System.print(...)` form. Live proof with two scripts:

```
print LEGACY-SYNTAX-WORKS      -> [Script] LEGACY-SYNTAX-WORKS   (in the log)
System.print("V2 SYNTAX")      -> (nothing in the log)
```

Both calls returned `Executed`. So a script in the newer syntax reports success while silently
doing nothing — the worst failure mode for a scripting bridge.

### Bug: METADATA is always empty

`CommandRegistry.getAllMetadata()` only returns something once commands have been registered, and
registration happens in the `ScriptInterpreter` constructor. Nothing in the plugin ever constructs
`ScriptInterpreter`, so the registry stays empty for the whole server lifetime and action 5 always
returns `[]`. Either construct/initialize the v2 interpreter at startup or register the commands
statically.

The v2 interpreter also is not reachable from any code path: `RUN` uses the legacy interpreter, so
v2-only scripts can be stored and read but never actually executed.
