# Answer

Corrected the numeric heat rules in `PlasmaHeatRules.java`. The original files remain unchanged.

| Changed constant | Original value -> corrected value | Original source line |
|---|---:|---|
| `SWORD_MAX_HEAT` | `25.0F` -> `20.0F` | `ItemPlasmaSword.java:31` - `private static float max_heat = 20.0F;` |
| `AXE_MAX_HEAT` | `20.0F` -> `50.0F` | `ItemPlasmaAxe.java:32` - `private static float max_heat = 50.0F;` |
| `SWORD_BLOCK_HEAT` | `0.5F` -> `1.5F` | `ItemPlasmaSword.java:121` - `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 1.5F);` |
| `PICKAXE_BLOCK_HEAT` | `1.5F` -> `0.5F` | `ItemPlasmaPickaxe.java:116` - `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `AXE_BLOCK_HEAT` | `1.5F` -> `0.5F` | `ItemPlasmaAxe.java:115` - `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) + 0.5F);` |
| `COOL_PER_STEP` | `0.5F` -> `0.2F` | `ItemPlasmaSword.java:73` - `stack.func_77978_p().func_74776_a(heat, stack.func_77978_p().func_74760_g(heat) - 0.2F);` |
| `COOL_INTERVAL_TICKS` | `40` -> `20` | `ItemPlasmaSword.java:71` - `if (entity.field_70173_aa % 20 == 0 && stack.func_77978_p() != null && stack.func_77978_p().func_74764_b(heat)) {` |

No compilation or tests were run, as requested.