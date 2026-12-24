package com.fdimo.shulkerpistons.block.entity;

import com.fdimo.shulkerpistons.ModRegistry;
import com.fdimo.shulkerpistons.compat.VersionCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ShulkerMovingBlockEntity extends BlockEntity {

    private BlockState movedState = Blocks.AIR.defaultBlockState();
    private Direction direction = Direction.UP;
    private float progress;
    private float progressO;

    @Nullable
    private BlockPos pistonPos;
    private int stepBase;
    private boolean extending = true;
    private int settleDelayTicks;

    public ShulkerMovingBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.SHULKER_MOVING_BLOCK_ENTITY, pos, state);
    }

    public ShulkerMovingBlockEntity(
            BlockPos pos,
            BlockState state,
            BlockState movedState,
            Direction direction,
            @Nullable BlockPos pistonPos,
            int stepBase,
            boolean extending
    ) {
        this(pos, state);
        this.movedState = movedState;
        this.direction = direction;
        this.pistonPos = pistonPos != null ? pistonPos.immutable() : null;
        this.stepBase = stepBase;
        this.extending = extending;
    }

    public BlockState getMovedState() {
        return this.movedState;
    }

    public Direction getDirection() {
        return this.direction;
    }

    @Nullable
    private ShulkerPistonBlockEntity getOwningPiston() {
        if (this.level != null && this.pistonPos != null
                && this.level.getBlockEntity(this.pistonPos) instanceof ShulkerPistonBlockEntity piston) {
            return piston;
        }
        return null;
    }

    public float getProgress(float partialTick) {
        ShulkerPistonBlockEntity piston = this.getOwningPiston();
        if (piston != null) {
            float ext = piston.getExtension(partialTick);
            float linked = this.extending ? (ext - this.stepBase) : (this.stepBase - ext);
            return Math.clamp(linked, 0.0F, 1.0F);
        }
        return Math.clamp(Mth.lerp(partialTick, this.progressO, this.progress), 0.0F, 1.0F);
    }

    public float getXOff(float partialTick) {
        return this.direction.getStepX() * (this.getProgress(partialTick) - 1.0F);
    }

    public float getYOff(float partialTick) {
        return this.direction.getStepY() * (this.getProgress(partialTick) - 1.0F);
    }

    public float getZOff(float partialTick) {
        return this.direction.getStepZ() * (this.getProgress(partialTick) - 1.0F);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ShulkerMovingBlockEntity self) {
        self.progressO = self.progress;

        ShulkerPistonBlockEntity piston = self.getOwningPiston();
        float next;
        if (piston != null) {
            float ext = piston.getExtension(1.0F);
            float linked = self.extending ? (ext - self.stepBase) : (self.stepBase - ext);
            next = linked < -1.0E-4F ? 1.0F : Math.clamp(linked, self.progress, 1.0F);
        } else {
            next = Math.min(1.0F, self.progress + ShulkerPistonBlockEntity.SPEED_PER_TICK);
        }

        if (1.0F - next < 1.0E-4F) {
            next = 1.0F;
        }

        if (self.progressO >= 1.0F) {
            if (!VersionCompat.isClientSide(level)) {
                if (self.settleDelayTicks < 2) {
                    self.settleDelayTicks++;
                    return;
                }
                self.finish(level, pos);
            }
            return;
        }

        if (self.direction == Direction.DOWN) {
            self.progress = next;
            self.moveEntities(level, pos, self.progressO, next);
        } else {
            self.moveEntities(level, pos, self.progressO, next);
            self.progress = next;
        }
    }

    public void finalTick() {
        if (this.level != null && !VersionCompat.isClientSide(this.level) && !this.isRemoved()) {
            this.progress = 1.0F;
            this.progressO = 1.0F;
            this.finish(this.level, this.worldPosition);
        }
    }

    private void finish(Level level, BlockPos pos) {
        if (level.getBlockState(pos).is(ModRegistry.SHULKER_MOVING_BLOCK)) {
            BlockState finalState = Block.updateFromNeighbourShapes(this.movedState, level, pos);
            if (finalState.isAir()) {
                level.setBlock(pos, this.movedState, Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_CLIENTS);
                Block.updateOrDestroy(this.movedState, finalState, level, pos, Block.UPDATE_ALL);
            } else {
                level.setBlock(pos, finalState, Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
                VersionCompat.notifyNeighborChanged(level, pos, finalState.getBlock());
            }
        }
    }

    private void moveEntities(Level level, BlockPos pos, float oldProg, float newProg) {
        VoxelShape shape = this.movedState.getCollisionShape(level, pos);
        if (shape.isEmpty()) {
            return;
        }
        AABB bounds = shape.bounds();
        double oldOff = oldProg - 1.0;
        double newOff = newProg - 1.0;
        AABB oldBox = bounds.move(
                pos.getX() + this.direction.getStepX() * oldOff,
                pos.getY() + this.direction.getStepY() * oldOff,
                pos.getZ() + this.direction.getStepZ() * oldOff
        );
        AABB newBox = bounds.move(
                pos.getX() + this.direction.getStepX() * newOff,
                pos.getY() + this.direction.getStepY() * newOff,
                pos.getZ() + this.direction.getStepZ() * newOff
        );
        ShulkerPhysics.moveCollidedEntities(level, this.direction, oldBox, newBox, newProg - oldProg, true);
    }

    public VoxelShape getCollisionShape(BlockGetter level, BlockPos pos, boolean isClient) {
        VoxelShape shape = this.movedState.getCollisionShape(level, pos);
        if (shape.isEmpty()) {
            return Shapes.empty();
        }
        float prog = this.progress;
        if (!isClient && this.direction == Direction.UP && (prog < 1.0F || this.settleDelayTicks < 2)) {
            prog = Math.max(0.0F, prog - ShulkerPistonBlockEntity.SPEED_PER_TICK * 2.0F);
        }
        double offset = prog - 1.0;
        return shape.move(
                this.direction.getStepX() * offset,
                this.direction.getStepY() * offset,
                this.direction.getStepZ() * offset
        );
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        VersionCompat.writeBlockState(output, "MovedState", this.movedState);
        output.putInt("Facing", this.direction.get3DDataValue());
        output.putFloat("Progress", this.progress);
        output.putInt("StepBase", this.stepBase);
        output.putBoolean("Extending", this.extending);
        if (this.pistonPos != null) {
            output.putInt("PistonX", this.pistonPos.getX());
            output.putInt("PistonY", this.pistonPos.getY());
            output.putInt("PistonZ", this.pistonPos.getZ());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.movedState = VersionCompat.readBlockState(input, "MovedState");
        this.direction = Direction.from3DDataValue(input.getIntOr("Facing", Direction.UP.get3DDataValue()));
        this.progress = Math.clamp(input.getFloatOr("Progress", 0.0F), 0.0F, 1.0F);
        this.progressO = this.progress;
        this.stepBase = input.getIntOr("StepBase", 0);
        this.extending = input.getBooleanOr("Extending", true);
        if (input.getInt("PistonX").isPresent()) {
            this.pistonPos = new BlockPos(
                    input.getIntOr("PistonX", 0),
                    input.getIntOr("PistonY", 0),
                    input.getIntOr("PistonZ", 0)
            );
        } else {
            this.pistonPos = null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(1.0);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
