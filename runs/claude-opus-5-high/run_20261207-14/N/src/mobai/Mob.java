package mobai;

import java.util.Random;

/** A hostile creature driven by a goal selector (what to do) and a target selector (whom to fight). */
public abstract class Mob extends Entity {
    protected final GoalSelector goalSelector = new GoalSelector();
    protected final GoalSelector targetSelector = new GoalSelector();
    private final Navigation navigation;
    private final Random random;
    private final double followRange;
    private final float attackDamage;
    private final ThreatTable threat = new ThreatTable();
    private Entity target;
    private Entity lastHurtBy;
    private boolean stationary;
    private int attackCooldown;

    protected Mob(GridWorld world, String name, Cell cell, float health, long seed, double followRange,
                  float attackDamage) {
        super(world, name, cell, health);
        this.random = new Random(seed);
        this.followRange = followRange;
        this.attackDamage = attackDamage;
        this.navigation = createNavigation();
    }

    protected Navigation createNavigation() {
        return new Navigation(this, world);
    }

    /** Whether the mob may open doors (and therefore walk through them). */
    public boolean canOpenDoors() {
        return true;
    }

    public boolean canStandOn(Cell c) {
        return world.isWalkable(c) && (!world.isDoor(c.x(), c.z()) || canOpenDoors());
    }

    public Navigation getNavigation() {
        return navigation;
    }

    public GoalSelector getGoalSelector() {
        return goalSelector;
    }

    public GoalSelector getTargetSelector() {
        return targetSelector;
    }

    public double getFollowRange() {
        return followRange;
    }

    public float getAttackDamage() {
        return attackDamage;
    }

    public Entity getTarget() {
        return target;
    }

    public void setTarget(Entity target) {
        this.target = target;
    }

    public ThreatTable getThreat() {
        return threat;
    }

    public Entity getLastHurtBy() {
        return lastHurtBy;
    }

    public boolean isStationary() {
        return stationary;
    }

    /** A stationary mob never wanders on its own (it still chases a target). */
    public void setStationary(boolean stationary) {
        this.stationary = stationary;
    }

    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    public boolean canSee(Entity other) {
        return LineOfSight.canSee(world, getCell(), other.getCell());
    }

    public boolean tryAttackCooldown() {
        if (attackCooldown > 0) {
            return false;
        }
        attackCooldown = 20;
        return true;
    }

    @Override
    public boolean hurt(Entity attacker, float amount) {
        boolean hit = super.hurt(attacker, amount);
        if (hit && attacker != null && attacker != this) {
            lastHurtBy = attacker;
            threat.add(attacker, amount);
        }
        return hit;
    }

    @Override
    public void tick() {
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        targetSelector.tick();
        goalSelector.tick();
        navigation.tick();
        if (canOpenDoors()) {
            world.getDoors().openAround(getCell());
        }
    }
}
