package ru.semyon.plachushiy.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import ru.semyon.plachushiy.ModEntityTypes;
import ru.semyon.plachushiy.PlachushiySemyon;
import ru.semyon.plachushiy.client.model.SemenModel;
import ru.semyon.plachushiy.client.render.SemenRenderer;

public final class PlachushiySemyonClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(SemenModel.LAYER_LOCATION, SemenModel::createBodyLayer);
        EntityRendererRegistry.register(ModEntityTypes.SEMEN, SemenRenderer::new);
        MusicPlayer.initialize();
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((minecraft, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
                net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(net.minecraft.client.gui.components.Button.builder(
                        net.minecraft.network.chat.Component.literal("Плеер Atlantis"),
                        button -> minecraft.setScreen(new MusicSettingsScreen(screen)))
                    .bounds(scaledWidth / 2 - 100, scaledHeight - 52, 200, 20).build());
            }
        });
        PlachushiySemyon.LOGGER.info("Модель и рендерер Плачущего Семёна зарегистрированы.");
    }
}
