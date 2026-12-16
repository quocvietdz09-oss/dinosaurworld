package com.dinosaurworld.entity.ai;

import com.dinosaurworld.entity.TRex;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Lanh tho: canh bao nguoi la trong lanh tho; o lai qua lau hoac lai gan con non thi tan cong. */
public class WarnIntruderGoal extends Goal {
    private final TRex rex;
    @Nullable private Player intruder;
    private int ticks, cooldown;

    public WarnIntruderGoal(TRex rex) {
        this.rex = rex;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) { cooldown--; return false; }
        if (rex.isJuvenile() || rex.getTarget() != null || rex.home() == null) return false;
        Player p = rex.level().getNearestPlayer(rex, 20);
        if (p == null || p.isCreative() || p.isSpectator() || !rex.hasLineOfSight(p)) return false;
        if (!rex.home().closerThan(p.blockPosition(), 40)) return false;
        intruder = p;
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        rex.getNavigation().stop();
        rex.setActivity(TRex.Activity.GUARD);
        rex.triggerAnim("actions", "warning_roar");
    }

    @Override
    public boolean canContinueToUse() {
        return intruder != null && intruder.isAlive() && ticks < 100 && rex.getTarget() == null
                && rex.distanceToSqr(intruder) < 24 * 24;
    }

    @Override
    public void tick() {
        rex.getLookControl().setLookAt(intruder, 30, 30);
        boolean nearYoung = !rex.level().getEntitiesOfClass(TRex.class, intruder.getBoundingBox().inflate(6),
                t -> t.isJuvenile() && t.familyId().equals(rex.familyId())).isEmpty();
        // Ca the hung du va tu tin se phan ung nhanh hon.
        int patience = (int) (90 - 40 * rex.aggression() * (rex.needs.territoryConfidence / 100F));
        if (nearYoung || ++ticks > patience && rex.distanceToSqr(intruder) < 14 * 14) {
            rex.triggerAnim("actions", "roar");
            rex.setTarget(intruder);
        }
    }

    @Override
    public void stop() {
        intruder = null;
        cooldown = 200;
        if (rex.activity() == TRex.Activity.GUARD) rex.setActivity(TRex.Activity.NORMAL);
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }
}
