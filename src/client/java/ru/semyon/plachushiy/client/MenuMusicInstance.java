package ru.semyon.plachushiy.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.resources.Identifier;

public final class MenuMusicInstance extends AbstractTickableSoundInstance {
    public MenuMusicInstance() {
        super(Identifier.fromNamespaceAndPath("plachushiy_semyon", "menu_atlantis"), SoundSource.MUSIC, RandomSource.create());
        this.looping = true;
        this.relative = true;
        this.volume = MusicPlayer.getVolume();
        this.pitch = 1.0F;
    }

    @Override
    public void tick() {
        this.volume = MusicPlayer.isEnabled() ? MusicPlayer.getVolume() : 0.0F;
    }

    public void refreshVolume() {
        this.volume = MusicPlayer.getVolume();
    }
}
