package io.github.cwagne17.grizzleheim.entity;

public enum BearAttack {
    // Priority order. If bash is unavailable, overhead can cover the same space.
    BASH("attack_bash", 8, 14, 5, 60, 0.6F, 1.75, 0.9, 0.50, 0.5),
    OVERHEAD("attack_overhead", 14, 24, 11, 0, 1.0F, 3.75, 0, 0.64, 1.9);

    static final int RECOVERY_TICKS = 10;

    public final String clip;
    final int impact;
    final int duration;
    final int commit;
    final int cooldown;
    final float damage;
    private final double reach;
    final double reachSquared;
    final double knockback;
    final double minimumFacingDot;
    private final double maximumRetreatLead;

    BearAttack(String clip, int impact, int duration, int commit, int cooldown, float damage,
               double reach, double knockback, double minimumFacingDot, double maximumRetreatLead) {
        this.clip = clip;
        this.impact = impact;
        this.duration = duration;
        this.commit = commit;
        this.cooldown = cooldown;
        this.damage = damage;
        this.reach = reach;
        this.maximumRetreatLead = maximumRetreatLead;
        this.reachSquared = reach * reach;
        this.knockback = knockback;
        this.minimumFacingDot = minimumFacingDot;
    }

    boolean catchesRetreat(double distanceSquared, double retreatPerTick) {
        double lead = Math.min(maximumRetreatLead, Math.max(0, retreatPerTick) * impact);
        double startDistance = reach - lead;
        return distanceSquared <= startDistance * startDistance;
    }
}
