# broadcast_for_minecraft Documentation

[简体中文](README.md) | [English](README.en.md) | [日本語](README.ja.md)

## Overview

**Broadcast for Minecraft** is a real-time in-world broadcast mod for Minecraft featuring connectable display screens, wall-mounted security cameras, and tripod stand cameras. Screens can display live camera feeds or directly broadcast live matches from mahjong tables, boardgame tables, and demonstration boards.

- [Salasasa Official Download Page](https://salasasa.cn/minecraft-download)
- Salasasa for Minecraft Player QQ Group: `1136412504`

## Features

### 1. Connectable Display Walls

Adjacent broadcast screen blocks on the same plane facing the same direction automatically merge into a single seamless display. Unbound screens display a standby screen.

![Standby Display on a Connected Screen Wall](docs/features/01-screen.jpg)

### 2. Broadcast Source Management

The source picker lists all broadcastable devices and their coordinates within currently loaded chunks, with category filters for Mahjong, Shogi, Go / Gomoku, Xiangqi, Chess, Stand Cameras, and Wall Cameras. Each screen can independently bind to or switch between sources.

![Source Categories, Coordinates, and Photo Timer Settings](docs/features/02-source.jpg)

### 3. Live Match Broadcasting

Screens can bind directly to mahjong tables, boardgame tables, or demonstration boards. When bound to a boardgame table, the screen renders an overhead live view of the board and every move in real time. Match tables and demonstration boards can be displayed on separate screens side by side for live games and commentary.

![Live Chess Match Broadcast](docs/features/03-game.jpg)

### 4. Camera Perspectives

Includes both wall-mounted cameras and 2-meter stand cameras. Yaw, pitch, and FOV can each be tuned independently, and the "Match My View" button aligns the camera lens directly with the player's current look direction.

![Stand Camera and Wall-Mounted Camera](docs/features/04-camera.jpg)

### 5. Timed Photo Capture

Bound broadcast screens support 5, 10, 15, 20, and 30-second countdown timers. The countdown displays live on the screen and captures the broadcast feed when it reaches zero, saving a PNG image to the initiating client's instance directory at `screenshots/broadcast-*.png`.

![Countdown Timer Displayed on Screen](docs/features/05-countdown.jpg)

![Chess Match Photo Saved from the Broadcast Feed](docs/features/06-photo.jpg)

## Installation

- **Requirements**: Minecraft Java Edition `1.21.1`, Java `21`, Fabric Loader `0.19.5` or higher (multi-version & NeoForge builds are also available on the release/download page).
- **Fabric API**: Starting from `0.0.2.1`, the universal Fabric JAR bundles Fabric API `0.116.18+1.21.1`, so no separate installation is required.
- **Standalone Installation**: Place `broadcast_for_minecraft_<version>.jar` into your instance's `mods/` folder. For multiplayer, install on both client and server.
- **Modpack Installation**: Import `boardgames-and-broadcast-<version>.mrpack` in any Modrinth-compatible launcher; it includes both the Boardgames and Broadcast mods with Fabric API bundled. Broadcasting mahjong tables also requires **Salasasa for Minecraft**.

### Controls

In Creative mode, the Broadcast Screen and cameras are located in the **Minecraft Broadcast** creative tab. Right-click a camera to open angle settings, or right-click a broadcast screen to open the source list and pick a feed.

### Crafting Recipes

![Crafting Recipes for Broadcast Screen, Wall Camera, and Stand Camera](docs/features/07-recipes.jpg)

- **Broadcast Screen**: Redstone Dust in the center, 4 Iron Ingots in the four corners, and Glass in the remaining 4 slots.
- **Wall Camera**: Redstone Dust in the center, Glass on the left, and Iron Ingots on the top, bottom, and right.
- **Stand Camera**: Wall Camera, Iron Bars, and Stone Slab stacked top-to-bottom in the same column.

### Source Loading Requirements

The broadcast screen and its bound source must be in the same dimension, and the source's chunk must be loaded. After chunks load, use **Refresh List** to discover devices, or **Clear Binding** to unlink the screen and return it to standby.

## Project Info

### 1. Dependencies & Supported Sources

Connectable screens, camera feeds, and timed photo capture work completely standalone. Mahjong tables, boardgame tables, and demonstration boards are provided by:

- **Salasasa for Minecraft** — Mahjong tables.
- **Boardgames for Minecraft** — Go, Gomoku, Xiangqi, Chess, Shogi, and demonstration boards.

### 2. Related Projects

- [open_mahjong_unity](https://github.com/xelnagamiao/open_mahjong_unity) · Salasasa Open-Source Mahjong Platform
- [Salasasa for Minecraft](https://github.com/xelnagamiao/salasasa_for_minecraft) · Mahjong Mod Documentation & Feature Showcase
- [Salasasa Web](https://salasasa.cn) ｜ [Discord](https://discord.gg/RqvxDDgdFH)

## Credits & Licensing

This mod is licensed under the **MIT License** as declared in `fabric.mod.json`. All screenshots are captured in-game from the Salasasa Minecraft project.

*Last updated: December 13, 2026 · dev ver 0.0.2.1*
