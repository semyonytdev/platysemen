package ru.semyon.plachushiy.client;

import net.fabricmc.api.ClientModInitializer;
import ru.semyon.plachushiy.PlachushiySemyon;

public final class PlachushiySemyonClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PlachushiySemyon.LOGGER.info("Клиентская часть Плачущего Семёна загружена.");
    }
}
