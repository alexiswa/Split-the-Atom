package net.multyfora.sta;

import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;

import net.createmod.catnip.lang.FontHelper;
import net.multyfora.sta.fluid.StaFluids;
import net.multyfora.sta.instrument.Instruments;

import net.minecraft.world.item.Item;

import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class StaTooltips {

    private StaTooltips() {
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            register(StaFluids.MINERAL_BRINE_BUCKET.get());
            register(SplittheAtom.SMART_PISTON_ITEM.get());
            register(SplittheAtom.TIMED_FUSE.get());
            register(SplittheAtom.ALTITUDE_FUSE.get());
            register(SplittheAtom.IMPACT_FUSE.get());
            register(Instruments.SYSTEM_LINK_ITEM.get());
            Instruments.INSTRUMENT_ITEMS.forEach(item -> register(item.get(), "block.sta.instrument"));
            register(SplittheAtom.NUCLEAR_BOMB_SMALL_ITEM.get(), "block.sta.nuclear_bomb");
            register(SplittheAtom.NUCLEAR_BOMB_MEDIUM_ITEM.get(), "block.sta.nuclear_bomb");
            register(SplittheAtom.NUCLEAR_BOMB_LARGE_ITEM.get(), "block.sta.nuclear_bomb");
        });
    }

    private static void register(Item item, String key) {
        ItemDescription.useKey(item, key);
        register(item);
    }

    private static void register(Item item) {
        TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
    }
}
