package com.dinosaurworld.entity;

import com.dinosaurworld.entity.ai.DrinkGoal;
import com.dinosaurworld.entity.ai.FollowParentGoal;
import com.dinosaurworld.entity.ai.RestGoal;
import com.dinosaurworld.entity.ai.WarnIntruderGoal;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animatable.processing.AnimationController;
import software.bernie.geckolib.animatable.processing.AnimationTest;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class TRex extends PathfinderMob implements GeoEntity {
    /** Hanh dong dong bo sang client de chon animation lap. */
    public enum Activity { NORMAL, SLEEP, DRINK, EAT, GUARD }

    private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(TRex.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PALETTE = SynchedEntityData.defineId(TRex.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTIVITY = SynchedEntityData.defineId(TRex.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_RUNNING = SynchedEntityData.defineId(TRex.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HUNGRY = SynchedEntityData.defineId(TRex.class, EntityDataSerializers.BOOLEAN);

    private static RawAnimation loop(String name) { return RawAnimation.begin().thenLoop("animation.trex." + name); }
    private static RawAnimation once(String name) { return RawAnimation.begin().thenPlay("animation.trex." + name); }

    private static final RawAnimation IDLE = loop("idle"), WALK = loop("walk"), RUN = loop("run"), SWIM = loop("swim"),
            SLEEP = loop("sleep"), EAT = loop("eat"), DRINK = loop("drink"), GUARD = loop("nest_guard"),
            HUNT = loop("hunt"), FOLLOW = loop("parent_follow");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    public final Needs needs = new Needs();
    private int age = GrowthStage.ADULT_AGE;
    private UUID familyId = UUID.randomUUID();
    @Nullable private BlockPos home;
    private float aggression = 0.5F;
    private int eatingTicks;

    public TRex(EntityType<? extends TRex> type, Level level) {
        super(type, level);
        entityData.set(DATA_STAGE, GrowthStage.ADULT.ordinal());
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, GrowthStage.ADULT.health)
                .add(Attributes.MOVEMENT_SPEED, GrowthStage.ADULT.speed)
                .add(Attributes.ATTACK_DAMAGE, GrowthStage.ADULT.damage)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    /** Spawn tu nhien: tren co/dat/cat, du sang, va hiem. */
    public static boolean canSpawnHere(EntityType<TRex> type, LevelAccessor level, EntitySpawnReason reason,
                                       BlockPos pos, RandomSource random) {
        var below = level.getBlockState(pos.below());
        boolean ground = below.is(BlockTags.DIRT) || below.is(BlockTags.SAND) || below.is(BlockTags.TERRACOTTA);
        return ground && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.45, true) {
            @Override
            public boolean canUse() { return !isJuvenile() && super.canUse(); }
        });
        goalSelector.addGoal(2, new WarnIntruderGoal(this));
        goalSelector.addGoal(3, new DrinkGoal(this));
        goalSelector.addGoal(4, new RestGoal(this));
        goalSelector.addGoal(5, new FollowParentGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));

        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Animal.class, 20, true, false,
                (prey, level) -> !isJuvenile() && needs.hungry()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STAGE, GrowthStage.ADULT.ordinal());
        builder.define(DATA_PALETTE, BiomePalette.PLAINS.ordinal());
        builder.define(DATA_ACTIVITY, Activity.NORMAL.ordinal());
        builder.define(DATA_RUNNING, false);
        builder.define(DATA_HUNGRY, false);
    }

    public GrowthStage stage() { return GrowthStage.values()[entityData.get(DATA_STAGE)]; }
    public BiomePalette palette() { return BiomePalette.byIndex(entityData.get(DATA_PALETTE)); }
    public Activity activity() { return Activity.values()[entityData.get(DATA_ACTIVITY)]; }
    public void setActivity(Activity activity) { entityData.set(DATA_ACTIVITY, activity.ordinal()); }
    public boolean isJuvenile() { return stage() == GrowthStage.JUVENILE; }
    public UUID familyId() { return familyId; }
    @Nullable public BlockPos home() { return home; }
    public float aggression() { return aggression; }
    @Override public boolean isBaby() { return isJuvenile(); }

    /** Dat tuoi va cap nhat chi so, kich thuoc theo giai doan. */
    public void setAge(int newAge) {
        this.age = newAge;
        GrowthStage next = GrowthStage.fromAge(newAge);
        if (next != stage()) {
            float ratio = getHealth() / getMaxHealth();
            entityData.set(DATA_STAGE, next.ordinal());
            applyStage(next);
            setHealth(getMaxHealth() * ratio);
        }
    }

    private void applyStage(GrowthStage s) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(s.health);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(s.speed);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(s.damage);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STAGE.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        // Co the duoc goi trong constructor cua Entity, truoc khi entityData san sang.
        if (entityData == null) return super.getDefaultDimensions(pose);
        GrowthStage s = stage();
        return EntityDimensions.scalable(s.width, s.height);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, @Nullable SpawnGroupData data) {
        entityData.set(DATA_PALETTE, BiomePalette.from(level.getBiome(blockPosition())).ordinal());
        home = blockPosition();
        aggression = 0.2F + random.nextFloat() * 0.8F;
        // Spawn tu nhien va trung spawn: phan lon la truong thanh.
        float roll = random.nextFloat();
        int startAge = roll < 0.6F ? GrowthStage.ADULT_AGE : roll < 0.8F ? GrowthStage.ADOLESCENT_AGE : 0;
        this.age = startAge;
        entityData.set(DATA_STAGE, GrowthStage.fromAge(startAge).ordinal());
        applyStage(stage());
        setHealth(getMaxHealth());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (age < GrowthStage.ADULT_AGE) setAge(age + 1);

        LivingEntity target = getTarget();
        entityData.set(DATA_RUNNING, target != null && getNavigation().isInProgress());

        if (eatingTicks > 0 && --eatingTicks == 0 && activity() == Activity.EAT) setActivity(Activity.NORMAL);

        if (tickCount % 20 == 0) {
            entityData.set(DATA_HUNGRY, needs.hungry());
            boolean familyNear = !level.getEntitiesOfClass(TRex.class, getBoundingBox().inflate(16),
                    other -> other != this && other.familyId.equals(familyId)).isEmpty();
            boolean atHome = home != null && home.closerThan(blockPosition(), 48);
            needs.tickSecond(entityData.get(DATA_RUNNING), activity() == Activity.SLEEP, familyNear, atHome);
            if (needs.starving() && tickCount % 200 == 0) hurtServer(level, damageSources().starve(), 2);
            else if (!needs.hungry() && getHealth() < getMaxHealth() && tickCount % 100 == 0) heal(2);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        triggerAnim("actions", "bite");
        return super.doHurtTarget(level, target);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim, DamageSource source) {
        needs.hunger = Needs.clamp(needs.hunger + 40);
        eatingTicks = 100;
        setActivity(Activity.EAT);
        return super.killedEntity(level, victim, source);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && activity() != Activity.NORMAL) setActivity(Activity.NORMAL);
        return hurt;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("DinoAge", age);
        out.putInt("Palette", entityData.get(DATA_PALETTE));
        out.putString("Family", familyId.toString());
        out.putFloat("Aggression", aggression);
        out.putFloat("Hunger", needs.hunger);
        out.putFloat("Thirst", needs.thirst);
        out.putFloat("Stamina", needs.stamina);
        out.putFloat("SocialBond", needs.socialBond);
        out.putFloat("Territory", needs.territoryConfidence);
        if (home != null) out.putLong("Home", home.asLong());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        age = in.getIntOr("DinoAge", GrowthStage.ADULT_AGE);
        entityData.set(DATA_PALETTE, in.getIntOr("Palette", BiomePalette.PLAINS.ordinal()));
        in.getString("Family").ifPresent(s -> familyId = UUID.fromString(s));
        aggression = in.getFloatOr("Aggression", 0.5F);
        needs.hunger = in.getFloatOr("Hunger", 80);
        needs.thirst = in.getFloatOr("Thirst", 80);
        needs.stamina = in.getFloatOr("Stamina", 100);
        needs.socialBond = in.getFloatOr("SocialBond", 50);
        needs.territoryConfidence = in.getFloatOr("Territory", 50);
        in.getLong("Home").ifPresent(v -> home = BlockPos.of(v));
        float health = getHealth();
        entityData.set(DATA_STAGE, GrowthStage.fromAge(age).ordinal());
        applyStage(stage());
        setHealth(in.getFloatOr("Health", health));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<TRex>("main", 6, this::mainAnimation));
        controllers.add(new AnimationController<TRex>("actions", 2, test -> PlayState.STOP)
                .triggerableAnim("bite", once("bite"))
                .triggerableAnim("roar", once("roar"))
                .triggerableAnim("warning_roar", once("warning_roar")));
    }

    private PlayState mainAnimation(AnimationTest<TRex> test) {
        if (isInWater()) return test.setAndContinue(SWIM);
        switch (activity()) {
            case SLEEP: return test.setAndContinue(SLEEP);
            case DRINK: return test.setAndContinue(DRINK);
            case EAT: return test.setAndContinue(EAT);
            case GUARD: return test.setAndContinue(GUARD);
            default: break;
        }
        if (test.isMoving()) {
            if (entityData.get(DATA_RUNNING)) return test.setAndContinue(isJuvenile() ? FOLLOW : RUN);
            return test.setAndContinue(isJuvenile() ? FOLLOW : entityData.get(DATA_HUNGRY) ? HUNT : WALK);
        }
        return test.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
