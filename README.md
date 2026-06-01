# Dimension Tickrate

NeoForge 1.21.1 server-side mod that stores and applies independent target TPS values per dimension.

## Installation

Install this mod on the dedicated server. Clients do not need to install it.

For single-player or LAN worlds, install it in the local client because Minecraft runs an integrated server.

## Commands

All commands require permission level 2 or higher.

```mcfunction
/tickrate set <dimension> <value>
/tickrate get <dimension>
/tickrate list
/tickrate reset <dimension>
```

Examples:

```mcfunction
/tickrate set minecraft:overworld 20
/tickrate set ad_astra:moon 5
/tickrate set ad_astra:mars 10
```

`value` is the target TPS for that dimension and is clamped by Brigadier to `1..20`. `20` is vanilla speed, `10` is half speed, and `5` is quarter speed. Unconfigured dimensions tick normally and are not throttled.

## Behavior

The mod keeps separate tick counters for every configured `ResourceKey<Level>`. Unconfigured dimensions are ignored by the Mixin and run exactly as vanilla. A configured dimension uses a small credit accumulator to run full `ServerLevel.tick` calls at the requested average TPS:

```java
tickCredits += targetTps
if (tickCredits >= 20) {
    tickCredits -= 20
    runFullDimensionTick()
}
```

Skipped dimension ticks cancel the full `ServerLevel.tick` call via Mixin, which throttles normal block, fluid, entity, and player processing for that dimension only. Players in skipped dimensions are ticked at a small keepalive interval so they are not left completely inert between full dimension ticks.

Settings are saved in world persistent data under the overworld data storage and survive server restarts.

## Build

```powershell
./gradlew build
```

The built jar is written to `build/libs/`.

## Download

The latest built jar committed with this repository is available at:

`release/dimensiontickrate-1.0.0.jar`

## License

MIT. The original NeoForge MDK template license is kept in `TEMPLATE_LICENSE.txt`.
