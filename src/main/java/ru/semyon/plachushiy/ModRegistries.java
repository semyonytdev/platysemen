package ru.semyon.plachushiy;

public final class ModRegistries {
    private ModRegistries() {}

    public static void initialize() {
        ModEntityTypes.registerAttributes();
        HorrorEvents.register();
        RescueSystem.register();
        PlachushiySemyon.LOGGER.info("Сущность Семёна и ритуал зарегистрированы.");
    }
}
