package com.dinosaurworld.entity;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * STRICT BIOME COLOR SYSTEM: mau chi duoc chon mot lan khi ca the sinh ra, sau do luu lai va khong doi.
 * Tam thoi anh xa tu biome vanilla; khi co biome tien su rieng thi sua ham from().
 */
public enum BiomePalette {
    RAINFOREST, PLAINS, SWAMP, VOLCANIC, CONIFER, COAST;

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public static BiomePalette byIndex(int i) {
        return values()[Math.floorMod(i, values().length)];
    }

    public static BiomePalette from(Holder<Biome> biome) {
        String path = biome.unwrapKey().map(key -> key.location().getPath()).orElse("");
        if (path.contains("jungle")) return RAINFOREST;
        if (path.contains("swamp")) return SWAMP;
        if (path.contains("badlands") || path.contains("windswept") || path.contains("basalt")) return VOLCANIC;
        if (path.contains("taiga") || path.contains("grove")) return CONIFER;
        if (path.contains("beach") || path.contains("ocean") || path.contains("shore")) return COAST;
        if (biome.is(Biomes.FOREST) || biome.is(Biomes.DARK_FOREST)) return CONIFER;
        return PLAINS;
    }
}
