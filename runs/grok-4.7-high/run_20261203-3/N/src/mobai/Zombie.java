package mobai;

/** Ordinary zombie: sees the player, chases, hits. */
public class Zombie extends Mob {
    public Zombie(GridWorld world, Cell cell, long seed) {
        super(world, "Zombie", cell, 20, seed, 12, 3);
        goalSelector.add(2, new MeleeAttackGoal(this));
        goalSelector.add(6, new RandomStrollGoal(this, 4));
        targetSelector.add(1, new HurtByTargetGoal(this));
        targetSelector.add(2, new NearestAttackableTargetGoal<>(this, Player.class, true, false));
        targetSelector.add(3, new HelpAlliesGoal(this));
    }
}
