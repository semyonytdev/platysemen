package ru.semyon.plachushiy;

/**
 * Central registration entrypoint for gameplay systems.
 */
public final class ModRegistries {
    private ModRegistries() {}

    public static void initialize() {
        HorrorEvents.register();
        PlachushiySemyon.LOGGER.info("Игровые системы Плачущего Семёна зарегистрированы.");
    }
}
