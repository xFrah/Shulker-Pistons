package com.fdimo.shulkerpistons.block;

import com.fdimo.shulkerpistons.ModRegistry;
import com.fdimo.shulkerpistons.block.entity.ShulkerPhysics;
import com.fdimo.shulkerpistons.block.entity.ShulkerPistonBlockEntity;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public class ShulkerPistonBlock extends PistonBaseBlock implements EntityBlock {

    private static final Map<Direction, VoxelShape> BASE_SHAPE_BY_DIRECTION = Util.make(new EnumMap<>(Direction.class), map -> {
        map.put(Direction.NORTH, Block.box(0.0, 0.0, 4.0, 16.0, 16.0, 16.0));
        map.put(Direction.SOUTH, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 12.0));
        map.put(Direction.WEST, Block.box(4.0, 0.0, 0.0, 16.0, 16.0, 16.0));
        map.put(Direction.EAST, Block.box(0.0, 0.0, 0.0, 12.0, 16.0, 16.0));
        map.put(Direction.UP, Block.box(0.0, 0.0, 0.0, 16.0, 12.0, 16.0));
        map.put(Direction.DOWN, Block.box(0.0, 4.0, 0.0, 16.0, 16.0, 16.0));
    });

    private static final Map<Direction, VoxelShape> OPEN_SUPPORT_BY_DIRECTION = Util.make(new EnumMap<>(Direction.class), map -> {
        map.put(Direction.NORTH, Block.box(0.0, 0.0, 15.0, 16.0, 16.0, 16.0));
        map.put(Direction.SOUTH, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 1.0));
        map.put(Direction.WEST, Block.box(15.0, 0.0, 0.0, 16.0, 16.0, 16.0));
        map.put(Direction.EAST, Block.box(0.0, 0.0, 0.0, 1.0, 16.0, 16.0));
        map.put(Direction.UP, Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0));
        map.put(Direction.DOWN, Block.box(0.0, 15.0, 0.0, 16.0, 16.0, 16.0));
    });

    private final boolean isSticky;
    private final int blocksPerSide;

    public ShulkerPistonBlock(boolean isSticky, int blocksPerSide, BlockBehaviour.Properties properties) {
        super(isSticky, properties);
        this.isSticky = isSticky;
        this.blocksPerSide = blocksPerSide;
    }

    public boolean isSticky() {
        return this.isSticky;
    }

    public int getBlocksPerSide() {
        return this.blocksPerSide;
    }

    public int getMaxExtension() {
        return ShulkerPistonBlockEntity.MAX_POWERED_SIDES * this.blocksPerSide;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShulkerPistonBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == ModRegistry.SHULKER_PISTON_BLOCK_ENTITY
                ? (lvl, pos, st, be) -> ShulkerPistonBlockEntity.tick(lvl, pos, st, (ShulkerPistonBlockEntity) be)
                : null;
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity != null && blockEntity.triggerEvent(id, param);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (!VersionCompat.isClientSide(level)) {
            this.updatePowerState(level, pos, state);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(state.getBlock()) && !VersionCompat.isClientSide(level)) {
            this.updatePowerState(level, pos, state);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        if (!VersionCompat.isClientSide(level)) {
            this.updatePowerState(level, pos, state);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !VersionCompat.isClientSide(level)) {
            Direction facing = state.getValue(FACING);
            int maxExtension = this.getMaxExtension();
            for (int d = 1; d <= maxExtension; d++) {
                BlockPos cellPos = pos.relative(facing, d);
                BlockState cellState = level.getBlockState(cellPos);
                if (cellState.is(ModRegistry.SHULKER_PISTON_EXTENSION_BLOCK)
                        && cellState.getValue(ShulkerPistonExtensionBlock.FACING) == facing
                        && cellState.getValue(ShulkerPistonExtensionBlock.DISTANCE) == d) {
                    level.removeBlock(cellPos, false);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    public void updatePowerState(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        int poweredMask = computePoweredMask(level, pos, facing);
        if (level.getBlockEntity(pos) instanceof ShulkerPistonBlockEntity be) {
            be.setPowerState(level, pos, state, poweredMask);
        }
    }

    public static int computePoweredMask(SignalGetter level, BlockPos pos, Direction facing) {
        int mask = 0;
        for (Direction dir : Direction.values()) {
            if (dir != facing && level.hasSignal(pos.relative(dir), dir)) {
                mask |= (1 << dir.get3DDataValue());
            }
        }
        return mask;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ShulkerPistonBlockEntity be && !be.isClosed()
                ? OPEN_SUPPORT_BY_DIRECTION.get(state.getValue(FACING))
                : Shapes.block();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getCombinedShape(state, level, pos, false);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (ShulkerPhysics.isNoclip()) {
            return Shapes.empty();
        }
        return getCombinedShape(state, level, pos, true);
    }

    public static VoxelShape getSolidOutlineShape(BlockState state, BlockGetter level, BlockPos pos) {
        return getCombinedShape(state, level, pos, false, false);
    }

    public static VoxelShape getBarrierSliceShape(BlockState state, BlockGetter level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        if (level.getBlockEntity(pos) instanceof ShulkerPistonBlockEntity be) {
            AABB barrier = be.getBarrierBoundingBox(facing);
            if (barrier != null) {
                return clipBoxToUnit(barrier);
            }
        }
        return Shapes.empty();
    }

    private static VoxelShape getCombinedShape(BlockState state, BlockGetter level, BlockPos pos, boolean forCollision) {
        return getCombinedShape(state, level, pos, forCollision, !forCollision && ShulkerPhysics.isBarrierRaycast());
    }

    private static VoxelShape getCombinedShape(BlockState state, BlockGetter level, BlockPos pos, boolean forCollision, boolean includeBarrier) {
        Direction facing = state.getValue(FACING);
        if (level.getBlockEntity(pos) instanceof ShulkerPistonBlockEntity be) {
            VoxelShape shape = BASE_SHAPE_BY_DIRECTION.get(facing);
            boolean isClient = VersionCompat.isClientSide(level);
            AABB lid = forCollision ? be.getCollisionLidBoundingBox(facing, isClient) : be.getLidBoundingBox(facing);
            VoxelShape lidSlice = clipBoxToUnit(lid);
            if (!lidSlice.isEmpty()) {
                shape = Shapes.or(shape, lidSlice);
            }
            if (includeBarrier) {
                AABB barrier = be.getBarrierBoundingBox(facing);
                if (barrier != null) {
                    VoxelShape barrierSlice = clipBoxToUnit(barrier);
                    if (!barrierSlice.isEmpty()) {
                        shape = Shapes.or(shape, barrierSlice);
                    }
                }
            }
            return shape;
        }
        return Shapes.block();
    }

    private static VoxelShape clipBoxToUnit(AABB box) {
        double minX = Math.max(0.0, box.minX);
        double minY = Math.max(0.0, box.minY);
        double minZ = Math.max(0.0, box.minZ);
        double maxX = Math.min(1.0, box.maxX);
        double maxY = Math.min(1.0, box.maxY);
        double maxZ = Math.min(1.0, box.maxZ);
        if (maxX > minX + 1.0E-5 && maxY > minY + 1.0E-5 && maxZ > minZ + 1.0E-5) {
            return Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
        }
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }
}
