package com.fdimo.shulkerpistons.block.entity;

import com.fdimo.shulkerpistons.ModRegistry;
import com.fdimo.shulkerpistons.block.ShulkerPistonBlock;
import com.fdimo.shulkerpistons.block.ShulkerPistonExtensionBlock;
import com.fdimo.shulkerpistons.client.ShulkerBarrierParticles;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShulkerPistonBlockEntity extends BlockEntity {

    public static final int EVENT_SET_TARGET = 1;
    public static final int EVENT_SET_POWER_MASK = 2;
    public static final int MAX_POWERED_SIDES = 5;
    public static final int MAX_EXTENSION = 10;
    // Matches vanilla shulker speed: 0.5 blocks in 10 ticks = 0.05 blocks/tick
    public static final float SPEED_PER_TICK = 0.05F;
    private static final float LID_HEIGHT = 0.75F; // 12 pixels

    private int poweredMask;
    private int desiredExtension;
    private int targetExtension;
    private float extension;
    private float extensionOld;
    private int closedTicks = 3;
    private int stopGraceTicks;
    private final List<BlockPos> activeMovingBlocks = new ArrayList<>();

    public ShulkerPistonBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.SHULKER_PISTON_BLOCK_ENTITY, pos, state);
    }

    private static int getMaxExtension(BlockState state) {
        return state.getBlock() instanceof ShulkerPistonBlock piston ? piston.getMaxExtension() : MAX_EXTENSION;
    }

    public int getMaxExtension() {
        return getMaxExtension(this.getBlockState());
    }

    public void setPowerState(Level level, BlockPos pos, BlockState state, int newPoweredMask) {
        if (newPoweredMask != this.poweredMask) {
            this.poweredMask = newPoweredMask;
            level.blockEvent(pos, state.getBlock(), EVENT_SET_POWER_MASK, newPoweredMask);
            this.setChanged();
        }
        int blocksPerSide = state.getBlock() instanceof ShulkerPistonBlock piston ? piston.getBlocksPerSide() : 1;
        this.setDesiredExtension(level, pos, state, Integer.bitCount(newPoweredMask) * blocksPerSide);
    }

    public int getPoweredMask() {
        return this.poweredMask;
    }

    public void setDesiredExtension(Level level, BlockPos pos, BlockState state, int desiredBlocks) {
        this.desiredExtension = Mth.clamp(desiredBlocks, 0, getMaxExtension(state));
        Direction facing = state.getValue(ShulkerPistonBlock.FACING);

        int newTarget = this.desiredExtension;
        if (newTarget > this.targetExtension) {
            int nextCell = (int) Math.floor(this.extension + 1.0E-5F) + 1;
            if (nextCell <= newTarget && !canEnterCell(level, pos, facing, nextCell)) {
                newTarget = nextCell - 1;
            }
        }
        applyTargetExtension(level, pos, state, newTarget);
    }

    private void applyTargetExtension(Level level, BlockPos pos, BlockState state, int newTarget) {
        if (newTarget == this.targetExtension) {
            return;
        }
        int previousTarget = this.targetExtension;
        this.targetExtension = newTarget;

        if (newTarget > 0 && !state.getValue(ShulkerPistonBlock.EXTENDED)) {
            level.setBlock(pos, state.setValue(ShulkerPistonBlock.EXTENDED, true), Block.UPDATE_CLIENTS);
        }

        level.blockEvent(pos, state.getBlock(), EVENT_SET_TARGET, newTarget);
        if (newTarget > previousTarget) {
            level.gameEvent(GameEvent.BLOCK_ACTIVATE, pos, GameEvent.Context.of(state));
        } else {
            level.gameEvent(GameEvent.BLOCK_DEACTIVATE, pos, GameEvent.Context.of(state));
        }
        this.setChanged();
    }

    private static boolean canEnterCell(Level level, BlockPos basePos, Direction facing, int distance) {
        BlockPos cellPos = basePos.relative(facing, distance);
        if (!level.isInWorldBounds(cellPos)) {
            return false;
        }
        BlockState cellState = level.getBlockState(cellPos);
        if (isOwnExtension(cellState, facing, distance) || cellState.isAir()) {
            return true;
        }
        BlockPos headPos = basePos.relative(facing, distance - 1);
        return new PistonStructureResolver(level, headPos, facing, true).resolve();
    }

    private void settleActiveMovingBlocks(Level level, BlockPos startPos, Direction direction) {
        if (!this.activeMovingBlocks.isEmpty()) {
            for (BlockPos movingPos : this.activeMovingBlocks) {
                if (level.isInWorldBounds(movingPos) && level.getBlockEntity(movingPos) instanceof ShulkerMovingBlockEntity moving) {
                    moving.finalTick();
                }
            }
            this.activeMovingBlocks.clear();
        }
        for (int i = 0; i < 12; i++) {
            BlockPos checkPos = startPos.relative(direction, i);
            if (!level.isInWorldBounds(checkPos)) {
                break;
            }
            if (level.getBlockEntity(checkPos) instanceof ShulkerMovingBlockEntity moving) {
                moving.finalTick();
            }
        }
    }

    private boolean tryPushBlocks(Level level, BlockPos basePos, BlockPos headPos, Direction direction, int stepBase) {
        return this.moveBlocks(level, basePos, headPos, direction, true, stepBase);
    }

    private void tryPullBlocks(Level level, BlockPos basePos, Direction facing, int currentCell) {
        if (currentCell < 1 || currentCell > this.getMaxExtension()) {
            return;
        }
        BlockPos pullFromPos = basePos.relative(facing, currentCell + 1);
        if (!level.isInWorldBounds(pullFromPos)) {
            return;
        }
        Direction pullDir = facing.getOpposite();
        this.settleActiveMovingBlocks(level, pullFromPos, pullDir);

        BlockState pulledState = level.getBlockState(pullFromPos);
        if (pulledState.isAir()
                || !PistonBaseBlock.isPushable(pulledState, level, pullFromPos, pullDir, false, facing)
                || (pulledState.getPistonPushReaction() != PushReaction.NORMAL
                && !pulledState.is(Blocks.PISTON)
                && !pulledState.is(Blocks.STICKY_PISTON))) {
            return;
        }

        BlockPos armPos = basePos.relative(facing, currentCell);
        BlockState savedArmState = level.getBlockState(armPos);
        if (isOwnExtension(savedArmState, facing, currentCell)) {
            level.setBlock(armPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_CLIENTS);
        }

        BlockPos headPos = basePos.relative(facing, currentCell - 1);
        boolean pulled = this.moveBlocks(level, basePos, headPos, facing, false, currentCell);
        if (!pulled && isOwnExtension(savedArmState, facing, currentCell) && level.getBlockState(armPos).isAir()) {
            level.setBlock(armPos, savedArmState, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Exact vanilla PistonBaseBlock.moveBlocks logic using PistonStructureResolver,
     * placing ShulkerMovingBlockEntity locked to this piston's extension progress.
     */
    private boolean moveBlocks(Level level, BlockPos basePos, BlockPos headPos, Direction direction, boolean extending, int stepBase) {
        Direction moveDirection = extending ? direction : direction.getOpposite();
        if (extending) {
            this.settleActiveMovingBlocks(level, headPos.relative(direction), direction);
        }

        PistonStructureResolver resolver = new PistonStructureResolver(level, headPos, direction, extending);
        if (!resolver.resolve()) {
            return false;
        }

        Map<BlockPos, BlockState> deleteAfterMove = Maps.newHashMap();
        List<BlockPos> toPush = resolver.getToPush();
        List<BlockState> toPushStates = Lists.newArrayList();

        for (BlockPos pushPos : toPush) {
            BlockState pushState = level.getBlockState(pushPos);
            toPushStates.add(pushState);
            deleteAfterMove.put(pushPos, pushState);
        }

        List<BlockPos> toDestroy = resolver.getToDestroy();
        BlockState[] toUpdate = new BlockState[toPush.size() + toDestroy.size()];
        int updateIndex = 0;

        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            BlockPos destroyPos = toDestroy.get(i);
            BlockState destroyState = level.getBlockState(destroyPos);
            BlockEntity be = destroyState.hasBlockEntity() ? level.getBlockEntity(destroyPos) : null;
            Block.dropResources(destroyState, level, destroyPos, be);
            if (!destroyState.is(BlockTags.FIRE) && VersionCompat.isClientSide(level)) {
                level.levelEvent(2001, destroyPos, Block.getId(destroyState));
            }
            level.setBlock(destroyPos, Blocks.AIR.defaultBlockState(), 18);
            level.gameEvent(GameEvent.BLOCK_DESTROY, destroyPos, GameEvent.Context.of(destroyState));
            toUpdate[updateIndex++] = destroyState;
        }

        for (int i = toPush.size() - 1; i >= 0; i--) {
            BlockPos pushPos = toPush.get(i);
            BlockState oldState = level.getBlockState(pushPos);
            BlockPos destPos = pushPos.relative(moveDirection);
            deleteAfterMove.remove(destPos);
            BlockState movingState = ModRegistry.SHULKER_MOVING_BLOCK.defaultBlockState();
            level.setBlock(destPos, movingState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_MOVE_BY_PISTON);
            ShulkerMovingBlockEntity movingEntity = new ShulkerMovingBlockEntity(
                    destPos, movingState, toPushStates.get(i), moveDirection, basePos, stepBase, extending
            );
            level.setBlockEntity(movingEntity);
            level.sendBlockUpdated(destPos, movingState, movingState, Block.UPDATE_CLIENTS);
            this.activeMovingBlocks.add(destPos.immutable());
            toUpdate[updateIndex++] = oldState;
        }

        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos clearPos : deleteAfterMove.keySet()) {
            level.setBlock(clearPos, air, 82);
        }

        for (Map.Entry<BlockPos, BlockState> entry : deleteAfterMove.entrySet()) {
            BlockPos clearPos = entry.getKey();
            BlockState oldState = entry.getValue();
            oldState.updateIndirectNeighbourShapes(level, clearPos, 2);
            air.updateNeighbourShapes(level, clearPos, 2);
            air.updateIndirectNeighbourShapes(level, clearPos, 2);
        }

        updateIndex = 0;
        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            BlockState oldState = toUpdate[updateIndex++];
            BlockPos destroyPos = toDestroy.get(i);
            oldState.updateIndirectNeighbourShapes(level, destroyPos, 2);
            VersionCompat.updateNeighbors(level, destroyPos, oldState.getBlock());
        }

        for (int i = toPush.size() - 1; i >= 0; i--) {
            VersionCompat.updateNeighbors(level, toPush.get(i), toUpdate[updateIndex++].getBlock());
        }

        return true;
    }

    private static boolean isOwnExtension(BlockState cellState, Direction facing, int distance) {
        return cellState.is(ModRegistry.SHULKER_PISTON_EXTENSION_BLOCK)
                && cellState.getValue(ShulkerPistonExtensionBlock.FACING) == facing
                && cellState.getValue(ShulkerPistonExtensionBlock.DISTANCE) == distance;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ShulkerPistonBlockEntity entity) {
        entity.updateAnimation(level, pos, state);
    }

    private void updateAnimation(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(ShulkerPistonBlock.FACING);
        boolean isClient = VersionCompat.isClientSide(level);

        if (!isClient && this.targetExtension < this.desiredExtension) {
            int nextCell = (int) Math.floor(this.extension + 1.0E-5F) + 1;
            if (nextCell <= this.desiredExtension && canEnterCell(level, pos, facing, nextCell)) {
                applyTargetExtension(level, pos, state, this.desiredExtension);
            }
        }

        this.extensionOld = this.extension;
        float target = (float) this.targetExtension;

        if (this.extension < target && !isClient) {
            int nextCell = (int) Math.floor(this.extension + 1.0E-5F) + 1;
            if (nextCell >= 1 && nextCell <= this.targetExtension) {
                BlockPos cellPos = pos.relative(facing, nextCell);
                if (!level.isInWorldBounds(cellPos)) {
                    applyTargetExtension(level, pos, state, nextCell - 1);
                    target = (float) this.targetExtension;
                } else {
                    BlockState cellState = level.getBlockState(cellPos);
                    if (!isOwnExtension(cellState, facing, nextCell) && !cellState.isAir()) {
                        BlockPos headPos = pos.relative(facing, nextCell - 1);
                        if (!this.tryPushBlocks(level, pos, headPos, facing, nextCell - 1)) {
                            applyTargetExtension(level, pos, state, nextCell - 1);
                            target = (float) this.targetExtension;
                        }
                    }
                }
            }
        }

        if (this.extension < target) {
            float prev = this.extension;
            float next = Math.min(target, this.extension + SPEED_PER_TICK);
            if (target - next < 1.0E-4F) {
                next = target;
            }
            AABB oldBox = getLidBoundingBox(facing, prev).move(pos);
            AABB newBox = getLidBoundingBox(facing, next).move(pos);
            ShulkerPhysics.moveCollidedEntities(level, facing, oldBox, newBox, next - prev, true);
            this.extension = next;
            this.stopGraceTicks = 3;
            syncExtensionBlocks(level, pos, facing);
            if (prev == 0.0F || this.extension == target) {
                doNeighborUpdates(level, pos, state);
            }
        } else if (this.extension > target) {
            float prev = this.extension;
            if (!isClient
                    && state.getBlock() instanceof ShulkerPistonBlock piston
                    && piston.isSticky()) {
                int currentCell = Math.round(prev);
                if (currentCell >= 1 && currentCell > this.targetExtension && Math.abs(prev - currentCell) < 1.0E-4F) {
                    this.tryPullBlocks(level, pos, facing, currentCell);
                }
            }
            float next = Math.max(target, this.extension - SPEED_PER_TICK);
            if (next - target < 1.0E-4F) {
                next = target;
            }
            if (isClient) {
                ShulkerBarrierParticles.clearFor(pos);
            }
            this.extension = next;
            if (facing == Direction.UP) {
                AABB oldBox = getLidBoundingBox(facing, prev).move(pos);
                AABB newBox = getLidBoundingBox(facing, next).move(pos);
                ShulkerPhysics.moveCollidedEntities(level, Direction.DOWN, oldBox, newBox, prev - next, false);
            }
            syncExtensionBlocks(level, pos, facing);
            if (!isClient && this.extension <= 1.0E-5F && this.targetExtension == 0 && state.getValue(ShulkerPistonBlock.EXTENDED)) {
                level.setBlock(pos, state.setValue(ShulkerPistonBlock.EXTENDED, false), Block.UPDATE_CLIENTS);
            }
            if (prev == (float) getMaxExtension(state) || this.extension == target) {
                doNeighborUpdates(level, pos, state);
            }
        } else if (this.stopGraceTicks > 0) {
            this.stopGraceTicks--;
        }

        if (this.extension > 1.0E-5F || state.getValue(ShulkerPistonBlock.EXTENDED)) {
            this.closedTicks = 0;
        } else if (this.closedTicks < 3) {
            this.closedTicks++;
        }
    }

    public boolean isVisuallyClosed() {
        return this.closedTicks >= 3 && this.extension <= 1.0E-5F && this.targetExtension == 0;
    }

    private void syncExtensionBlocks(Level level, BlockPos pos, Direction facing) {
        int neededCells = (int) Math.ceil(this.extension - 1.0E-5F);
        int maxExtension = this.getMaxExtension();
        int flags = VersionCompat.isClientSide(level) ? Block.UPDATE_CLIENTS : Block.UPDATE_ALL;
        for (int d = 1; d <= maxExtension; d++) {
            BlockPos cellPos = pos.relative(facing, d);
            BlockState cellState = level.getBlockState(cellPos);
            if (d <= neededCells) {
                if (!isOwnExtension(cellState, facing, d)
                        && (cellState.isAir() || (cellState.canBeReplaced() && cellState.getCollisionShape(level, cellPos).isEmpty()))) {
                    BlockState extState = ModRegistry.SHULKER_PISTON_EXTENSION_BLOCK.defaultBlockState()
                            .setValue(ShulkerPistonExtensionBlock.FACING, facing)
                            .setValue(ShulkerPistonExtensionBlock.DISTANCE, d);
                    level.setBlock(cellPos, extState, flags);
                }
            } else if (isOwnExtension(cellState, facing, d)) {
                level.setBlock(cellPos, Blocks.AIR.defaultBlockState(), flags);
            }
        }
    }

    private static void doNeighborUpdates(Level level, BlockPos pos, BlockState state) {
        state.updateNeighbourShapes(level, pos, 3);
        VersionCompat.updateNeighbors(level, pos, state.getBlock());
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == EVENT_SET_TARGET) {
            this.targetExtension = Mth.clamp(param, 0, this.getMaxExtension());
            return true;
        }
        if (id == EVENT_SET_POWER_MASK) {
            this.poweredMask = param;
            return true;
        }
        return super.triggerEvent(id, param);
    }

    public AABB getLidBoundingBox(Direction facing) {
        return getLidBoundingBox(facing, this.extension);
    }

    public AABB getCollisionLidBoundingBox(Direction facing, boolean clientSide) {
        float ext = this.extension;
        if (!clientSide && (this.isElevating() || this.stopGraceTicks > 0)) {
            ext = Math.max(0.0F, this.extension - SPEED_PER_TICK * 2.0F);
        }
        return getLidBoundingBox(facing, ext);
    }

    public boolean isElevating() {
        return this.extension < (float) this.targetExtension;
    }

    @Nullable
    public AABB getBarrierBoundingBox(Direction facing) {
        if (this.extension <= 0.5F) {
            return null;
        }
        double near = LID_HEIGHT; // 0.75 (top of the piston base)
        double far = (1.0 - LID_HEIGHT) + this.extension; // 0.25 + ext (bottom of the shulker lid)
        if (far <= near + 1.0E-5) {
            return null;
        }
        return switch (facing) {
            case UP -> new AABB(0.0, near, 0.0, 1.0, far, 1.0);
            case DOWN -> new AABB(0.0, 1.0 - far, 0.0, 1.0, 1.0 - near, 1.0);
            case SOUTH -> new AABB(0.0, 0.0, near, 1.0, 1.0, far);
            case NORTH -> new AABB(0.0, 0.0, 1.0 - far, 1.0, 1.0, 1.0 - near);
            case EAST -> new AABB(near, 0.0, 0.0, far, 1.0, 1.0);
            case WEST -> new AABB(1.0 - far, 0.0, 0.0, 1.0 - near, 1.0, 1.0);
        };
    }

    public static AABB getLidBoundingBox(Direction facing, float ext) {
        double near = (1.0 - LID_HEIGHT) + ext; // 0.25 + ext
        double far = 1.0 + ext;
        return switch (facing) {
            case UP -> new AABB(0.0, near, 0.0, 1.0, far, 1.0);
            case DOWN -> new AABB(0.0, 1.0 - far, 0.0, 1.0, 1.0 - near, 1.0);
            case SOUTH -> new AABB(0.0, 0.0, near, 1.0, 1.0, far);
            case NORTH -> new AABB(0.0, 0.0, 1.0 - far, 1.0, 1.0, 1.0 - near);
            case EAST -> new AABB(near, 0.0, 0.0, far, 1.0, 1.0);
            case WEST -> new AABB(1.0 - far, 0.0, 0.0, 1.0 - near, 1.0, 1.0);
        };
    }

    public float getExtension(float partialTick) {
        return Mth.lerp(partialTick, this.extensionOld, this.extension);
    }

    public boolean isClosed() {
        return this.extension <= 1.0E-5F && this.targetExtension == 0;
    }

    public boolean isRetracting() {
        return this.extension > (float) this.targetExtension;
    }

    @Override
    public void setRemoved() {
        if (this.level != null && VersionCompat.isClientSide(this.level)) {
            ShulkerBarrierParticles.clearFor(this.worldPosition);
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putFloat("Extension", this.extension);
        output.putInt("TargetExtension", this.targetExtension);
        output.putInt("DesiredExtension", this.desiredExtension);
        output.putInt("PoweredMask", this.poweredMask);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int maxExtension = this.getMaxExtension();
        this.extension = Mth.clamp(input.getFloatOr("Extension", 0.0F), 0.0F, (float) maxExtension);
        this.extensionOld = this.extension;
        this.targetExtension = Mth.clamp(input.getIntOr("TargetExtension", 0), 0, maxExtension);
        this.desiredExtension = Mth.clamp(input.getIntOr("DesiredExtension", 0), 0, maxExtension);
        this.poweredMask = input.getIntOr("PoweredMask", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(this.getMaxExtension() + 1.0);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
