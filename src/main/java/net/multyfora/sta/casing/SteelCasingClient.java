package net.multyfora.sta.casing;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;

import org.jetbrains.annotations.Nullable;

import net.multyfora.sta.SplittheAtom;
import net.multyfora.sta.reactor.ControlRodGuideBlock;
import net.multyfora.sta.vat.ReactorGlassCasingBlock;
import net.multyfora.sta.vat.SteelVatBlock;
import net.multyfora.sta.vat.SteelVatStructure;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@OnlyIn(Dist.CLIENT)
public class SteelCasingClient {

    public static final CTSpriteShiftEntry CASING = CTSpriteShifter.getCT(
            AllCTTypes.OMNIDIRECTIONAL,
            ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "block/steel_casing"),
            ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "block/steel_casing_connected"));

    public static final ConnectedTextureBehaviour BEHAVIOUR = new EncasedCTBehaviour(CASING);

    private static final Map<CasingPaint, VatTextures> VAT = new EnumMap<>(CasingPaint.class);

    private record VatTextures(CTSpriteShiftEntry side, CTSpriteShiftEntry glass, CTSpriteShiftEntry horizontal,
            CTSpriteShiftEntry top, CTSpriteShiftEntry bottom, CTSpriteShiftEntry portTop, CTSpriteShiftEntry portBottom) {
    }

    static {
        for (CasingPaint paint : CasingPaint.values()) {
            VAT.put(paint, new VatTextures(
                    connected(paint, "side", "reactor_casing", "reactor_casing"),
                    connected(paint, "glass", "reactor_glass_casing", "reactor_glass_casing"),
                    connected(paint, "glass_horizontal", "reactor_glass_casing_horizontal", "reactor_glass_casing_horizontal"),
                    connected(paint, "top", "reactor_casing_top", "reactor_casing_top"),
                    connected(paint, "bottom", "reactor_casing_bottom", "reactor_casing_bottom"),
                    connected(paint, "top", "reactor_casing", "reactor_casing_top"),
                    connected(paint, "bottom", "reactor_casing", "reactor_casing_bottom")));
        }
    }

    private static CTSpriteShiftEntry connected(CasingPaint paint, String folder, String source, String target) {
        String sheet = target + "_connected";
        if (paint != CasingPaint.UNPAINTED) {
            sheet = "reactor_casing/" + folder + "/" + sheet + "_" + paint.getSerializedName();
        }
        return CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "block/" + source),
                ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "block/" + sheet));
    }

    private static class ReactorGlassCTBehaviour extends ConnectedTextureBehaviour.Base {

        @Override
        public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
            VatTextures textures = VAT.get(state.getValue(CasingPaint.PAINT));
            return direction.getAxis() == Direction.Axis.Y ? textures.horizontal : textures.glass;
        }
    }

    private static class ReactorCasingCTBehaviour extends ConnectedTextureBehaviour.Base {

        private static boolean hasRotatedCasing(BlockState state) {
            return state.getValue(SteelVatBlock.PORT) != SteelVatStructure.Port.NONE;
        }

        @Override
        public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
            VatTextures textures = VAT.get(state.getValue(CasingPaint.PAINT));
            boolean guideOrPort = state.getBlock() instanceof ControlRodGuideBlock || hasRotatedCasing(state);
            return switch (direction) {
                case UP -> guideOrPort ? textures.portTop : textures.top;
                case DOWN -> guideOrPort ? textures.portBottom : textures.bottom;
                default -> textures.side;
            };
        }

        @Override
        protected Direction getUpDirection(BlockAndTintGetter reader, BlockPos pos, BlockState state, Direction face) {
            return face.getAxis() == Direction.Axis.Y && hasRotatedCasing(state)
                    ? state.getValue(SteelVatBlock.FACING) : super.getUpDirection(reader, pos, state, face);
        }

        @Override
        protected Direction getRightDirection(BlockAndTintGetter reader, BlockPos pos, BlockState state, Direction face) {
            return face.getAxis() == Direction.Axis.Y && hasRotatedCasing(state)
                    ? state.getValue(SteelVatBlock.FACING).getCounterClockWise() : super.getRightDirection(reader, pos, state, face);
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
                BlockPos otherPos, Direction face) {
            return other.getBlock() instanceof SteelVatBlock && !(other.getBlock() instanceof ReactorGlassCasingBlock)
                    && !isBeingBlocked(state, reader, pos, otherPos, face);
        }
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        CreateClient.CASING_CONNECTIVITY.makeCasing(SplittheAtom.STEEL_CASING.get(), CASING);
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "steel_casing"),
                        model -> new CTModel(model, BEHAVIOUR));
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "steel_vat"),
                        model -> new CTModel(model, new ReactorCasingCTBehaviour()));
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "control_rod_guide"),
                        model -> new CTModel(model, new ReactorCasingCTBehaviour()));
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(ResourceLocation.fromNamespaceAndPath(SplittheAtom.MODID, "reactor_glass_casing"),
                        model -> new CTModel(model, new ReactorGlassCTBehaviour()));
    }
}
