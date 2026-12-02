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
        PlachushiySemyon.LOGGER.info("Модель и рендерер Плачущего Семёна зарегистрированы.");
    }
}
