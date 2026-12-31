package net.multyfora.sta.tower;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CoolingTowerSprayBlock extends CoolingTowerBlock {

    public static final MapCodec<CoolingTowerSprayBlock> CODEC = simpleCodec(CoolingTowerSprayBlock::new);

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(4, 5, 4, 12, 16, 12),
            Block.box(0, 5, 5, 16, 11, 11),
            Block.box(5, 5, 0, 11, 11, 16),
            Block.box(6, 3, 6, 10, 5, 10),
            Block.box(5, 0, 5, 11, 3, 11),
            Block.box(4, 1, 4, 12, 2, 12));

    public CoolingTowerSprayBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Part part() {
        return Part.SPRAY;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!oldState.is(this)) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighbor = pos.relative(direction);
                if (level.isLoaded(neighbor) && level.getBlockEntity(neighbor) instanceof CoolingTowerBlockEntity part) {
                    part.clearHeader();
                }
            }
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
