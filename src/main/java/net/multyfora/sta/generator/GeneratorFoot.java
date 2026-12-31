package net.multyfora.sta.generator;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

enum GeneratorFoot {
    EAST(1, 0, 0),
    NORTH(0, -1, 90),
    WEST(-1, 0, 180),
    SOUTH(0, 1, 270),
    SOUTH_EAST(1, 1, 0),
    NORTH_EAST(1, -1, 90),
    NORTH_WEST(-1, -1, 180),
    SOUTH_WEST(-1, 1, 270);

    private static final List<GeneratorFoot> ALONG_X = List.of(NORTH, SOUTH);
    private static final List<GeneratorFoot> ALONG_Z = List.of(EAST, WEST);
    private static final List<GeneratorFoot> BASE = List.of(SOUTH_EAST, NORTH_EAST, NORTH_WEST, SOUTH_WEST);

    private final int x;
    private final int z;
    final int angle;

    GeneratorFoot(int x, int z, int angle) {
        this.x = x;
        this.z = z;
        this.angle = angle;
    }

    static List<GeneratorFoot> of(BlockState state) {
        if (state.getValue(GeneratorBlock.CORE) == GeneratorCore.NONE) {
            return List.of();
        }
        return switch (state.getValue(GeneratorBlock.AXIS)) {
            case X -> ALONG_X;
            case Z -> ALONG_Z;
            case Y -> switch (state.getValue(GeneratorBlock.SEGMENT)) {
                case FRONT, SINGLE -> BASE;
                case MIDDLE, BACK -> List.of();
            };
        };
    }

    BlockPos support(BlockPos center, GeneratorCore core) {
        int radius = core.width() / 2;
        return center.offset(x * radius, x != 0 && z != 0 ? -1 : -radius - 1, z * radius);
    }

    static boolean supported(BlockGetter level, BlockPos below) {
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }
}
