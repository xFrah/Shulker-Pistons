package com.fdimo.shulkerpistons.block;

import com.fdimo.shulkerpistons.ModRegistry;
import com.fdimo.shulkerpistons.block.entity.ShulkerPhysics;
import com.fdimo.shulkerpistons.block.entity.ShulkerPistonBlockEntity;
import com.fdimo.shulkerpistons.client.ShulkerBarrierParticles;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ShulkerPistonExtensionBlock extends Block {

    public static final EnumProperty<Direction> FACING = DirectionalBlock.FACING;
    public static final IntegerProperty DISTANCE = IntegerProperty.create("distance", 1, ShulkerPistonBlockEntity.MAX_EXTENSION);

    public ShulkerPistonExtensionBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(DISTANCE, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DISTANCE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    public static BlockPos getBasePos(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING).getOpposite(), state.getValue(DISTANCE));
    }

    private static VoxelShape clipBoxToCell(AABB boxInBaseSpace, Direction facing, int distance) {
        AABB local = boxInBaseSpace.move(
                -facing.getStepX() * distance,
                -facing.getStepY() * distance,
                -facing.getStepZ() * distance
        );
        double minX = Math.max(0.0, local.minX);
        double minY = Math.max(0.0, local.minY);
        double minZ = Math.max(0.0, local.minZ);
        double maxX = Math.min(1.0, local.maxX);
        double maxY = Math.min(1.0, local.maxY);
        double maxZ = Math.min(1.0, local.maxZ);
        if (maxX > minX + 1.0E-5 && maxY > minY + 1.0E-5 && maxZ > minZ + 1.0E-5) {
            return Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
        }
        return Shapes.empty();
    }

    public static VoxelShape getLidOutlineShape(BlockState state, BlockGetter level, BlockPos pos) {
        return getExtensionSliceShape(state, level, pos, false, false);
    }

    public static VoxelShape getBarrierSliceShape(BlockState state, BlockGetter level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        int distance = state.getValue(DISTANCE);
        BlockPos basePos = getBasePos(pos, state);
        if (level.getBlockEntity(basePos) instanceof ShulkerPistonBlockEntity be) {
            AABB barrier = be.getBarrierBoundingBox(facing);
            if (barrier != null) {
                return clipBoxToCell(barrier, facing, distance);
            }
        }
        return Shapes.empty();
    }

    private static VoxelShape getExtensionSliceShape(BlockState state, BlockGetter level, BlockPos pos, boolean forCollision) {
        return getExtensionSliceShape(state, level, pos, forCollision, !forCollision && ShulkerPhysics.isBarrierRaycast());
    }

    private static VoxelShape getExtensionSliceShape(BlockState state, BlockGetter level, BlockPos pos, boolean forCollision, boolean includeBarrier) {
        Direction facing = state.getValue(FACING);
        int distance = state.getValue(DISTANCE);
        BlockPos basePos = getBasePos(pos, state);

        if (level.getBlockEntity(basePos) instanceof ShulkerPistonBlockEntity be) {
            boolean isClient = VersionCompat.isClientSide(level);
            AABB lidInBaseSpace = forCollision ? be.getCollisionLidBoundingBox(facing, isClient) : be.getLidBoundingBox(facing);
            VoxelShape shape = clipBoxToCell(lidInBaseSpace, facing, distance);
            if (includeBarrier) {
                AABB barrierInBaseSpace = be.getBarrierBoundingBox(facing);
                if (barrierInBaseSpace != null) {
                    VoxelShape barrierShape = clipBoxToCell(barrierInBaseSpace, facing, distance);
                    if (!barrierShape.isEmpty()) {
                        shape = shape.isEmpty() ? barrierShape : Shapes.or(shape, barrierShape);
                    }
                }
            }
            return shape;
        }
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getExtensionSliceShape(state, level, pos, false);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (ShulkerPhysics.isNoclip()) {
            return Shapes.empty();
        }
        return getExtensionSliceShape(state, level, pos, true);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (entity.isSpectator() || entity instanceof Projectile) {
            return;
        }

        Direction facing = state.getValue(FACING);
        BlockPos basePos = getBasePos(pos, state);
        if (!(level.getBlockEntity(basePos) instanceof ShulkerPistonBlockEntity be)) {
            return;
        }

        AABB barrier = be.getBarrierBoundingBox(facing);
        if (barrier == null) {
            return;
        }

        AABB worldBarrier = barrier.move(basePos).deflate(0.02);
        if (!entity.getBoundingBox().intersects(worldBarrier)) {
            return;
        }

        // Repel the entity outward perpendicular to the shulker piston's extension axis
        Vec3 center = Vec3.atCenterOf(pos);
        Vec3 entityCenter = entity.getBoundingBox().getCenter();
        double dx = facing.getAxis() == Direction.Axis.X ? 0.0 : entityCenter.x - center.x;
        double dy = facing.getAxis() == Direction.Axis.Y ? 0.0 : entityCenter.y - center.y;
        double dz = facing.getAxis() == Direction.Axis.Z ? 0.0 : entityCenter.z - center.z;

        double lenSq = dx * dx + dy * dy + dz * dz;
        if (lenSq < 1.0E-4) {
            Direction fallback = facing.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
            dx = fallback.getStepX();
            dy = fallback.getStepY();
            dz = fallback.getStepZ();
            lenSq = 1.0;
        }

        double invLen = 1.0 / Math.sqrt(lenSq);
        double pushStrength = 0.45;
        double vx = dx * invLen * pushStrength;
        double vy = dy * invLen * pushStrength;
        double vz = dz * invLen * pushStrength;
        if (facing.getAxis() == Direction.Axis.Y) {
            vy = Math.max(entity.getDeltaMovement().y, 0.12);
        }

        entity.setDeltaMovement(vx, vy, vz);
        VersionCompat.markVelocityDirty(entity);

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.END_ROD,
                    entityCenter.x, entityCenter.y, entityCenter.z,
                    6, 0.2, 0.2, 0.2, 0.06
            );
        } else {
            RandomSource random = level.getRandom();
            for (int i = 0; i < 6; i++) {
                level.addParticle(
                        ParticleTypes.END_ROD,
                        entityCenter.x + (random.nextDouble() - 0.5) * 0.4,
                        entityCenter.y + (random.nextDouble() - 0.5) * 0.4,
                        entityCenter.z + (random.nextDouble() - 0.5) * 0.4,
                        vx * 0.35 + (random.nextDouble() - 0.5) * 0.05,
                        vy * 0.35 + (random.nextDouble() - 0.5) * 0.05,
                        vz * 0.35 + (random.nextDouble() - 0.5) * 0.05
                );
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0) {
            return;
        }

        Direction facing = state.getValue(FACING);
        int distance = state.getValue(DISTANCE);
        BlockPos basePos = getBasePos(pos, state);
        if (!(level.getBlockEntity(basePos) instanceof ShulkerPistonBlockEntity be) || be.isRetracting()) {
            return;
        }

        AABB barrier = be.getBarrierBoundingBox(facing);
        if (barrier == null) {
            return;
        }

        AABB local = barrier.move(
                -facing.getStepX() * distance,
                -facing.getStepY() * distance,
                -facing.getStepZ() * distance
        );
        double minX = Math.max(0.15, local.minX);
        double minY = Math.max(0.15, local.minY);
        double minZ = Math.max(0.15, local.minZ);
        double maxX = Math.min(0.85, local.maxX);
        double maxY = Math.min(0.85, local.maxY);
        double maxZ = Math.min(0.85, local.maxZ);
        if (maxX <= minX || maxY <= minY || maxZ <= minZ) {
            return;
        }

        double px = pos.getX() + minX + random.nextDouble() * (maxX - minX);
        double py = pos.getY() + minY + random.nextDouble() * (maxY - minY);
        double pz = pos.getZ() + minZ + random.nextDouble() * (maxZ - minZ);
        ShulkerBarrierParticles.spawnAmbient(
                basePos,
                px, py, pz,
                facing.getStepX() * 0.015 + (random.nextDouble() - 0.5) * 0.008,
                facing.getStepY() * 0.015 + (random.nextDouble() - 0.5) * 0.008,
                facing.getStepZ() * 0.015 + (random.nextDouble() - 0.5) * 0.008
        );
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!VersionCompat.isClientSide(level)) {
            BlockPos basePos = getBasePos(pos, state);
            BlockState baseState = level.getBlockState(basePos);
            if (baseState.getBlock() instanceof ShulkerPistonBlock) {
                level.destroyBlock(basePos, !player.getAbilities().instabuild);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        BlockPos basePos = getBasePos(pos, state);
        BlockState baseState = level.getBlockState(basePos);
        if (baseState.getBlock() instanceof ShulkerPistonBlock) {
            return new ItemStack(baseState.getBlock());
        }
        return new ItemStack(ModRegistry.SHULKER_PISTON_ITEM);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
}
