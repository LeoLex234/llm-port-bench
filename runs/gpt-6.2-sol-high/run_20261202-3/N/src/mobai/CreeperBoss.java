package mobai;

/** Creeper boss: needs to see the player; swells and explodes up close. */
public class CreeperBoss extends Mob {
    private final SwellGoal swell;

    public CreeperBoss(GridWorld world, Cell cell, long seed) {
        super(world, "CreeperBoss", cell, 80, seed, 16, 0);
        swell = new SwellGoal(this);
        goalSelector.add(1, swell);
        goalSelector.add(2, new MeleeAttackGoal(this));
        goalSelector.add(5, new RandomStrollGoal(this, 5));
        targetSelector.add(1, new HurtByTargetGoal(this));
        targetSelector.add(2, new NearestAttackableTargetGoal<>(this, Player.class, true, false));
    }

    public SwellGoal getSwell() {
        return swell;
    }
}
