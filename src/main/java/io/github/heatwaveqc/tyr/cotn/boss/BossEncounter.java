package io.github.heatwaveqc.tyr.cotn.boss;

import io.github.heatwaveqc.tyr.cotn.boss.BossPlan.Attack;
import java.util.function.Function;

/** One server mob's rotation. A phase change never redirects or shortens an announced cast. */
final class BossEncounter {
    private final BossPlan plan;
    private int phase;
    private int nextAttack;
    private long impact;
    private long ready;
    private long lastTick = Long.MIN_VALUE;
    private Cast pending;

    BossEncounter(BossPlan plan) {
        this.plan = plan;
    }

    /** Frozen footprint. Test each participant once even if several circles overlap. */
    record Cast(Attack attack, double x, double y, double z) {
        boolean hits(double feetX, double feetY, double feetZ) {
            if (Math.abs(feetY - y) > 2) return false;
            for (var circle : attack.circles()) {
                if (circle.contains(feetX - x, feetZ - z)) return true;
            }
            return false;
        }
    }

    /** A visible warning sample or the single impact of that same cast. */
    record Pulse(Cast cast, boolean strike) {}

    /** Called once per ticking server mob. A null aim means there is no eligible target yet. */
    Pulse tick(long now, double health, Function<Attack, Cast> aim) {
        if (now == lastTick) return null;
        // Never resume a partially shown warning after a gap in entity ticking.
        if (now != lastTick + 1) pending = null;
        lastTick = now;
        while (phase + 1 < plan.phases().size() && health <= plan.phases().get(phase + 1).health()) {
            phase++;
            nextAttack = 0;
        }
        if (pending != null) {
            if (now < impact) {
                return (impact - now) % 5 == 0 ? new Pulse(pending, false) : null;
            }
            Cast cast = pending;
            pending = null;
            ready = now + cast.attack().recovery();
            return new Pulse(cast, true);
        }
        if (now < ready) return null;
        var rotation = plan.phases().get(phase).rotation();
        Attack attack = rotation.get(nextAttack);
        pending = aim.apply(attack);
        if (pending == null) return null;
        nextAttack = (nextAttack + 1) % rotation.size();
        impact = now + attack.warning();
        return new Pulse(pending, false);
    }
}
