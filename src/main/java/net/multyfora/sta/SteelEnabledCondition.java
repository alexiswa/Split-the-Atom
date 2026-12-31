package net.multyfora.sta;

import com.mojang.serialization.MapCodec;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;

public record SteelEnabledCondition() implements ICondition {

    public static final MapCodec<SteelEnabledCondition> CODEC = MapCodec.unit(new SteelEnabledCondition());
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLE_STEEL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        ENABLE_STEEL = builder.define("enableSteel", true);
        SPEC = builder.build();
    }

    public static boolean enabled() {
        return !SPEC.isLoaded() || ENABLE_STEEL.get();
    }

    @Override
    public boolean test(IContext context) {
        return enabled();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
