package net.multyfora.sta.piston;

import java.util.List;

import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.VoxelShaper;
import net.multyfora.sta.SplittheAtom;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SmartPistonBlock extends DirectionalAxisKineticBlock implements IBE<SmartPistonBlockEntity> {

    private static final VoxelShaper BODY = VoxelShaper.forDirectional(Shapes.or(
            box(2, 4, 5, 14, 12, 11), box(5, 4, 2, 11, 12, 14), box(3, 4, 3, 13, 12, 13),
            box(4, 12, 4, 12, 16, 12)), Direction.DOWN);
    private static final VoxelShaper SHAFT = VoxelShaper.forAxis(box(0, 6, 6, 16, 10, 10), Direction.Axis.X);
    private static final VoxelShaper HEAD = VoxelShaper.forDirectional(Shapes.or(
            box(0, 0, 0, 16, 2, 16), box(1, 2, 1, 15, 3, 15), box(2, 3, 2, 14, 4, 14)), Direction.DOWN);

    public SmartPistonBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        VoxelShape body = Shapes.or(BODY.get(facing), SHAFT.get(getRotationAxis(state)));
        return level.getBlockEntity(pos) instanceof SmartPistonBlockEntity be && be.extended()
                ? body : Shapes.or(body, HEAD.get(facing));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof SmartPistonBlockEntity be && be.extended())
            return InteractionResult.PASS;
        return super.onWrenched(state, context);
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return side != null && side.getOpposite() != state.getValue(FACING);
    }

    static int drive(Level level, BlockPos pos, Direction facing) {
        int extend = 0;
        for (Direction side : Iterate.directions) {
            if (side.getAxis() != facing.getAxis())
                extend = Math.max(extend, level.getSignal(pos.relative(side), side));
        }
        Direction rear = facing.getOpposite();
        return extend - level.getSignal(pos.relative(rear), rear);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SmartPistonBlockEntity be ? be.comparatorSignal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("sta.smart_piston.limit", SmartPistonBlockEntity.RATING).withStyle(ChatFormatting.GOLD));
    }

    @Override
    public Class<SmartPistonBlockEntity> getBlockEntityClass() {
        return SmartPistonBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SmartPistonBlockEntity> getBlockEntityType() {
        return SplittheAtom.SMART_PISTON_ENTITY.get();
    }

    public static class Head extends Block {
        public Head(Properties properties) {
            super(properties);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return HEAD.get(state.getValue(FACING));
        }
    }
}
