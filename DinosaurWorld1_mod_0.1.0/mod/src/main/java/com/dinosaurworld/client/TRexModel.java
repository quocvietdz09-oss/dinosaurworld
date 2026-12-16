package com.dinosaurworld.client;

import com.dinosaurworld.DinosaurWorld;
import com.dinosaurworld.entity.BiomePalette;
import com.dinosaurworld.entity.GrowthStage;
import com.dinosaurworld.entity.TRex;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.base.GeoRenderState;

/** Chon model theo tuoi va texture theo palette biome. */
public class TRexModel extends GeoModel<TRex> {
    static final DataTicket<GrowthStage> STAGE = DataTicket.create("dinosaurworld_stage", GrowthStage.class);
    static final DataTicket<BiomePalette> PALETTE = DataTicket.create("dinosaurworld_palette", BiomePalette.class);

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(DinosaurWorld.MODID, path);
    }

    @Override
    public ResourceLocation getModelResource(GeoRenderState state) {
        return id("entity/trex_" + state.getGeckolibData(STAGE).id);
    }

    @Override
    public ResourceLocation getTextureResource(GeoRenderState state) {
        return id("textures/entity/trex/trex_" + state.getGeckolibData(STAGE).id + "_"
                + state.getGeckolibData(PALETTE).id() + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(TRex rex) {
        return id("entity/trex_" + rex.stage().id);
    }
}
