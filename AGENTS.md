# Contributor and coding-agent guide

## Project contract

Read [DEVELOPMENT_NOTES.md](DEVELOPMENT_NOTES.md) before changing code. It is the
binding project contract; this guide is only a command and navigation reference.
In particular:

- Follow existing patterns. Keep documentation factual, without marketing claims.
- Keep user-facing text in English and register script commands in `Registry.java`.
- Keep loader APIs out of core code: use KHWrapper for platform operations and
  KHGui for UI. Use `ScriptLogger` for user-facing messages and managed executors
  for asynchronous work.
- Preserve VFS path validation and gate ComputerCraft integration on both sides.
- Do not add further Markdown files unless explicitly requested; edit existing docs.
  Author-local paths and the optional UnAI harness are not build prerequisites.

## Java builds and checks

Use **JDK 21** (not just a JRE), with `JAVA_HOME` and `PATH` pointing to it.
Run these commands from the repository root. On Unix, first make the root wrapper
executable with `chmod +x ./gradlew`.

| Purpose | Command |
| --- | --- |
| Fabric build | `./gradlew build` |
| NeoForge build | `./gradlew -b build.neoforge.gradle build` |
| JUnit tests (Fabric configuration) | `./gradlew test` |
| JUnit tests (NeoForge configuration) | `./gradlew -b build.neoforge.gradle test` |
| Manual in-game checks | `./gradlew runClient` |

Both loader builds write jars to `build/libs/`. Run the loader builds sequentially;
they share the build directory. Passing builds and unit tests do not establish
in-game, live-server, or ComputerCraft bridge correctness.

Both configurations use JUnit Platform and run the same shared unit suite (118
tests on each loader configuration). The NeoForge test task adds the main compile
classpath because ModDev otherwise omits Minecraft types from the ordinary test
runtime. These are unit tests, not a bootstrapped NeoForge game session.

`./gradlew runClient` uses Fabric Loader 0.18.4 and local-runtime Architectury
13.0.8 for KHGui/KHWrapper. Architectury is not bundled or published by this
configuration. The client reached the title screen and a singleplayer world
under Xvfb with Mesa software OpenGL. A graphical session is still required;
script execution remains subject to the in-game Neural Implant access gate.

## Separate packages

These are separate projects, not root Gradle subprojects.

- **`kashub-server-plugin/`**: uses its own Gradle wrapper and JDK 21.
  From that directory, `./gradlew build` writes jars to its `build/libs/`.
  The build currently has no test sources; it does not test a running Paper server.
- **`kashub-vscode/`**: from that directory, `npm ci` installs locked dependencies
  and `npm run compile` compiles TypeScript. `npm run lint` exists but currently
  fails because the repository has no ESLint configuration. There is no test
  script in its `package.json`.
- **`mcp/`**: from that directory, `npm ci` installs locked dependencies.
  Its `package.json` defines no scripts for building, testing, or starting the
  server. Dependency installation does not verify a live MCP/game connection.

## CI and pull requests

[`.github/workflows/build.yml`](.github/workflows/build.yml) runs on pushes and
pull requests: Ubuntu 24.04, JDK 21, Gradle wrapper validation, then the Fabric and
NeoForge builds above. It uploads `build/libs/`; it does not build the separate
packages or launch Minecraft.

Use [`.github/PULL_REQUEST_TEMPLATE.md`](.github/PULL_REQUEST_TEMPLATE.md).
Record commands and actual results, distinguish pre-existing failures, and state
which in-game, server, and integration checks were not performed.
