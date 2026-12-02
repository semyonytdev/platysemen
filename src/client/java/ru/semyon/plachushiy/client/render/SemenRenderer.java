package ru.semyon.plachushiy.client.render;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import ru.semyon.plachushiy.PlachushiySemyon;
import ru.semyon.plachushiy.SemenEntity;
import ru.semyon.plachushiy.client.model.SemenModel;

public final class SemenRenderer extends MobRenderer<SemenEntity, LivingEntityRenderState, SemenModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(PlachushiySemyon.MOD_ID, "textures/entity/semen.png");

    public SemenRenderer(EntityRendererProvider.Context context) {
        super(context, new SemenModel(context.bakeLayer(SemenModel.LAYER_LOCATION)), 0.45F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
