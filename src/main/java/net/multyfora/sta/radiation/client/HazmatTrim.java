package net.multyfora.sta.radiation.client;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

final class HazmatTrim {

    private static final Set<Direction> ALL = EnumSet.allOf(Direction.class);
    private static final Set<Direction> SIDES = EnumSet.complementOf(EnumSet.of(Direction.UP, Direction.DOWN));
    private static final Set<Direction> SHOULDERS = EnumSet.complementOf(EnumSet.of(Direction.UP));

    private HazmatTrim() {
    }

    static ModelPart outer(boolean netherite) {
        return new ModelPart(List.of(), Map.of(
                "head", part(new ModelPart.Cube(0, 0, -4, -8, -4, 8, 8, 8, 1, 1, 1, false, 64, 32, ALL)),
                "hat", part(),
                "body", part(new ModelPart.Cube(16, 16, -4, 0, -2, 8, 12, 4, 0.5F, 0.5F, 1, false, 64, 32, ALL)),
                "right_arm", sleeve(false, netherite),
                "left_arm", sleeve(true, netherite),
                "right_leg", boot(false),
                "left_leg", boot(true)));
    }

    static ModelPart inner() {
        return new ModelPart(List.of(), Map.of(
                "head", part(),
                "hat", part(),
                "body", part(new ModelPart.Cube(16, 23, -4, 8, -2, 8, 5, 4, 0.4F, -0.6F, 0.4F, false, 64, 32, SIDES)),
                "right_arm", part(),
                "left_arm", part(),
                "right_leg", leg(false),
                "left_leg", leg(true)));
    }

    private static ModelPart sleeve(boolean left, boolean netherite) {
        float x = left ? -0.875F : -3.125F;
        ModelPart.Cube arm = new ModelPart.Cube(40, 16, x, -2, -2, 4, 12, 4, 0.5F, 0.5F, 0.5F, left, 64, 32, ALL);
        if (!netherite) {
            return part(arm);
        }
        return part(arm, new ModelPart.Cube(40, 16, x, -2.75F, -2, 4, 3, 4, 1.04F, 0.04F, 1.04F, left, 64, 32, SHOULDERS));
    }

    private static ModelPart boot(boolean left) {
        float x = left ? -1.75F : -2.25F;
        return part(new ModelPart.Cube(0, 22, x, 6.5F, -2, 4, 6, 4, 0.65F, 0.15F, 0.65F, left, 64, 32, SIDES));
    }

    private static ModelPart leg(boolean left) {
        float x = left ? -1.875F : -2.125F;
        return part(new ModelPart.Cube(0, 16, x, 0, -2, 4, 12, 4, 0.5F, 0.5F, 0.5F, left, 64, 32, ALL));
    }

    private static ModelPart part(ModelPart.Cube... cubes) {
        return new ModelPart(List.of(cubes), Map.of());
    }
}
