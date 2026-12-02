package ru.semyon.plachushiy;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlachushiySemyon implements ModInitializer {
    public static final String MOD_ID = "plachushiy_semyon";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final SoundEvent ATLANTIS_MUSIC = Registry.register(
            BuiltInRegistries.SOUND_EVENT,
            id("menu_atlantis"),
            SoundEvent.createVariableRangeEvent(id("menu_atlantis"))
    );

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        LOGGER.info("Плачущий Семён: основа мода загружена.");
        ModRegistries.initialize();
    }
}
