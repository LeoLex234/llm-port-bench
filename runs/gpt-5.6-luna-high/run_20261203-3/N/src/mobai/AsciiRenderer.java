package mobai;

/** Draws the map with entities on top, for debugging output. */
public final class AsciiRenderer {
    private AsciiRenderer() {
    }

    private static char symbol(Entity e) {
        if (e instanceof Player) {
            return ((Player) e).getMode() == GameMode.SURVIVAL ? 'P' : 'p';
        }
        if (e instanceof SkeletonBoss) {
            return 'S';
        }
        if (e instanceof CreeperBoss) {
            return 'C';
        }
        if (e instanceof SpiderQueen) {
            return 'Q';
        }
        if (e instanceof WraithBoss) {
            return 'W';
        }
        if (e instanceof Zombie) {
            return 'Z';
        }
        if (e instanceof Guard) {
            return 'G';
        }
        if (e instanceof Villager) {
            return 'V';
        }
        return '?';
    }

    public static String render(GridWorld world) {
        char[][] grid = new char[world.getDepth()][world.getWidth()];
        for (int z = 0; z < world.getDepth(); z++) {
            for (int x = 0; x < world.getWidth(); x++) {
                char t = world.tileAt(x, z);
                boolean marker = Character.isLetter(t) && t != 'G' && t != 'D' && t != 'X';
                grid[z][x] = marker ? '.' : t;
            }
        }
        for (Entity e : world.getEntities()) {
            if (e.isAlive() && world.inBounds(e.getCell().x(), e.getCell().z())) {
                grid[e.getCell().z()][e.getCell().x()] = symbol(e);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (char[] row : grid) {
            sb.append(new String(row)).append('\n');
        }
        return sb.toString();
    }

    public static String summary(GridWorld world) {
        int mobs = world.getEntitiesOfType(Mob.class).size();
        int players = world.getEntitiesOfType(Player.class).size();
        return "t=" + world.getTime() + " mobs=" + mobs + " players=" + players;
    }
}
