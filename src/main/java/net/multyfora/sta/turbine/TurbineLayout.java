package net.multyfora.sta.turbine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;

public record TurbineLayout(BlockPos chest, Direction flow, List<TurbinePart> parts, Mounts mounts) {

    public record Mounts(Direction chestSide, Direction hoodSide, boolean swapped) {
        static final Mounts DEFAULT = new Mounts(Direction.UP, Direction.DOWN, false);

        CompoundTag write() {
            CompoundTag tag = new CompoundTag();
            tag.putString("ChestSide", chestSide.getSerializedName());
            tag.putString("HoodSide", hoodSide.getSerializedName());
            tag.putBoolean("Swapped", swapped);
            return tag;
        }

        static Mounts read(CompoundTag tag, Direction flow) {
            Direction chest = Direction.byName(tag.getString("ChestSide"));
            Direction hood = Direction.byName(tag.getString("HoodSide"));
            if (chest == null || hood == null || chest.getAxis() == flow.getAxis() || hood.getAxis() == flow.getAxis()) {
                return DEFAULT;
            }
            return new Mounts(chest, hood, tag.getBoolean("Swapped"));
        }
    }

    public TurbineLayout(BlockPos chest, Direction flow, List<TurbinePart> parts) {
        this(chest, flow, parts, Mounts.DEFAULT);
    }

    public record CasingCell(BlockPos pos, Direction towardAxis, boolean corner) {
    }

    public TurbineLayout {
        parts = List.copyOf(parts);
    }

    public int length() {
        return parts.size();
    }

    public TurbinePart partAt(int index) {
        return parts.get(index);
    }

    public TurbineSize size() {
        return TurbineSize.of(parts);
    }

    public int radius(int index) {
        TurbinePart part = parts.get(index);
        if (part.blading()) {
            return part.bladeRadius();
        }
        return parts.get(index == 0 ? 1 : index - 1).bladeRadius();
    }

    public BlockPos axial(int index) {
        return chest.relative(flow, index);
    }

    public BlockPos hood() {
        return axial(length() - 1);
    }

    public Direction inletOpening() {
        return mounts.swapped ? mounts.hoodSide : mounts.chestSide;
    }

    public Direction exhaustOpening() {
        return mounts.swapped ? mounts.chestSide : mounts.hoodSide;
    }

    public BlockPos portAt(boolean hoodEnd, Direction opening) {
        int index = hoodEnd ? length() - 1 : 0;
        return axial(index).relative(opening, radius(index) + 1);
    }

    public BlockPos inletPort() {
        return portAt(mounts.swapped, inletOpening());
    }

    public BlockPos exhaustPort() {
        return portAt(!mounts.swapped, exhaustOpening());
    }

    public BlockPos shaftOutput() {
        return hood().relative(flow);
    }

    public Direction across() {
        return flow.getClockWise();
    }

    public int blading() {
        return length() - 2;
    }

    public List<CasingCell> casingCells() {
        List<CasingCell> cells = new ArrayList<>();
        Direction across = across();
        for (int i = 0; i < length(); i++) {
            int radius = radius(i);
            BlockPos centre = axial(i);
            for (int side = -radius; side <= radius; side++) {
                for (int up = -radius; up <= radius; up++) {
                    if (!TurbinePart.inCasing(radius, side, up)) {
                        continue;
                    }
                    Direction toward = up != 0 ? (up > 0 ? Direction.DOWN : Direction.UP)
                            : (side > 0 ? across.getOpposite() : across);
                    cells.add(new CasingCell(centre.relative(across, side).above(up), toward,
                            TurbinePart.corner(radius, side, up)));
                }
            }
        }
        return cells;
    }

    public ByteArrayTag writeParts() {
        byte[] bytes = new byte[parts.size()];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) parts.get(i).ordinal();
        }
        return new ByteArrayTag(bytes);
    }

    public static List<TurbinePart> readParts(byte[] bytes) {
        List<TurbinePart> parts = new ArrayList<>();
        TurbinePart[] all = TurbinePart.values();
        for (byte b : bytes) {
            if (b >= 0 && b < all.length) {
                parts.add(all[b]);
            }
        }
        return parts;
    }
}
