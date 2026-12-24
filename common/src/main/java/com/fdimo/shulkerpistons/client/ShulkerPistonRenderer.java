package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.block.ShulkerPistonBlock;
import com.fdimo.shulkerpistons.block.entity.ShulkerPistonBlockEntity;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class ShulkerPistonRenderer implements BlockEntityRenderer<ShulkerPistonBlockEntity> {

    private static final ResourceLocation SLIME_OVERLAY_TEXTURE =
            VersionCompat.id("textures/entity/shulker/shulker_slime_overlay.png");
    private static final ResourceLocation INDICATOR_SIDE_LIT_TEXTURE =
            VersionCompat.id("textures/block/shulker_piston_indicator_side_lit.png");
    private static final ResourceLocation INDICATOR_BOTTOM_LIT_TEXTURE =
            VersionCompat.id("textures/block/shulker_piston_indicator_bottom_lit.png");

    private final ModelPart lid;
    private final ModelPart slimeOverlayLid;

    public ShulkerPistonRenderer(BlockEntityRendererProvider.Context context) {
        this(context.getModelSet());
    }

    public ShulkerPistonRenderer(EntityModelSet modelSet) {
        this.lid = ClientVersionCompat.bakeVanillaShulkerLid(modelSet);
        this.slimeOverlayLid = createSlimeOverlayLid();
    }

    public static ModelPart createSlimeOverlayLid() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
                "lid",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-8.0F, -16.0F, -8.0F, 16.0F, 12.0F, 16.0F, new CubeDeformation(0.05F)),
                PartPose.offset(0.0F, 24.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("lid");
    }

    @Override
    public boolean shouldRenderOffScreen(ShulkerPistonBlockEntity blockEntity) {
        return true;
    }

    public AABB getRenderBoundingBox(ShulkerPistonBlockEntity blockEntity) {
        return blockEntity.getRenderBoundingBox();
    }

    @Override
    public void render(
            ShulkerPistonBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Direction direction = Direction.UP;
        boolean sticky = false;
        boolean extended = false;
        Level level = blockEntity.getLevel();
        if (level != null) {
            BlockState blockState = level.getBlockState(blockEntity.getBlockPos());
            if (blockState.getBlock() instanceof ShulkerPistonBlock piston) {
                direction = blockState.getValue(ShulkerPistonBlock.FACING);
                sticky = piston.isSticky();
                extended = blockState.getValue(ShulkerPistonBlock.EXTENDED);
            }
        }

        int poweredMask = blockEntity.getPoweredMask();
        boolean drawLid = extended || !blockEntity.isVisuallyClosed();

        if (poweredMask != 0) {
            renderLitIndicators(direction, poweredMask, poseStack, bufferSource);
        }

        if (!drawLid) {
            return;
        }

        float extension = blockEntity.getExtension(partialTick);
        int light = packedLight;
        if (level != null) {
            BlockPos samplePos = blockEntity.getBlockPos().relative(direction, Math.max(1, Math.round(extension)));
            light = LevelRenderer.getLightColor(level, samplePos);
            if (light == 0) {
                for (Direction side : Direction.values()) {
                    int sideLight = LevelRenderer.getLightColor(level, blockEntity.getBlockPos().relative(side));
                    if (sideLight > light) {
                        light = sideLight;
                    }
                }
            }
        }

        renderLidParts(this.lid, this.slimeOverlayLid, direction, extension, sticky, poseStack, bufferSource, light, packedOverlay);
    }

    private static void renderLitIndicators(
            Direction facing,
            int poweredMask,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        Direction bottomDir = facing.getOpposite();
        PoseStack.Pose pose = poseStack.last();

        if ((poweredMask & (1 << bottomDir.get3DDataValue())) != 0) {
            VertexConsumer bottomConsumer = ClientVersionCompat.getEntityCutoutBuffer(bufferSource, INDICATOR_BOTTOM_LIT_TEXTURE);
            Direction upAxis = bottomDir.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
            emitIndicatorQuad(pose, bottomConsumer, bottomDir, upAxis);
        }

        VertexConsumer sideConsumer = null;
        for (Direction side : Direction.values()) {
            if (side == facing || side == bottomDir) {
                continue;
            }
            if ((poweredMask & (1 << side.get3DDataValue())) != 0) {
                if (sideConsumer == null) {
                    sideConsumer = ClientVersionCompat.getEntityCutoutBuffer(bufferSource, INDICATOR_SIDE_LIT_TEXTURE);
                }
                emitIndicatorQuad(pose, sideConsumer, side, facing);
            }
        }
    }

    private static void emitIndicatorQuad(PoseStack.Pose pose, VertexConsumer consumer, Direction normalDir, Direction upDir) {
        float nx = normalDir.getStepX();
        float ny = normalDir.getStepY();
        float nz = normalDir.getStepZ();

        float ux = upDir.getStepX();
        float uy = upDir.getStepY();
        float uz = upDir.getStepZ();

        // right = up x normal (orthogonal tangent on the face)
        float rx = uy * nz - uz * ny;
        float ry = uz * nx - ux * nz;
        float rz = ux * ny - uy * nx;

        float cx = 0.5F + nx * 0.502F;
        float cy = 0.5F + ny * 0.502F;
        float cz = 0.5F + nz * 0.502F;

        float half = 0.5F;
        // 4 corners: top-left (u=0,v=0), bottom-left (u=0,v=1), bottom-right (u=1,v=1), top-right (u=1,v=0)
        putVertex(pose, consumer, cx - rx * half + ux * half, cy - ry * half + uy * half, cz - rz * half + uz * half, 0.0F, 0.0F, nx, ny, nz);
        putVertex(pose, consumer, cx - rx * half - ux * half, cy - ry * half - uy * half, cz - rz * half - uz * half, 0.0F, 1.0F, nx, ny, nz);
        putVertex(pose, consumer, cx + rx * half - ux * half, cy + ry * half - uy * half, cz + rz * half - uz * half, 1.0F, 1.0F, nx, ny, nz);
        putVertex(pose, consumer, cx + rx * half + ux * half, cy + ry * half + uy * half, cz + rz * half + uz * half, 1.0F, 0.0F, nx, ny, nz);
    }

    private static void putVertex(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz
    ) {
        consumer.vertex(pose.pose(), x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), nx, ny, nz)
                .endVertex();
    }

    public static void renderLidParts(
            ModelPart lid,
            ModelPart slimeOverlayLid,
            Direction direction,
            float extension,
            boolean sticky,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        float lidY = 24.0F - extension * 16.0F;
        // 270 deg per 0.5 blocks = 540 deg per block (square-aligned at every 0.5 and 1.0 block)
        float lidYRot = 540.0F * extension * ((float) Math.PI / 180.0F);

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(0.9995F, 0.9995F, 0.9995F);
        poseStack.mulPose(direction.getRotation());
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.translate(0.0F, -1.0F, 0.0F);

        VertexConsumer lidConsumer = ClientVersionCompat.getVanillaShulkerLidBuffer(bufferSource);
        lid.setPos(0.0F, lidY, 0.0F);
        lid.yRot = lidYRot;
        lid.render(poseStack, lidConsumer, packedLight, packedOverlay);

        if (sticky) {
            VertexConsumer slimeConsumer = ClientVersionCompat.getEntityCutoutBuffer(bufferSource, SLIME_OVERLAY_TEXTURE);
            slimeOverlayLid.setPos(0.0F, lidY, 0.0F);
            slimeOverlayLid.yRot = lidYRot;
            slimeOverlayLid.render(poseStack, slimeConsumer, packedLight, packedOverlay);
        }

        poseStack.popPose();
    }
}
