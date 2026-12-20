# Changelog

All notable changes to CorthonCore are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

Versions use the format `MINECRAFT.FEATURE.FIX`:
- **First number**: the Minecraft major version (`26` for the 26.x series).
- **Second number**: increases for big updates and new features.
- **Third number**: increases for bug fixes and small additions.

Versions before `26.1.0` used a different scheme (`1.0.0`, `1.1.0`).

## [26.2.1] - 2026-12-20

### Added
- `/corthoncore admin disable|enable spawn|hub|selector` to turn features off and on without a restart. The state is saved in the database.
  - `spawn`: disables `/spawn`, and players are no longer sent to spawn on join.
  - `hub`: disables `/hub`.
  - `selector`: hides the world and server buttons in the Hub menu. Server Warps and Player Warps stay available.

## [26.2.0] - 2026-12-20

### Added
- **Server status** (`/corthoncore admin status`): TPS, online players, database size, Discord messages queued, and progress entries not yet saved.
- **Maintenance mode** (`/corthoncore admin maintenance on|off`). Only whitelisted players can join. The whitelist is managed with `/corthoncore admin maintenance whitelist add|remove|list <player>`. A maintenance MOTD is shown in the server list.
- **Scheduled tips**: rotating tips in chat, set in `config.yml`.
- **Restart countdown** (`/corthoncore admin restart <minutes>|cancel`): title, chat, and Discord announcements at 10, 5, 4, 3, 2, and 1 minutes before the restart, and a final "now" message. The plugin does not stop the server itself.
- **Live status in Discord**: one message in the `server-status` channel, edited every 5 minutes with the number of online players in each world.
- **`/stats`**: playtime, Player Warps, passport stamps, stars, and deaths.
- **Join messages**: a welcome for new players, and a short summary for returning players (playtime and Player Warps).
- Player playtime and deaths are now tracked.

### Notes
- Passport stamps and stars always show `0` until the Passport and Star Warps features are added.
- Maintenance mode uses the whitelist only. The `corthoncore.maintenance.bypass` permission from the spec was dropped, because permissions are not yet loaded when a player logs in.

## [26.1.0] - 2026-12-20

### Added
- **Title announcements**: `/corthoncore admin announcement <title> | <subtitle>` and the shortcut `/announcement <title> | <subtitle>`. Shows a full-screen title, a sound, and a chat message to every online player.
- **Discord notifications** with four channels, each with its own webhook:
  - `server-status`: server start and stop.
  - `player-activity`: player join, quit, and death.
  - `achievements`: advancements.
  - `announcements`: announcements.
- `/corthoncore admin discord test <channel>` to check a webhook.
- **Spawn**: `/spawn` teleports to the spawn set by an admin. Every player is sent to spawn on join.
- **Hub per world**: `/corthoncore admin set hub` saves a hub for the world you are standing in.
- `/corthoncore admin set|remove|info` to manage saved spawn and hub locations.
- `/menu` always opens the Hub GUI.
- Hub compass given on join, with a configurable slot.
- **Language file** `lang.yml`. Every player-facing message is configurable, and missing keys are filled in from the default.
- **Database migrations** with a `schema_version` table, so future updates can change the schema safely.
- **Progress tracker** for per-player stats, saved in the background.
- **Reward engine** for item, command, and potion effect rewards.
- **Timezone** setting for daily resets (default `Asia/Jakarta`).
- Left-click and right-click are now told apart in GUI buttons.

### Changed
- `/hub` now teleports to the hub of the current world. If no hub is set there, the GUI opens.
- Admin commands moved under `/corthoncore admin`. `/corthoncore reload` is now `/corthoncore admin reload`.
- All plugin messages, GUI text, command descriptions, and config comments are in English.
- The `prefix` option moved from `config.yml` to `lang.yml`.
- Teleports to spawn and hubs use the same countdown and safe-location check as other teleports.

### Fixed
- Advancement notifications use Paper's `AdvancementDisplay`, which fixes a compile error with the Bukkit version.

## [1.0.0] - Initial release

### Added
- **Hub menu** (`/hub`) with buttons for worlds or servers, configured in `config.yml`.
- **Server Warps** (`/warps`): official warps configured by admins, shown in a GUI.
- **Player Warps** (`/pwarp`): players create, list, and delete their own warps. Stored in SQLite.
  - `/pwarp set <name>` and `/pwarp delete <name>`.
  - Paginated GUI with Previous and Next buttons.
  - Per-player limit (`default-max-player-warps`) and blacklisted worlds.
- **Teleport countdown** (warmup) that is cancelled if the player moves.
- **Safe teleport** check: avoids solid blocks and lava, and searches up to 3 blocks above.
- **Teleport modes**: `MULTIVERSE` (between worlds on one server) and `PROXY` (to another server through BungeeCord).
- **GUI protection**: items cannot be taken, moved, or dragged.
- **Click cooldown** to prevent spam.
- `/corthoncore reload` to reload the configuration.
