package net.multyfora.sta.turbine;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.multyfora.sta.SplittheAtom;
import net.multyfora.sta.vat.NozzleWrench;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TurbinePortBlock extends Block implements IBE<TurbinePortBlockEntity>, IWrenchable,
        IProxyHoveringInformation {

    public enum Role {
        INLET, EXHAUST
    }

    public static final DirectionProperty OPENING = DirectionProperty.create("opening");
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShaper UPPER_INLET = VoxelShaper.forHorizontal(Shapes.or(
            box(2, 0, 2, 14, 2, 14), box(3, 2, 3, 13, 16, 13), box(13, 2, 5, 16, 7, 11)), Direction.EAST);
    private static final VoxelShape EXHAUST_SHAPE = Shapes.or(box(2, 14, 2, 14, 16, 14), box(2, 10, 2, 14, 12, 14),
            box(3, 0, 3, 13, 14, 13));

    private static final VoxelShaper EXHAUST = VoxelShaper.forDirectional(EXHAUST_SHAPE, Direction.DOWN);
    private static final VoxelShaper SIDE_INLET = VoxelShaper.forHorizontal(Shapes.or(
            box(2, 2, 14, 14, 14, 16), box(3, 3, 0, 13, 13, 14), box(13, 5, 9, 16, 11, 14)), Direction.NORTH);
    private static final VoxelShaper LOWER_INLET = VoxelShaper.forHorizontal(Shapes.or(
            box(2, 14, 2, 14, 16, 14), box(3, 0, 3, 13, 14, 13), box(13, 9, 5, 16, 14, 11)), Direction.EAST);

    private final Role role;

    public TurbinePortBlock(Role role, Properties properties) {
        super(properties);
        this.role = role;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.EAST)
                .setValue(OPENING, role == Role.INLET ? Direction.UP : Direction.DOWN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPENING);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)))
                .setValue(OPENING, rotation.rotate(state.getValue(OPENING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(OPENING, mirror.mirror(state.getValue(OPENING)));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(properties -> new TurbinePortBlock(role, properties));
    }

    public Role role() {
        return role;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction opening = state.getValue(OPENING);
        if (role == Role.EXHAUST) {
            return EXHAUST.get(opening);
        }
        return switch (opening) {
            case UP -> UPPER_INLET.get(state.getValue(FACING));
            case DOWN -> LOWER_INLET.get(state.getValue(FACING));
            default -> SIDE_INLET.get(opening);
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return TurbineStructure.dye(stack, level, pos, player);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return NozzleWrench.use(state, context);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos,
            Player player) {
        return SplittheAtom.STEEL_CASING_ITEM.toStack();
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        BlockPos controller = level.getBlockEntity(pos) instanceof TurbinePortBlockEntity port ? port.controllerPos() : null;
        return controller == null ? pos : controller;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !movedByPiston
                && level.getBlockEntity(pos) instanceof TurbinePortBlockEntity port) {
            BlockPos controller = port.controllerPos();
            port.leaveTurbine();
            TurbineStructure.breakUp(level, controller);
        }
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() ? null : TurbinePortBlockEntity.ticker();
    }

    @Override
    public Class<TurbinePortBlockEntity> getBlockEntityClass() {
        return TurbinePortBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TurbinePortBlockEntity> getBlockEntityType() {
        return SplittheAtom.TURBINE_PORT_ENTITY.get();
    }
}
