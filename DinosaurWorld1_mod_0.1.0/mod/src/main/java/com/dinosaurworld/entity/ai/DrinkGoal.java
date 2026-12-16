package com.dinosaurworld.entity.ai;

import com.dinosaurworld.entity.Needs;
import com.dinosaurworld.entity.TRex;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

/** Khi khat: tim nuoc gan do, di toi bo, uong. */
public class DrinkGoal extends Goal {
    private final TRex rex;
    @Nullable private BlockPos water;
    private int drinking, travel, cooldown;

    public DrinkGoal(TRex rex) {
        this.rex = rex;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown-- > 0 || !rex.needs.thirsty() || rex.getTarget() != null) return false;
        cooldown = 100; // quet block khong qua thuong xuyen
        water = BlockPos.findClosestMatch(rex.blockPosition(), 16, 4,
                p -> rex.level().getFluidState(p).is(FluidTags.WATER) && rex.level().getBlockState(p.above()).isAir())
                .orElse(null);
        return water != null;
    }

    @Override
    public void start() {
        drinking = 0;
        travel = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return water != null && rex.getTarget() == null && drinking < 100 && travel < 400;
    }

    @Override
    public void tick() {
        double reach = rex.getBbWidth() + 2.5;
        if (rex.distanceToSqr(water.getX() + 0.5, rex.getY(), water.getZ() + 0.5) > reach * reach) {
            travel++;
            if (travel % 20 == 1) rex.getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 1.0);
            return;
        }
        rex.getNavigation().stop();
        rex.getLookControl().setLookAt(water.getX() + 0.5, water.getY(), water.getZ() + 0.5);
        rex.setActivity(TRex.Activity.DRINK);
        if (++drinking >= 100) rex.needs.thirst = Needs.clamp(rex.needs.thirst + 60);
    }

    @Override
    public void stop() {
        water = null;
        if (rex.activity() == TRex.Activity.DRINK) rex.setActivity(TRex.Activity.NORMAL);
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }
}
