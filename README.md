# CorthonCore

A Paper plugin for Minecraft 26.4.1 that bundles a hub menu, warps, spawn, title announcements, Discord notifications, maintenance mode, and player stats in one package. Data is stored in SQLite, so no external database is needed.

## Features

### Hub and Menu
- **`/hub`** teleports you to the hub of the world you are in. If that world has no hub yet, the GUI menu opens instead.
- **`/menu`** always opens the GUI menu with world and server buttons, Server Warps, and Player Warps.
- **Hub compass** is given on join (optional, slot is configurable). Right-click it to open the menu.
- World and server buttons are configured in `config.yml`, including icon, slot, and lore. Each button shows how many players are online in that world.

### Spawn
- **`/spawn`** teleports you to the spawn point set by an admin.
- Every player who joins, whether for the first time or returning, is sent to spawn.

### Server Warps
- **`/warps`** opens the official warp menu, built by admins and configured in `config.yml`.

### Player Warps
- **`/pwarp`** opens a paginated list of all players' Player Warps (Previous and Next buttons).
- **`/pwarp set <name>`** saves your current location as a warp you own. Names must be 3-16 characters (letters, numbers, or `_`).
- **`/pwarp delete <name>`** deletes one of your own warps.
- The number of warps per player is limited by `default-max-player-warps`. Specific worlds can be blocked from creating warps.

### Safe Teleport
- Teleports have a countdown (3 seconds by default) and are cancelled if you move.
- The destination is checked first: it must not be inside a solid block or on top of lava. If it is unsafe, the plugin searches up to 3 blocks above for a safe spot.

### Teleport Modes
- **MULTIVERSE**: teleport between worlds on one server.
- **PROXY**: send players to another server through BungeeCord (`Connect` channel).

### Announcements
- **`/announcement <title> | <subtitle>`** or **`/corthoncore admin announcement <title> | <subtitle>`**.
- Shows a full-screen title, a sound, and a chat message to every online player.
- Announcements are also posted to Discord.

### Scheduled Messages
- **Tips** rotate in chat at a set interval (`scheduled.tips` in `config.yml`).
- **Restart countdown** (`/corthoncore admin restart <minutes>|cancel`) announces the restart in game and on Discord at 10, 5, 4, 3, 2, and 1 minutes before it happens, and once more when it is time. The plugin does not stop the server itself.

### Maintenance Mode
- **`/corthoncore admin maintenance on|off`** lets only whitelisted players join.
- A custom MOTD is shown in the server list while it is on.
- Manage the whitelist with **`/corthoncore admin maintenance whitelist add|remove|list <player>`**. A player must have joined the server at least once before they can be added.

### Discord Notifications
- Four channels, each with its own webhook:
  - `server-status`: server start and stop, and the live status message.
  - `player-activity`: players joining, leaving, and dying.
  - `achievements`: advancements.
  - `announcements`: announcements and restart notices.
- **Live status**: one message in `server-status` that is updated every 5 minutes with the number of players in each world.
- Each event can be turned on or off in the config.
- Messages go through a queue and use empty `allowed_mentions`, so `@everyone` cannot slip through.
- Test a webhook with `/corthoncore admin discord test <channel>`.

### Stats and Join Messages
- **`/stats`** shows your playtime, Player Warps, passport stamps, stars, and deaths.
- New players get a welcome message. Returning players get a short summary with their playtime and Player Warps.
- Stamps and stars show `0` until the Passport and Star Warps features are added.

### Server Status
- **`/corthoncore admin status`** shows TPS, online players, database size, the Discord message queue, and progress that has not been saved yet.

### Admin Locations
- **`/corthoncore admin set spawn`** and **`set hub`** save your current location. Hubs are saved per world.
- **`/corthoncore admin remove spawn|hub`** removes a location.
- **`/corthoncore admin info`** shows spawn and every saved hub.

### Turn Features On and Off
- **`/corthoncore admin disable|enable spawn|hub|selector`**
  - `spawn`: disables `/spawn`, and players are no longer sent to spawn on join.
  - `hub`: disables `/hub`.
  - `selector`: hides the world and server buttons in the Hub menu. Server Warps and Player Warps stay available.
- The state is saved in the database and survives restarts.

### GUI Safety
- Items in the GUI cannot be taken, moved, or dragged.
- Button clicks have a cooldown to prevent spam (default 500 ms).

### Localization
- Every message in the plugin lives in `lang.yml` and can be changed or translated without touching code.
- Keys missing from the server's file are filled in automatically from the default.

### Internal Systems
- **Database migrations** run in order, so plugin updates do not break existing data.
- **Progress tracker** for per-player stats (playtime, deaths). Data loads on join and is saved periodically.
- **Reward engine** for items, commands, and potion effects. Ready for future reward features.
- **Timezone** for daily resets, default `Asia/Jakarta`.

## Permissions

| Permission | Default | Purpose |
|---|---|---|
| `corthoncore.hub` | true | `/hub`, `/menu`, Hub compass |
| `corthoncore.warps` | true | `/warps` |
| `corthoncore.pwarp.use` | true | `/pwarp` (open the list) |
| `corthoncore.pwarp.set` | true | `/pwarp set` |
| `corthoncore.pwarp.delete` | true | `/pwarp delete` |
| `corthoncore.spawn` | true | `/spawn` |
| `corthoncore.stats` | true | `/stats` |
| `corthoncore.admin` | op | All `/corthoncore admin` commands and `/announcement` |

## Commands

| Command | Description |
|---|---|
| `/hub` | Teleport to the hub of this world, or open the menu |
| `/menu` | Open the Hub menu |
| `/warps` | Open Server Warps |
| `/pwarp` | Open Player Warps |
| `/pwarp set <name>` | Save your current location |
| `/pwarp delete <name>` | Delete one of your own warps |
| `/spawn` | Teleport to spawn |
| `/stats` | Show your playtime, Player Warps, stamps, stars, and deaths |
| `/announcement <title> \| <subtitle>` | Announcement (alias) |
| `/corthoncore admin set spawn\|hub` | Save spawn, or the hub of this world |
| `/corthoncore admin remove spawn\|hub` | Remove a saved location |
| `/corthoncore admin info` | Show saved locations |
| `/corthoncore admin status` | Server health: TPS, players, database size, queues |
| `/corthoncore admin maintenance on\|off` | Turn maintenance mode on or off |
| `/corthoncore admin maintenance whitelist add\|remove\|list <player>` | Manage the maintenance whitelist |
| `/corthoncore admin restart <minutes>\|cancel` | Announce a restart countdown |
| `/corthoncore admin disable\|enable <spawn\|hub\|selector>` | Turn spawn, hub, or the server selector on or off |
| `/corthoncore admin announcement <title> \| <subtitle>` | Announcement |
| `/corthoncore admin discord test <channel>` | Test a Discord webhook |
| `/corthoncore admin reload` | Reload `config.yml` and `lang.yml` |

## Installation

1. Make sure the server runs **Paper 26.4.1** on **Java 25**.
2. Copy `CorthonCore-26.2.1.jar` into the `plugins` folder.
3. Start the server once. `config.yml`, `lang.yml`, and `database.db` are created automatically.
4. Edit `config.yml` for your server: teleport mode, hub, server warps, Discord, maintenance, and scheduled tips.
5. Run `/corthoncore admin reload`.

## Key Configuration

```yaml
teleport-mode: MULTIVERSE          # or PROXY
warmup-seconds: 3
default-max-player-warps: 1
timezone: Asia/Jakarta
progress-flush-seconds: 60
hub-compass:
  enabled: true
  slot: 8
discord:
  enabled: false
  webhooks:
    server-status: ""
    player-activity: ""
    achievements: ""
    announcements: ""
maintenance:
  motd: "&cServer is under maintenance. Please come back later."
scheduled:
  tip-interval-minutes: 5
  tips: []
```

The config file has comments for every option.

## Security

- Discord webhook URLs are secrets. Do not share `config.yml` or commit it to a public repository.
- The plugin never writes webhook URLs to the log.

## Building from Source

```bash
mvn clean package
```

The output is `target/CorthonCore-26.2.1.jar`. The build requires JDK 25.

## Project Layout

```
src/main/java/com/corthon/core/
├── CorthonCore.java          # main plugin class
├── commands/                 # all commands
├── database/                 # SQLite, migrations, DAOs
├── discord/                  # Discord webhooks and live status
├── gui/                      # GUI menus
├── lang/                     # lang.yml loader
├── listeners/                # player, GUI, Discord, and maintenance events
├── managers/                 # teleport, warps, locations, progress, rewards,
│                             # announcements, maintenance, schedules, features
├── model/                    # data records
└── utils/                    # helpers
```

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## License

This project is licensed under the [MIT License](LICENSE).
