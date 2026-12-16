package com.dinosaurworld.entity;

/** Ba giai doan phat trien. Chi so o day de chinh can bang game. */
public enum GrowthStage {
    JUVENILE("juvenile", 0.75F, 1.4F, 30, 0.30, 3),
    ADOLESCENT("adolescent", 1.6F, 3.0F, 90, 0.28, 10),
    ADULT("adult", 2.8F, 4.8F, 200, 0.25, 20);

    /** Tuoi (tick) khi chuyen giai doan: 2 va 5 ngay Minecraft. */
    public static final int ADOLESCENT_AGE = 48_000;
    public static final int ADULT_AGE = 120_000;

    public final String id;
    public final float width, height;
    public final double health, speed, damage;

    GrowthStage(String id, float width, float height, double health, double speed, double damage) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.health = health;
        this.speed = speed;
        this.damage = damage;
    }

    public static GrowthStage fromAge(int age) {
        return age >= ADULT_AGE ? ADULT : age >= ADOLESCENT_AGE ? ADOLESCENT : JUVENILE;
    }
}
