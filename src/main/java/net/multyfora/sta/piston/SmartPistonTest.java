package net.multyfora.sta.piston;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;

import net.multyfora.sta.SplittheAtom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(SplittheAtom.MODID)
public class SmartPistonTest {

    private static final BlockPos BASE = new BlockPos(6, 4, 6);

    private static SmartPistonBlockEntity place(GameTestHelper helper, int pressure) {
        helper.setBlock(BASE, SplittheAtom.SMART_PISTON.get().defaultBlockState()
                .setValue(SmartPistonBlock.FACING, Direction.UP)
                .setValue(SmartPistonBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        SmartPistonBlockEntity be = (SmartPistonBlockEntity) helper.getBlockEntity(BASE);
        var registries = helper.getLevel().registryAccess();
        var data = be.saveWithoutMetadata(registries);
        data.putDouble("Pressure", pressure);
        be.loadCustomOnly(data, registries);
        return be;
    }

    private static void motor(GameTestHelper helper, int rpm) {
        helper.setBlock(BASE.east(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(CreativeMotorBlock.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) helper.getBlockEntity(BASE.east())).generatedSpeed.setValue(rpm);
    }

    @GameTest(template = "empty16x32x16")
    public static void midStrokeBurstReleasesTheLoadAndLeavesTheShaft(GameTestHelper helper) {
        SmartPistonBlockEntity be = place(helper, 1198);
        helper.setBlock(BASE.above(), Blocks.GOLD_BLOCK);
        helper.runAfterDelay(1, () -> helper.setBlock(BASE.south(), Blocks.REDSTONE_BLOCK));
        helper.runAfterDelay(3, () -> {
            helper.setBlock(BASE.south(), Blocks.AIR);
            helper.assertTrue(be.extension(1) == 30 / 32f, "Two ticks at full signal");
            motor(helper, 256);
        });
        helper.runAfterDelay(24, () -> {
            helper.assertBlockPresent(Blocks.AIR, BASE);
            helper.assertBlockPresent(Blocks.GOLD_BLOCK, BASE.above(2));
            helper.assertBlockPresent(AllBlocks.CREATIVE_MOTOR.get(), BASE.east());
            helper.succeed();
        });
    }

    @GameTest(template = "empty16x40x16", timeoutTicks = 440)
    public static void oppositeSignalsBrakeAndFullStrokeReturnsTheLoad(GameTestHelper helper) {
        SmartPistonBlockEntity be = place(helper, 1100);
        helper.setBlock(BASE.above(), Blocks.GOLD_BLOCK);
        helper.setBlock(BASE.below(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(BASE.south(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!be.extended() && be.getCurrentValue() == 1100, "Balanced inputs hold position");
            helper.setBlock(BASE.below(), Blocks.AIR);
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(be.extension(1) == 32 && be.getCurrentValue() == 76, "Stops at full stroke");
            helper.setBlock(BASE.below(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(85, () -> {
            helper.assertTrue(be.extension(1) == 32 && be.getCurrentValue() == 76, "No pressure spent holding");
            motor(helper, 256);
        });
        helper.runAfterDelay(345, () -> helper.setBlock(BASE.east(), Blocks.AIR));
        helper.runAfterDelay(350, () -> {
            helper.assertTrue(be.getCurrentValue() >= 1024, "Shaft recharged for the return stroke");
            helper.setBlock(BASE.south(), Blocks.AIR);
        });
        helper.runAfterDelay(425, () -> {
            helper.assertTrue(!be.extended(), "Full stroke returns to the base");
            helper.assertBlockPresent(Blocks.GOLD_BLOCK, BASE.above());
            helper.succeed();
        });
    }

    @GameTest(template = "empty16x32x16")
    public static void oneRedstoneTickMovesOnePixelAndHolds(GameTestHelper helper) {
        SmartPistonBlockEntity be = place(helper, 100);
        helper.setBlock(BASE.above(), Blocks.GOLD_BLOCK);
        helper.setBlock(BASE.south().below(), Blocks.STONE);
        helper.runAfterDelay(2, () -> helper.setBlock(BASE.south(), Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE
                .defaultBlockState().setValue(BlockStateProperties.POWER, 1)));
        helper.runAfterDelay(4, () -> helper.setBlock(BASE.south(), Blocks.AIR));
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(be.extension(1) == 1 / 16f, "Expected one pixel, got " + be.extension(1));
            helper.assertTrue(be.getCurrentValue() == 98, "Only travel spends stored pressure");
            helper.assertBlockPresent(Blocks.AIR, BASE.above());
            helper.setBlock(BASE.below(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(!be.extended() && be.getCurrentValue() == 96, "Return costs the same as extension");
            helper.assertBlockPresent(Blocks.GOLD_BLOCK, BASE.above());
            helper.succeed();
        });
    }

    @GameTest(template = "empty16x32x16")
    public static void chargingDrivesBothSensorsAndStopsWithTheShaft(GameTestHelper helper) {
        SmartPistonBlockEntity be = place(helper, 0);
        helper.setBlock(BASE.north().below(), Blocks.STONE);
        helper.setBlock(BASE.north(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(BASE.south(), AllBlocks.THRESHOLD_SWITCH.getDefaultState()
                .setValue(ThresholdSwitchBlock.FACING, Direction.NORTH));
        var sensor = (ThresholdSwitchBlockEntity) helper.getBlockEntity(BASE.south());
        sensor.onWhenAbove = 40;
        sensor.offWhenBelow = 20;
        motor(helper, -256);
        helper.runAfterDelay(36, () -> helper.setBlock(BASE.east(), Blocks.AIR));
        helper.runAfterDelay(52, () -> {
            helper.assertTrue(be.getSpeed() == 0 && be.getCurrentValue() > 80 && be.getCurrentValue() < 160,
                    "Expected gradual charging from a reverse shaft, got " + be.getCurrentValue());
            helper.assertTrue(sensor.getStockLevel() == be.getCurrentValue() && sensor.getMaxLevel() == be.getMaxValue()
                    && sensor.isPowered(), "Threshold switch reads stored kPa");
            helper.assertTrue(helper.getLevel().getSignal(helper.absolutePos(BASE.north()), Direction.SOUTH) == 2,
                    "Comparator should read pressure band two");
            helper.assertTrue(!be.extended(), "Neither sensor should power the piston");
            helper.succeed();
        });
    }

    @GameTest(template = "empty16x32x16")
    public static void blockedTravelAndEmptyCylinderStopPrecisely(GameTestHelper helper) {
        SmartPistonBlockEntity be = place(helper, 70);
        helper.setBlock(BASE.above(3), Blocks.BEDROCK);
        helper.setBlock(BASE.south(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(be.extension(1) == 2 && be.getCurrentValue() == 6, "Stops flush with obstruction");
            helper.setBlock(BASE.south(), Blocks.AIR);
            helper.setBlock(BASE.below(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(be.extension(1) == 58 / 32f && be.getCurrentValue() == 0, "Stops when empty");
            helper.succeed();
        });
    }

    @GameTest(template = "empty16x32x16")
    public static void overpressureBreaksOnlyThePiston(GameTestHelper helper) {
        SmartPistonBlockEntity be = place(helper, SmartPistonBlockEntity.RATING);
        helper.assertTrue(be.comparatorSignal() == 15, "Full pressure signals before bursting");
        helper.setBlock(BASE.north(), Blocks.GLASS);
        helper.setBlock(BASE.above(), Blocks.GLASS);
        motor(helper, 64);
        helper.runAfterDelay(10, () -> {
            helper.assertBlockPresent(Blocks.AIR, BASE);
            helper.assertBlockPresent(Blocks.GLASS, BASE.north());
            helper.assertBlockPresent(Blocks.GLASS, BASE.above());
            helper.assertBlockPresent(AllBlocks.CREATIVE_MOTOR.get(), BASE.east());
            helper.succeed();
        });
    }
}
