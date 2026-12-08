package mcsim;

import java.util.ArrayList;
import java.util.List;

/** Text snapshot of a box of blocks: one "x,y,z=id:age" line per non-air block. */
public final class WorldSave {
    private WorldSave() {
    }

    private static BlockState byId(String id, int age) {
        switch (id) {
            case "stone": return Blocks.STONE;
            case "dirt": return Blocks.DIRT;
            case "grass": return Blocks.GRASS;
            case "farmland": return Blocks.FARMLAND;
            case "glass": return Blocks.GLASS;
            case "leaves": return Blocks.LEAVES;
            case "planks": return Blocks.PLANKS;
            case "torch": return Blocks.TORCH;
            case "lamp": return Blocks.LAMP_OFF;
            case "lamp_lit": return Blocks.LAMP_ON;
            case "solar_cell": return Blocks.SOLAR_CELL;
            case "sapling": return Blocks.SAPLING;
            case "fire": return Blocks.FIRE;
            case "wheat": return Blocks.wheat(age);
            default: throw new IllegalArgumentException("unknown block " + id);
        }
    }

    public static String save(World world, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        StringBuilder sb = new StringBuilder();
        for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int x = minX; x <= maxX; x++) {
                    BlockState s = world.getBlockState(new BlockPos(x, y, z));
                    if (!s.isAir()) {
                        sb.append(x).append(',').append(y).append(',').append(z).append('=').append(s.id())
                                .append(':').append(s.age()).append('\n');
                    }
                }
            }
        }
        return sb.toString();
    }

    /** Places every block of the snapshot. Returns the number of blocks placed. */
    public static int load(World world, String text) {
        List<String> lines = new ArrayList<>();
        for (String l : text.split("\n")) {
            if (!l.isBlank()) {
                lines.add(l);
            }
        }
        int placed = 0;
        for (String line : lines) {
            String[] kv = line.split("=");
            String[] xyz = kv[0].split(",");
            String[] block = kv[1].split(":");
            BlockPos pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
            if (world.setBlock(pos, byId(block[0], Integer.parseInt(block[1])))) {
                placed++;
            }
        }
        return placed;
    }
}
