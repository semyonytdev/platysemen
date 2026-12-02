package ru.semyon.plachushiy;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntityTypes {
    public static final ResourceKey<EntityType<?>> SEMEN_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, PlachushiySemyon.id("semen"));

    public static final EntityType<SemenEntity> SEMEN = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            SEMEN_KEY,
            EntityType.Builder.<SemenEntity>of(SemenEntity::new, MobCategory.MONSTER)
                    .sized(0.85F, 2.65F)
                    .build(SEMEN_KEY)
    );

    private ModEntityTypes() {}

    public static void registerAttributes() {
        FabricDefaultAttributeRegistry.register(SEMEN, SemenEntity.createAttributes());
    }
}
