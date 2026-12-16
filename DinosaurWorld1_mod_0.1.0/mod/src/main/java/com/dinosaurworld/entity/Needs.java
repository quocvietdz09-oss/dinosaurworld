package com.dinosaurworld.entity;

/** Nhu cau sinh ton (0..100). Java thuan, khong phu thuoc Minecraft nen kiem thu rieng duoc. */
public final class Needs {
    public float hunger = 80, thirst = 80, stamina = 100, socialBond = 50, territoryConfidence = 50;

    /** Goi moi giay (20 tick). */
    public void tickSecond(boolean running, boolean sleeping, boolean familyNear, boolean atHome) {
        hunger = clamp(hunger - (sleeping ? 0.03F : 0.08F));
        thirst = clamp(thirst - (sleeping ? 0.04F : 0.11F));
        stamina = clamp(stamina + (sleeping ? 2.0F : running ? -2.5F : 0.6F));
        socialBond = clamp(socialBond + (familyNear ? 0.2F : -0.05F));
        territoryConfidence = clamp(territoryConfidence + (atHome ? 0.1F : -0.1F));
    }

    public boolean hungry() { return hunger < 50; }
    public boolean thirsty() { return thirst < 45; }
    public boolean exhausted() { return stamina < 20; }
    public boolean starving() { return hunger <= 0 || thirst <= 0; }

    public static float clamp(float v) {
        return Math.max(0, Math.min(100, v));
    }
}
