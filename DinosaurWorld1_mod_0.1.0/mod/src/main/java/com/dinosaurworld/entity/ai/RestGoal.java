package com.dinosaurworld.entity.ai;

import com.dinosaurworld.entity.TRex;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Ngu ban dem, hoac nghi khi kiet suc. */
public class RestGoal extends Goal {
    private final TRex rex;

    public RestGoal(TRex rex) {
        this.rex = rex;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private boolean wantsRest() {
        if (rex.getTarget() != null || rex.isInWater() || rex.hurtTime > 0) return false;
        long time = rex.level().getDayTime() % 24000;
        boolean night = time > 13000 && time < 23000;
        return rex.needs.exhausted() || (night && !rex.needs.hungry() && !rex.needs.thirsty());
    }

    @Override public boolean canUse() { return rex.onGround() && wantsRest(); }

    @Override
    public boolean canContinueToUse() {
        // Da nghi vi met thi nghi cho den khi hoi lai 60.
        return wantsRest() || (rex.needs.stamina < 60 && rex.getTarget() == null && rex.hurtTime == 0);
    }

    @Override
    public void start() {
        rex.getNavigation().stop();
        rex.setActivity(TRex.Activity.SLEEP);
    }

    @Override
    public void stop() {
        if (rex.activity() == TRex.Activity.SLEEP) rex.setActivity(TRex.Activity.NORMAL);
    }
}
