# Boss encounters

Eclipse is an operator-started combat test. A mob keeps its ordinary health, AI, attacks and drops. CotN adds an independent attack rotation to that mob. The test has no ambient spawns, player research requirements or permanent changes to the mob.

## Try Eclipse

Use a flat, clear test area on a non-Peaceful server. Enable particles. Have a level 2 operator run the following commands near a survival player. The test husk has its ordinary AI disabled so the pattern is easy to observe.

```mcfunction
/summon minecraft:husk ~ ~ ~6 {NoAI:1b,PersistenceRequired:1b,Tags:["cotn_trial"]}
/cotn boss start @e[type=minecraft:husk,tag=cotn_trial,sort=nearest,limit=1] tyr_creatures_of_the_night:eclipse
```

1. Stand still until the first flame circle appears. Move more than 2.5 blocks from its center during the two-second warning. Blue flames mark impact at the original spot. The next attack is a row of three circles.
2. With a second survival player, stand together in the overlap between two circles. Each player should receive at most one hit from the cast. Repeat with one player outside. Creative and spectator players should never take part.
3. Reduce the husk to half health during a warning. The warned attack should finish on schedule. After its recovery the next attack is a cross. Move diagonally to escape. A shorter single circle follows.
4. Stop during a warning and check that no impact follows. Restart, then kill the husk during a warning and check again. Remove only your test husk if it survives.

```mcfunction
/cotn boss stop @e[type=minecraft:husk,tag=cotn_trial,sort=nearest,limit=1]
/kill @e[type=minecraft:husk,tag=cotn_trial,sort=nearest,limit=1]
```

## Author a plan

Copy [Eclipse](../src/main/resources/data/tyr_creatures_of_the_night/cotn_boss/eclipse.json) to `data/<namespace>/cotn_boss/<path>.json` in a server datapack. Run `/reload` and use `/cotn boss start <mob> <namespace>:<path>`. The command reads and validates the resource once. Stop and restart to apply edits. Starting twice on the same mob fails.

| Field | Meaning |
| --- | --- |
| `phases` | 1–16 entries. Start at `health` 1.0, then use strictly decreasing fractions down to 0.001. Healing never rewinds a phase. |
| `rotation` | 1–32 attacks that repeat in order. Crossing several thresholds selects the lowest reached phase for the next cast. |
| `warning_ticks`, `recovery_ticks` | 5–1200 ticks before impact, then 1–1200 ticks before another warning can begin. At normal speed 20 ticks equal one second. |
| `damage` | 0.01–10000 raw damage per player hit, attributed to the mob through normal combat handling. |
| `circles` | 1–8 circles per attack. Each has a radius of 0.5–8 blocks and optional world-axis offsets `x` and `z` from −16 to 16. Offsets default to zero. |

The nearest visible survival or adventure player within 24 blocks anchors the attack at their feet. With no target the rotation waits. Once warned, the circles stay fixed even if the target leaves. The server tests the feet of each eligible player in that dimension against the union of circles within two vertical blocks of the anchor. Walls do not block a committed ground effect. Use flat arenas because the circles do not follow terrain. Particle settings and latency can affect visibility.

## Implementation boundary

`BossPlan` decodes the resource. `BossEncounter` owns timing and one locked cast per mob. `BossEvents` handles operator commands, targeting, vanilla particles and damage. The unsaved NeoForge attachment lasts for the lifetime of the mob instance. Reloading the mob from disk or restarting the server ends the overlay. A gap in ticking discards an incomplete warning and requires a new one.

Each rotation schedules one attack at a time. Native mob attacks and other bosses can still overlap it. The circle sampler sends vanilla particles every five ticks. Measure multiplayer traffic before increasing pattern density. The prototype leaves natural spawns, rewards, movement and player spell progression to their respective systems.
