package ru.semyon.plachushiy.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MusicSettingsScreen extends Screen {
    private final Screen parent;
    private Button toggleButton;

    public MusicSettingsScreen(Screen parent) {
        super(Component.literal("Плеер Atlantis"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        toggleButton = this.addRenderableWidget(Button.builder(toggleText(), button -> {
            MusicPlayer.setEnabled(!MusicPlayer.isEnabled());
            button.setMessage(toggleText());
        }).bounds(center - 100, this.height / 2 - 42, 200, 20).build());

        this.addRenderableWidget(new AbstractSliderButton(center - 100, this.height / 2 - 10, 200, 20,
                Component.literal("Громкость"), MusicPlayer.getVolume()) {
            private Component label() {
                return Component.literal("Громкость: " + Math.round(this.value * 100.0) + "%");
            }
            @Override
            protected void updateMessage() {
                this.setMessage(label());
            }
            @Override
            protected void applyValue() {
                MusicPlayer.setVolume((float) this.value);
            }
        });

        this.addRenderableWidget(Button.builder(Component.literal("Готово"), button -> this.minecraft.setScreen(parent))
                .bounds(center - 100, this.height / 2 + 28, 200, 20).build());
    }

    private Component toggleText() {
        return Component.literal("Музыка: " + (MusicPlayer.isEnabled() ? "ВКЛ" : "ВЫКЛ"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, "Плеер Atlantis — Jason Shaw", this.width / 2, this.height / 2 - 78, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }
}
