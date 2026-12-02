package ru.semyon.plachushiy;

/**
 * Central registration entrypoint for items, entities, sounds and world content.
 * Feature registrations will be added in stages 2 and 3.
 */
public final class ModRegistries {
    private ModRegistries() {}

    public static void initialize() {
        PlachushiySemyon.LOGGER.info("Регистрационная система готова.");
    }
}
