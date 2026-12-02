package ru.semyon.plachushiy.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SoundInstance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class MusicPlayer {
    private static boolean enabled = true;
    private static float volume = 0.70F;
    private static MenuMusicInstance current;

    private MusicPlayer() {}

    public static void initialize() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean shouldPlay = enabled && client.screen instanceof TitleScreen;
            if (shouldPlay) {
                if (current == null || !client.getSoundManager().isActive(current)) {
                    current = new MenuMusicInstance();
                    client.getSoundManager().play(current);
                }
            } else if (current != null) {
                client.getSoundManager().stop(current);
                current = null;
            }
        });
    }

    public static boolean isEnabled() { return enabled; }
    public static float getVolume() { return volume; }

    public static void setEnabled(boolean value) {
        enabled = value;
        save();
        if (!enabled && current != null) {
            Minecraft.getInstance().getSoundManager().stop(current);
            current = null;
        }
    }

    public static void setVolume(float value) {
        volume = Math.max(0.0F, Math.min(1.0F, value));
        if (current != null) current.refreshVolume();
        save();
    }

    private static Path configPath() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("plachushiy-semyon-music.properties");
    }

    private static void load() {
        Properties p = new Properties();
        Path path = configPath();
        if (Files.exists(path)) {
            try (var in = Files.newInputStream(path)) {
                p.load(in);
                enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
                volume = Math.max(0.0F, Math.min(1.0F, Float.parseFloat(p.getProperty("volume", "0.70"))));
            } catch (IOException | NumberFormatException e) {
                enabled = true;
                volume = 0.70F;
            }
        }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("volume", Float.toString(volume));
        try {
            Path path = configPath();
            Files.createDirectories(path.getParent());
            try (var out = Files.newOutputStream(path)) {
                p.store(out, "Плачущий Семён — настройки музыки");
            }
        } catch (IOException e) {
            System.err.println("Не удалось сохранить настройки музыки: " + e.getMessage());
        }
    }
}
