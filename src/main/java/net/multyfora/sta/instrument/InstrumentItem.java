package net.multyfora.sta.instrument;

import com.simibubi.create.content.redstone.displayLink.ClickToLinkBlockItem;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

public class InstrumentItem extends ClickToLinkBlockItem {

    public static final int RANGE = 128;

    public InstrumentItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public int getMaxDistanceFromSelection() {
        return RANGE;
    }

    @Override
    public String getMessageTranslationKey() {
        return "sta.instrument";
    }

    @Override
    public boolean isValidTarget(LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof SystemLinkBlock;
    }
}
