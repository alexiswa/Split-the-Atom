package net.multyfora.sta.piston;

import java.util.Queue;
import java.util.Set;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.ContraptionCollider;
import com.simibubi.create.content.contraptions.TranslatingContraption;

import net.multyfora.sta.SplittheAtom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

public class SmartPistonContraption extends TranslatingContraption {

    @Override
    public ContraptionType getType() {
        return SplittheAtom.SMART_PISTON_CONTRAPTION.get();
    }

    @Override
    public boolean assemble(Level level, BlockPos pos) throws AssemblyException {
        Direction facing = level.getBlockState(pos).getValue(SmartPistonBlock.FACING);
        BlockPos front = pos.relative(facing);
        if (level.isOutsideBuildHeight(front) || !level.isLoaded(front) || !level.getWorldBorder().isWithinBounds(front))
            return false;
        if (!searchMovedStructure(level, pos, facing))
            return false;
        if (ContraptionCollider.isCollidingWithWorld(level, this, front, facing))
            return false;
        startMoving(level);
        return true;
    }

    @Override
    protected boolean addToInitialFrontier(Level level, BlockPos pos, Direction direction, Queue<BlockPos> frontier) {
        frontier.clear();
        BlockPos front = pos.relative(direction);
        if (!BlockMovementChecks.isBrittle(level.getBlockState(front)))
            frontier.add(front);
        return true;
    }

    @Override
    public void removeBlocksFromWorld(Level level, BlockPos offset) {
        super.removeBlocksFromWorld(level, offset);
        Direction facing = level.getBlockState(anchor).getValue(SmartPistonBlock.FACING);
        BlockState head = SplittheAtom.SMART_PISTON_HEAD.get().defaultBlockState().setValue(SmartPistonBlock.FACING, facing);
        blocks.put(BlockPos.ZERO, new StructureBlockInfo(BlockPos.ZERO, head, null));
        cachedColliders = null;
    }

    @Override
    protected boolean customBlockPlacement(LevelAccessor level, BlockPos pos, BlockState state) {
        return state.is(SplittheAtom.SMART_PISTON_HEAD.get());
    }

    @Override
    public Set<BlockPos> createColliders(Level level, Direction direction) {
        Set<BlockPos> colliders = super.createColliders(level, direction);
        StructureBlockInfo head = blocks.get(BlockPos.ZERO);
        if (head != null && head.state().getValue(SmartPistonBlock.FACING) == direction.getOpposite())
            colliders.remove(BlockPos.ZERO);
        return colliders;
    }
}
