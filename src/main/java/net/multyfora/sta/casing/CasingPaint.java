package net.multyfora.sta.casing;

import java.util.Locale;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public enum CasingPaint implements StringRepresentable {
    UNPAINTED, WHITE, ORANGE, MAGENTA, LIGHT_BLUE, YELLOW, LIME, PINK, GRAY, LIGHT_GRAY,
    CYAN, PURPLE, BLUE, BROWN, GREEN, RED, BLACK;

    public static final EnumProperty<CasingPaint> PAINT = EnumProperty.create("paint", CasingPaint.class);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ItemInteractionResult use(ItemStack stack, Level level, BlockPos pos, Player player,
            Predicate<CasingPaint> paint) {
        DyeColor dye = DyeColor.getColor(stack);
        if (dye == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && paint.test(valueOf(dye.name()))) {
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
