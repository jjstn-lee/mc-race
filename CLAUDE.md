# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

A Minecraft race mod inspired by projects like MCSR and Draftout. Players each run their own local world and race to complete certain objectives (e.g., defeat the Ender Dragon, complete a bingo board of goals). Even though players are not in the same world, they can see each other's advancements in real time to increase interactivity and competitiveness.

Currently implemented: room-based multiplayer with WebSocket — players can create or join a room by code, start a race (which distributes a shared seed and auto-creates a Survival world on both clients), and advancement events are broadcast to all room members in real time.

## Two Components

### `mod/` — Fabric mod (Java, client-side)
Detects advancements earned by the local player and forwards them to the backend over WebSocket. Provides title-screen buttons to create or join a race room (`CreateRoomScreen`, `JoinRoomScreen`, `RoomCodeScreen`). `RoomCodeScreen` has a "Start Race" button that triggers seed distribution and auto-creates the world on all clients.

### `go-backend/` — WebSocket server (Go 1.23)
Listens on `ws://localhost:8080/ws`. Manages rooms (`hub.go`): players register by name, create/join rooms by 4-character code, start races (generating a random seed broadcast to all members), and advancement events are broadcast to all members of the same room.

## Commands

### Fabric Mod
```bash
cd mod
./gradlew build          # compile and package the mod JAR
./gradlew runClient      # launch a local Minecraft client with the mod
```

### Go Backend
```bash
cd go-backend
go build -o go-backend   # compile
go run .                 # run directly
```

## Architecture

**Advancement detection flow:**
1. `PlayerAdvancementsMixin` injects into the advancement award method to detect when the local player earns an advancement. A Mixin is used here because Fabric API does not expose an advancement-completion event.
2. The mixin fires `AchievementCallback.EVENT` (a Fabric `EventFactory`-backed interface).
3. `Race.onInitialize()` registers a listener on that event and calls `RaceWebSocket.send()`.
4. `RaceWebSocket` wraps the Java `java.net.http.WebSocket` client, connecting asynchronously to `ws://localhost:8080/ws` on startup.

**Race start / seed distribution flow:**
1. Any room member clicks "Start Race" in `RoomCodeScreen`, which sends `{type: "start_race"}`.
2. The backend generates a random `int64` seed via `rand.Int63()` and broadcasts `{type: "race_started", seed: <long>}` to all room members.
3. Each client's global message handler (in `RaceClient`) receives `race_started`, stores the seed in `RaceState.pendingSeed`, and calls `CreateWorldScreen.openFresh()` on the main thread.
4. `ScreenEvents.AFTER_INIT` fires once `CreateWorldScreen` is ready. The handler sets the seed via `uiState.setSeed()` and defers `invokeOnCreate()` via `mc.execute()`.
5. The deferred `invokeOnCreate()` runs on the next tick (after `Gui.setScreen` / `Screen.init` fully unwind), triggering world creation. Both players land in identical Survival worlds.

**Key pitfall — `invokeOnCreate()` must be deferred:** Calling `invokeOnCreate()` synchronously from `AFTER_INIT` causes screen-change reentrancy (`onCreate` → `queueLoadScreen` → `Gui.setScreen` while still inside the first `Gui.setScreen` → `Screen.init`). This silently triggers `popScreen()` on the joining client, sending them to the title screen instead of the world. The fix is `client.execute(() -> invokeOnCreate())` so it runs after the call stack unwinds.

**Backend message format (JSON over WebSocket):**

| Type | Direction | Fields |
|---|---|---|
| `register` | C→S | `playerName` |
| `create_room` | C→S | — |
| `room_created` | S→C | `roomCode` |
| `join_room` | C→S | `roomCode` |
| `room_joined` | S→C | `roomCode` |
| `player_joined` | S→C (broadcast) | `playerName` |
| `player_left` | S→C (broadcast) | `playerName` |
| `start_race` | C→S | — |
| `race_started` | S→C (broadcast) | `seed` (int64) |
| `advancement` | C→S | `playerName`, `advancementId` |
| `advancement` | S→C (broadcast) | `playerName`, `advancementId`, `displayName` |

`advancements.go` contains a static lookup map of vanilla Minecraft advancement resource locations → display names. `resolveAdvancementName()` falls back to the raw resource location if not found.

## Mixin Policy

Mixins are only used when Fabric API does not support the required functionality. For standard Minecraft hooks, prefer Fabric API built-in events.

- `PlayerAdvancementsMixin` — detects advancement completion; Fabric API has no advancement-completion event.
- `CreateWorldScreenAccessor` (`@Invoker`) — exposes the private `onCreate()` method on `CreateWorldScreen` to trigger world creation programmatically; Fabric API has no mechanism for this.

## Key Details

- The backend `CheckOrigin` in `main.go` accepts all origins (marked `FIXME` for prod).
- The mod connects to the backend at `ws://localhost:8080/ws` (hardcoded in `Race.java` as `BACKEND_URI`).

## To-do

- [ ] Standardize spawns (both players should start at the same coordinates)

## Minecraft/Fabric references
Target: Minecraft 26.3, Fabric API 0.166.2+26.3, official Mojang names (MC 26.1+ ships unobfuscated).
Don't rely on memory for Minecraft or Fabric APIs. Check these first:
- `mc-reference/minecraft-src-26.3/`: vanilla source (common + client-only, 7 301 files)
- `mc-reference/fabric-api/`: Fabric API source; see `*/src/testmod/` folders for usage examples
- `mc-reference/fabric-docs/versions/26.3/develop/`: official guides for this exact version
- `mc-reference/fabric-docs/reference/`: example code

Rules:
- Verify class names, method signatures and mixin targets in source before writing code.
- Use `grep -r` for specific names; don't read whole directories.
- Online tutorials may target older versions or Yarn names. Local source wins.
- Run `cd mod && ./gradlew build` after code changes.
- Never copy `../mc-reference` into this repo.
