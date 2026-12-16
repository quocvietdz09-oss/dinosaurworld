package com.dinosaurworld.client;

import com.dinosaurworld.entity.TRex;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class TRexRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<TRex, R> {
    public TRexRenderer(EntityRendererProvider.Context context) {
        super(context, new TRexModel());
        this.shadowRadius = 1.8F;
    }

    @Override
    public void addRenderData(TRex rex, Void unused, R state, float partialTick) {
        state.addGeckolibData(TRexModel.STAGE, rex.stage());
        state.addGeckolibData(TRexModel.PALETTE, rex.palette());
    }

    /** Model dai 13 m, lon hon hitbox: noi rong vung culling de khong bi bien mat o mep man hinh. */
    @Override
    protected AABB getBoundingBoxForCulling(TRex rex) {
        return super.getBoundingBoxForCulling(rex).inflate(7, 2, 7);
    }
}
