package com.fdimo.shulkerpistons.client;

import com.fdimo.shulkerpistons.block.ShulkerPistonBlock;
import com.fdimo.shulkerpistons.block.entity.ShulkerPistonBlockEntity;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ShulkerPistonRenderer implements BlockEntityRenderer<ShulkerPistonBlockEntity, ShulkerPistonRenderState> {

    private static final Identifier SLIME_OVERLAY_TEXTURE =
            VersionCompat.id("textures/entity/shulker/shulker_slime_overlay.png");
    private static final Identifier INDICATOR_SIDE_LIT_TEXTURE =
            VersionCompat.id("textures/block/shulker_piston_indicator_side_lit.png");
    private static final Identifier INDICATOR_BOTTOM_LIT_TEXTURE =
            VersionCompat.id("textures/block/shulker_piston_indicator_bottom_lit.png");

    private final ShulkerLidModel lidModel;
    private final ShulkerLidModel slimeOverlayModel;
    private final TextureAtlasSprite shulkerLidSprite;

    public ShulkerPistonRenderer(BlockEntityRendererProvider.Context context) {
        this.lidModel = new ShulkerLidModel(ClientVersionCompat.bakeVanillaShulkerLid(context.entityModelSet()));
        this.slimeOverlayModel = new ShulkerLidModel(createSlimeOverlayLid());
        this.shulkerLidSprite = ClientVersionCompat.getVanillaShulkerLidSprite(context);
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
    public boolean shouldRenderOffScreen() {
        return true;
    }

    public AABB getRenderBoundingBox(ShulkerPistonBlockEntity blockEntity) {
        return blockEntity.getRenderBoundingBox();
    }

    @Override
    public ShulkerPistonRenderState createRenderState() {
        return new ShulkerPistonRenderState();
    }

    @Override
    public void extractRenderState(
            ShulkerPistonBlockEntity blockEntity,
            ShulkerPistonRenderState state,
            float partialTick,
            Vec3 cameraPos,
            @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPos, breakProgress);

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

        state.facing = direction;
        state.sticky = sticky;
        state.poweredMask = blockEntity.getPoweredMask();
        state.drawLid = extended || !blockEntity.isVisuallyClosed();
        state.extension = blockEntity.getExtension(partialTick);

        int light = state.lightCoords;
        if (state.drawLid && level != null) {
            BlockPos samplePos = blockEntity.getBlockPos().relative(direction, Math.max(1, Math.round(state.extension)));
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
        state.lidLightCoords = light;
    }

    @Override
    public void submit(
            ShulkerPistonRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState
    ) {
        if (state.poweredMask != 0) {
            submitLitIndicators(state.facing, state.poweredMask, poseStack, submitNodeCollector);
        }

        if (!state.drawLid) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(0.9995F, 0.9995F, 0.9995F);
        poseStack.mulPose(state.facing.getRotation());
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.translate(0.0F, -1.0F, 0.0F);

        submitNodeCollector.submitModel(
                this.lidModel,
                state.extension,
                poseStack,
                ClientVersionCompat.shulkerSheetRenderType(),
                state.lidLightCoords,
                OverlayTexture.NO_OVERLAY,
                -1,
                this.shulkerLidSprite,
                0,
                state.breakProgress
        );

        if (state.sticky) {
            submitNodeCollector.submitModel(
                    this.slimeOverlayModel,
                    state.extension,
                    poseStack,
                    ClientVersionCompat.entityCutoutRenderType(SLIME_OVERLAY_TEXTURE),
                    state.lidLightCoords,
                    OverlayTexture.NO_OVERLAY,
                    -1,
                    null,
                    0,
                    state.breakProgress
            );
        }

        poseStack.popPose();
    }

    private static void submitLitIndicators(
            Direction facing,
            int poweredMask,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector
    ) {
        Direction bottomDir = facing.getOpposite();

        if ((poweredMask & (1 << bottomDir.get3DDataValue())) != 0) {
            Direction upAxis = bottomDir.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
            submitNodeCollector.submitCustomGeometry(
                    poseStack,
                    ClientVersionCompat.entityCutoutRenderType(INDICATOR_BOTTOM_LIT_TEXTURE),
                    (pose, consumer) -> emitIndicatorQuad(pose, consumer, bottomDir, upAxis)
            );
        }

        int sideMask = poweredMask & ~(1 << facing.get3DDataValue()) & ~(1 << bottomDir.get3DDataValue());
        if (sideMask != 0) {
            submitNodeCollector.submitCustomGeometry(
                    poseStack,
                    ClientVersionCompat.entityCutoutRenderType(INDICATOR_SIDE_LIT_TEXTURE),
                    (pose, consumer) -> {
                        for (Direction side : Direction.values()) {
                            if (side == facing || side == bottomDir) {
                                continue;
                            }
                            if ((sideMask & (1 << side.get3DDataValue())) != 0) {
                                emitIndicatorQuad(pose, consumer, side, facing);
                            }
                        }
                    }
            );
        }
    }

    private static void emitIndicatorQuad(PoseStack.Pose pose, VertexConsumer consumer, Direction normalDir, Direction upDir) {
        float nx = normalDir.getStepX();
        float ny = normalDir.getStepY();
        float nz = normalDir.getStepZ();

        float ux = upDir.getStepX();
        float uy = upDir.getStepY();
        float uz = upDir.getStepZ();

        float rx = uy * nz - uz * ny;
        float ry = uz * nx - ux * nz;
        float rz = ux * ny - uy * nx;

        float cx = 0.5F + nx * 0.502F;
        float cy = 0.5F + ny * 0.502F;
        float cz = 0.5F + nz * 0.502F;

        float half = 0.5F;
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
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }

    private static final class ShulkerLidModel extends Model<Float> {

        ShulkerLidModel(ModelPart lidRoot) {
            super(lidRoot, RenderTypes::entityCutoutNoCull);
        }

        @Override
        public void setupAnim(Float extension) {
            super.setupAnim(extension);
            this.root.setPos(0.0F, 24.0F - extension * 16.0F, 0.0F);
            this.root.yRot = 540.0F * extension * ((float) Math.PI / 180.0F);
        }
    }
}
