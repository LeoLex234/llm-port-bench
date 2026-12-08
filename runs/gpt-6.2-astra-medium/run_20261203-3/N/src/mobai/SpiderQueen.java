package mobai;

/** Spider queen: needs to see the player but does not care whether she can walk to them (she shoots webs). */
public class SpiderQueen extends Mob {
    public SpiderQueen(GridWorld world, Cell cell, long seed) {
        super(world, "SpiderQueen", cell, 90, seed, 16, 3);
        goalSelector.add(1, new MeleeAttackGoal(this));
        goalSelector.add(5, new RandomStrollGoal(this, 5));
        targetSelector.add(1, new HurtByTargetGoal(this));
        targetSelector.add(2, new NearestAttackableTargetGoal<>(this, Player.class, true, false));
    }
}
