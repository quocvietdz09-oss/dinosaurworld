package com.dinosaurworld;

import com.dinosaurworld.entity.TRex;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(DinosaurWorld.MODID)
public class DinosaurWorld {
    public static final String MODID = "dinosaurworld";

    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<TRex>> TREX = ENTITIES.registerEntityType(
            "trex", TRex::new, MobCategory.CREATURE, builder -> builder.sized(2.8F, 4.8F).clientTrackingRange(12));

    public static final DeferredItem<SpawnEggItem> TREX_EGG = ITEMS.registerItem(
            "trex_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(TREX.get())));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.dinosaurworld"))
                    .icon(() -> TREX_EGG.get().getDefaultInstance())
                    .displayItems((params, out) -> out.accept(TREX_EGG.get()))
                    .build());

    public DinosaurWorld(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        bus.addListener(DinosaurWorld::attributes);
        bus.addListener(DinosaurWorld::spawnPlacements);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(TREX.get(), TRex.createAttributes().build());
    }

    private static void spawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(TREX.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                TRex::canSpawnHere, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
