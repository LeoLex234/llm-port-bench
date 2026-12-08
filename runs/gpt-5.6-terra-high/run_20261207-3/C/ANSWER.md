# Plasma heat-rule corrections

I changed only incorrect numeric constants in `PlasmaHeatRules.java`, matching the
decompiled 1.12.2 source of truth.

| Constant | Change | Original evidence |
|---|---:|---|
| `SWORD_MAX_HEAT` | `25.0F` → `20.0F` | `ItemPlasmaSword.java:31` — `max_heat = 20.0F` |
| `AXE_MAX_HEAT` | `20.0F` → `50.0F` | `ItemPlasmaAxe.java:32` — `max_heat = 50.0F` |
| `SWORD_BLOCK_HEAT` | `0.5F` → `1.5F` | `ItemPlasmaSword.java:121` — block-break heat adds `1.5F` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaPickaxe.java:116` — block-break heat adds `0.5F` |
| `AXE_BLOCK_HEAT` | `1.5F` → `0.5F` | `ItemPlasmaAxe.java:115` — block-break heat adds `0.5F` |
| `COOL_PER_STEP` | `0.5F` → `0.2F` | `ItemPlasmaSword.java:73` — inventory-tick cooling subtracts `0.2F` |
| `COOL_INTERVAL_TICKS` | `40` → `20` | `ItemPlasmaSword.java:71` — cooling runs when `ticksExisted % 20 == 0` |

No originals were modified. The existing hit-heat constants and `PICKAXE_MAX_HEAT`
already matched their corresponding original values.

## Checks

No Gradle commands, compilation, or tests were run, as requested. I did not identify
any remaining uncertainty in the mapped constants.
