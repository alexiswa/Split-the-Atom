package net.multyfora.sta.nuke;

import net.multyfora.sta.SplittheAtom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(SplittheAtom.MODID)
public class NukeDestructionTest {

    @GameTest(template = "empty16x32x16")
    public static void onlyGeneratedTerrainSlabsFollowTheGround(GameTestHelper helper) {
        helper.assertTrue(!NukeDestruction.isTerrain(Blocks.STONE_SLAB.defaultBlockState()), "vanilla slab");
        var id = ResourceLocation.fromNamespaceAndPath("terrain_slabs", "dirt_slab");
        BuiltInRegistries.BLOCK.getOptional(id).ifPresent(slab -> {
            var generated = (BooleanProperty) slab.getStateDefinition().getProperty("generated");
            helper.assertTrue(NukeDestruction.isTerrain(slab.defaultBlockState().setValue(generated, true)),
                    "generated slab treated as structure");
            helper.assertTrue(!NukeDestruction.isTerrain(slab.defaultBlockState().setValue(generated, false)),
                    "placed slab treated as ground");
        });
        helper.succeed();
    }

    @GameTest(template = "empty16x32x16")
    public static void removingSupportClearsSnowOutsideTheCurrentShell(GameTestHelper helper) {
        BlockPos pos = new BlockPos(7, 3, 7);
        helper.setBlock(pos, Blocks.STONE);
        helper.setBlock(pos.above(), Blocks.SNOW);
        helper.setBlock(pos.east(), Blocks.STONE);
        helper.setBlock(pos.east().above(), Blocks.SNOW);
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(pos));
        new NukeDestruction(helper.getLevel(), centre, 1.0D, centre.y, 42).tick(0.0D);
        helper.assertBlockPresent(Blocks.AIR, pos);
        helper.assertBlockPresent(Blocks.AIR, pos.above());
        helper.assertBlockPresent(Blocks.SNOW, pos.east().above());
        helper.succeed();
    }
}
