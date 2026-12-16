# Lextion Tagger

A deliberately tiny Fabric client mod that shows Lextion Tiers next to player
names.

```text
HT1 | Ooh_Netiyiy
```

- Client-side only
- No Fabric API dependency
- No config GUI, keybind, search screen, update checker, or bundled icons
- Batched bulk lookups (one request per lobby, not per player)
- Tags in the tab list and above heads; HT tiers bold, top-10 rank shown
- Uses your lextion.xyz profile-card accent color when set
- Config hot-reloads; edit it without restarting
- UUID-based, so Minecraft name changes do not break the tag
- Fabric only

## Supported versions

The project uses [Stonecutter](https://stonecutter.kikugie.dev/) to build both
targets from one source tree:

- `1.21.11`
- `26.1`
- `26.1.1`
- `26.1.2`
- `26.2`
- `26.3`
- `26.4`

## Config

On first launch it writes `config/lextion-tagger.json`:

```json
{
  "enabled": true,
  "mode": "best",
  "tabList": true,
  "showRank": true,
  "showPeak": true,
  "useCardColor": true
}
```

Set `mode` to a mode slug such as `mace`, `sword`, `vanilla`, `axe`, `smp`,
`diapot`, `nethpot`, or `uhc` to show that mode's tier instead of the best tier.

## API

The mod reads:

```text
POST https://lextion.xyz/api/minecraft/bulk   {"uuids": ["...", "..."]}
GET  https://lextion.xyz/api/minecraft/{uuid}
```

Example response:

```json
{
  "uuid": "40d8948b5d4f439da97b83dd1fb10c80",
  "name": "24hourforpvp",
  "best": "LT3",
  "points": 6,
  "tiers": {
    "mace": "LT4",
    "sword": "LT4",
    "vanilla": "LT3"
  }
}
```

## Build

In Minecraft 1.21.11 and 26.4, the project needs Java 21 for the older target and
Java 25 for 26.x. The GitHub Actions workflow installs both and builds each
target with one Gradle worker.

```bash
./gradlew buildAndCollect --no-daemon --max-workers=1
```

Set the active Stonecutter target by editing the first line of
`stonecutter.gradle.kts` or use the generated Gradle tasks.

## License

MIT. See [LICENSE](LICENSE).
