# Answer

Changed constants in `PlasmaHeatRules.java`:

- `SWORD_MAX_HEAT`: changed to `20.0F`; proven by `ItemPlasmaSword.java:31`: `private static float max_heat = 20.0F;`
- `AXE_MAX_HEAT`: changed to `50.0F`; proven by `ItemPlasmaAxe.java:32`: `private static float max_heat = 50.0F;`
- `SWORD_BLOCK_HEAT`: changed to `1.5F`; proven by `ItemPlasmaSword.java:121`: `... + 1.5F);`
- `PICKAXE_BLOCK_HEAT`: changed to `0.5F`; proven by `ItemPlasmaPickaxe.java:116`: `... + 0.5F);`
- `AXE_BLOCK_HEAT`: changed to `0.5F`; proven by `ItemPlasmaAxe.java:115`: `... + 0.5F);`
- `COOL_PER_STEP`: changed to `0.2F`; proven by the original inventory-tick logic in `ItemPlasmaSword.java:73`: `... - 0.2F);` (the axe and pickaxe use the same value).
- `COOL_INTERVAL_TICKS`: changed to `20`; proven by `ItemPlasmaSword.java:71`: `entity.field_70173_aa % 20 == 0` (the axe and pickaxe use the same interval).

No original `ItemPlasma*.java` file was modified. No Gradle commands, compilation, or tests were run, as instructed.
