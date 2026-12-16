package com.dinosaurworld.entity.ai;

import com.dinosaurworld.entity.TRex;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

/** Con non di theo T-Rex truong thanh cung Family ID. */
public class FollowParentGoal extends Goal {
    private final TRex child;
    @Nullable private TRex parent;
    private int repath;

    public FollowParentGoal(TRex child) {
        this.child = child;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!child.isJuvenile() || child.tickCount % 20 != 0) return false;
        parent = child.level().getEntitiesOfClass(TRex.class, child.getBoundingBox().inflate(32),
                        t -> !t.isJuvenile() && t.familyId().equals(child.familyId()))
                .stream().min(Comparator.comparingDouble(child::distanceToSqr)).orElse(null);
        return parent != null && child.distanceToSqr(parent) > 36;
    }

    @Override
    public boolean canContinueToUse() {
        return parent != null && parent.isAlive() && child.isJuvenile() && child.distanceToSqr(parent) > 25;
    }

    @Override public void start() { repath = 0; }

    @Override
    public void tick() {
        if (--repath <= 0) {
            repath = adjustedTickDelay(10);
            child.getNavigation().moveTo(parent, 1.2);
        }
    }

    @Override public void stop() { parent = null; }
}
