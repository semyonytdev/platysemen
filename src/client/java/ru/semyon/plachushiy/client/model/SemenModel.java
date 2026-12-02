package ru.semyon.plachushiy.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import ru.semyon.plachushiy.PlachushiySemyon;

public final class SemenModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(PlachushiySemyon.MOD_ID, "semen"), "main");

    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public SemenModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-5.0F, -9.0F, -4.0F, 10.0F, 10.0F, 8.0F),
                PartPose.offset(0.0F, -23.0F, 0.0F));

        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 20)
                        .addBox(-4.0F, -8.0F, -2.5F, 8.0F, 14.0F, 5.0F),
                PartPose.offset(0.0F, -14.0F, 0.0F));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(32, 20)
                        .addBox(-1.0F, -2.0F, -1.5F, 3.0F, 17.0F, 3.0F),
                PartPose.offset(5.0F, -14.0F, 0.0F));

        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(44, 20)
                        .addBox(-2.0F, -2.0F, -1.5F, 3.0F, 17.0F, 3.0F),
                PartPose.offset(-5.0F, -14.0F, 0.0F));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 40)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 15.0F, 4.0F),
                PartPose.offset(2.0F, -1.0F, 0.0F));

        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(16, 40)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 15.0F, 4.0F),
                PartPose.offset(-2.0F, -1.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        head.xRot = state.xRot * Mth.DEG_TO_RAD;
        head.yRot = state.yRot * Mth.DEG_TO_RAD;

        float swing = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        leftArm.xRot = Mth.cos(swing * 0.6662F + Mth.PI) * 1.8F * amount - 0.15F;
        rightArm.xRot = Mth.cos(swing * 0.6662F) * 1.8F * amount - 0.15F;
        leftLeg.xRot = Mth.cos(swing * 0.6662F) * 1.5F * amount;
        rightLeg.xRot = Mth.cos(swing * 0.6662F + Mth.PI) * 1.5F * amount;
    }
}
