# Answer

Changed constants and the original 1.12.2 lines that prove their values:

- `AXE_MAX_HEAT`: changed to `50.0F`. `ItemPlasmaAxe.java:32` declares `private static float max_heat = 50.0F;`.
- `PICKAXE_HIT_HEAT`: changed to `0.5F`. `ItemPlasmaPickaxe.java:106` adds `0.5F` to heat in `func_77644_a` (hitEntity).
- `SWORD_BLOCK_HEAT`: changed to `1.5F`. `ItemPlasmaSword.java:121` adds `1.5F` to heat in `func_179218_a` (onBlockDestroyed).
- `AXE_BLOCK_HEAT`: changed to `0.5F`. `ItemPlasmaAxe.java:115` adds `0.5F` to heat in `func_179218_a` (onBlockDestroyed).

The originals also confirm the unchanged common cooling values: `ItemPlasmaAxe.java:72-74` cools every 20 ticks by `0.2F`.
