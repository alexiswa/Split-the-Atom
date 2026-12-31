package net.multyfora.sta.radiation;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllShapes;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.equipment.armor.BacktankBlock;
import com.simibubi.create.content.equipment.armor.BacktankItem;
import com.simibubi.create.content.equipment.armor.BacktankItem.BacktankBlockItem;
import com.simibubi.create.content.equipment.armor.BaseArmorItem;
import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.createmod.catnip.math.VoxelShaper;
import net.multyfora.sta.SplittheAtom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class NetheriteHazmat {

    public static final String MATERIAL = "netherite_hazmat";
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, MATERIAL);
    public static final DeferredBlock<BacktankBlock> TANK = SplittheAtom.BLOCKS.register("netherite_hazmat_backtank",
            JacketBacktankBlock::new);
    public static final DeferredItem<BacktankBlockItem> PLACEABLE = SplittheAtom.ITEMS.registerItem(
            "netherite_hazmat_backtank_placeable",
            properties -> new BacktankBlockItem(TANK.get(), () -> NetheriteHazmat.SUIT.get(), properties));
    public static final DeferredItem<ArmorItem> HOOD = armor("hood", ArmorItem.Type.HELMET);
    public static final DeferredItem<BacktankItem> SUIT = SplittheAtom.ITEMS.registerItem("netherite_hazmat_suit",
            properties -> new BacktankItem(ArmorMaterials.NETHERITE, properties, TEXTURE, PLACEABLE) {
                @Override
                public Block getBlock() {
                    return AllBlocks.NETHERITE_BACKTANK.get();
                }
            },
            properties(ArmorItem.Type.CHESTPLATE));
    public static final DeferredItem<ArmorItem> TROUSERS = armor("trousers", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> BOOTS = armor("boots", ArmorItem.Type.BOOTS);

    private NetheriteHazmat() {
    }

    private static final class JacketBacktankBlock extends BacktankBlock {
        private static final VoxelShaper OUTLINE = VoxelShaper.forHorizontal(Shapes.or(AllShapes.BACKTANK,
                box(4, 2, 1, 12, 12, 3), box(6, 6, 0, 10, 10, 1),
                box(0, 5, 1, 4, 11, 5), box(12, 5, 1, 16, 11, 5),
                box(0, 1, 2, 4, 5, 6), box(12, 1, 2, 16, 5, 6)), Direction.NORTH);

        private JacketBacktankBlock() {
            super(BlockBehaviour.Properties.ofFullCopy(Blocks.NETHERITE_BLOCK).noOcclusion());
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return OUTLINE.get(state.getValue(HORIZONTAL_FACING));
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return AllShapes.BACKTANK;
        }
    }

    private static Item.Properties properties(ArmorItem.Type type) {
        return new Item.Properties().fireResistant().durability(type.getDurability(37));
    }

    private static DeferredItem<ArmorItem> armor(String name, ArmorItem.Type type) {
        return SplittheAtom.ITEMS.registerItem("netherite_hazmat_" + name,
                properties -> new BaseArmorItem(ArmorMaterials.NETHERITE, type, properties, TEXTURE), properties(type));
    }

    public static void register(IEventBus bus) {
        bus.addListener((BlockEntityTypeAddBlocksEvent event) -> event.modify(AllBlockEntityTypes.BACKTANK.get(), TANK.get()));
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(TANK.get(), () -> 4);
            GogglesItem.addIsWearingPredicate(player -> player.getItemBySlot(EquipmentSlot.HEAD).is(HOOD.get()));
        }));
    }

    public static void addToTab(CreativeModeTab.Output output) {
        output.accept(HOOD.get());
        output.accept(SUIT.get());
        output.accept(TROUSERS.get());
        output.accept(BOOTS.get());
    }
}
