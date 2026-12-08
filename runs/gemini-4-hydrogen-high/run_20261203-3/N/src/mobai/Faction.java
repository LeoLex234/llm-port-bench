package mobai;

/** Which creatures belong together. Mobs of the same faction never hurt each other on purpose. */
public class Faction {
    public enum Side { UNDEAD, ARACHNID, VILLAGE, PLAYER, NONE }

    public Side sideOf(Entity e) {
        if (e instanceof Player) {
            return Side.PLAYER;
        }
        if (e instanceof Villager || e instanceof Guard) {
            return Side.VILLAGE;
        }
        if (e instanceof SpiderQueen) {
            return Side.ARACHNID;
        }
        if (e instanceof Zombie || e instanceof SkeletonBoss || e instanceof Archer || e instanceof CreeperBoss
                || e instanceof WraithBoss) {
            return Side.UNDEAD;
        }
        return Side.NONE;
    }

    public boolean isFriendly(Entity a, Entity b) {
        Side sa = sideOf(a);
        Side sb = sideOf(b);
        if (sa == Side.NONE || sb == Side.NONE) {
            return false;
        }
        if (sa == sb) {
            return true;
        }
        return (sa == Side.PLAYER && sb == Side.VILLAGE) || (sa == Side.VILLAGE && sb == Side.PLAYER);
    }
}
