package net.multyfora.sta.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.multyfora.sta.SplittheAtom;
import net.multyfora.sta.reactor.ControlRodGuideBlock;
import net.multyfora.sta.vat.SteelVatBlock;
import net.multyfora.sta.vat.SteelVatBlockEntity;
import net.multyfora.sta.vat.SteelVatStructure;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

final class ReactorScenes {

    private ReactorScenes() {
    }

    static void water(CreateSceneBuilder scene, BlockPos controller, float fill) {
        scene.world().modifyBlockEntity(controller, SteelVatBlockEntity.class, be -> be.getTank().setFluid(
                fill <= 0 ? FluidStack.EMPTY
                        : new FluidStack(Fluids.WATER, Math.round(be.getTank().getCapacity() * fill))));
    }

    static void fillGradually(CreateSceneBuilder scene, BlockPos controller, float from, float to, int steps,
            int ticksPerStep) {
        for (int i = 1; i <= steps; i++) {
            water(scene, controller, from + (to - from) * i / steps);
            scene.idle(ticksPerStep);
        }
    }

    static void structure(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("steel_vat_structure", "Building a Reactor Vessel");
        PonderFx.plate(scene);
        scene.showBasePlate();

        Selection ports = util.select().fromTo(4, 2, 1, 4, 3, 1).add(util.select().fromTo(1, 2, 4, 1, 3, 4))
                .add(util.select().fromTo(7, 2, 4, 7, 3, 4)).add(util.select().fromTo(4, 2, 7, 4, 3, 7));
        scene.world().modifyBlocks(ports, s -> s.setValue(SteelVatBlock.PORT, SteelVatStructure.Port.NONE)
                .setValue(SteelVatBlock.FACING, Direction.NORTH), false);

        Selection inside = util.select().position(4, 2, 4);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (SteelVatStructure.isInterior(dx, dz, 2)) {
                    inside = inside.add(util.select().position(4 + dx, 2, 4 + dz));
                }
            }
        }
        Vec3 northFloor = util.vector().blockSurface(util.grid().at(4, 1, 1), Direction.NORTH);
        Vec3 northWall = util.vector().blockSurface(util.grid().at(4, 4, 1), Direction.NORTH);

        scene.idle(10);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(20);
        PonderFx.line(scene, "The Steel Vat is the reactor's vessel. It is built in layers, starting with a solid floor")
                .key().at(northFloor).show();
        scene.overlay().showOutline(PonderPalette.WHITE, "footprint", util.select().layer(1), 100);
        PonderFx.line(scene, "Start with an odd width. Cut the same amount off each corner, or leave all four square")
                .at(util.vector().topOf(util.grid().at(2, 1, 2))).show();

        PonderFx.view(scene, -16, 59);
        scene.world().showSection(util.select().layer(2), Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "Copy the floor outline on every wall layer. This radius 2 diamond leaves 13 columns "
                        + "inside")
                .key().outline(inside).color(PonderPalette.GREEN)
                .at(util.vector().topOf(util.grid().at(4, 2, 4))).show();
        PonderFx.line(scene, "A wider vessel fits more fuel columns, and more fuel makes more heat")
                .at(util.vector().topOf(util.grid().at(4, 2, 4))).show();

        PonderFx.view(scene, -45, 28);
        Vec3 wallTop = util.vector().topOf(util.grid().at(3, 2, 1));
        scene.overlay().showControls(wallTop, Pointing.DOWN, 40)
                .withItem(new ItemStack(SplittheAtom.STEEL_VAT_ITEM.get()))
                .rightClick();
        scene.idle(10);
        scene.world().showSection(util.select().layer(3), Direction.DOWN);
        scene.idle(10);
        PonderFx.line(scene, "Place a Steel Vat on top of a wall to lay the whole ring at once. Sneak to place just one")
                .key().at(wallTop.add(0, 1, 0)).show();
        scene.world().showSection(util.select().layer(4), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().layer(5), Direction.DOWN);
        scene.idle(20);

        PonderFx.line(scene, "Floor and walls stand 4 to 32 blocks tall. A taller vessel holds more fuel and water")
                .at(northWall).show();
        PonderFx.line(scene, "The inside must stay clear: only Fuel Rods and Control Rods may stand in it. "
                        + "Its water is pumped in or poured from a bucket, never placed inside")
                .color(PonderPalette.RED).outline(inside.copy().add(util.select().fromTo(4, 3, 4, 4, 5, 4)))
                .at(util.vector().topOf(util.grid().at(4, 5, 4))).show();

        Selection windows = util.select().fromTo(2, 4, 2, 2, 5, 2).add(util.select().fromTo(3, 4, 1, 3, 5, 1))
                .add(util.select().fromTo(5, 4, 1, 5, 5, 1)).add(util.select().fromTo(1, 4, 3, 1, 5, 3));
        scene.world().setBlocks(windows, SplittheAtom.REACTOR_GLASS_CASING.get().defaultBlockState(), true);
        scene.idle(15);
        PonderFx.line(scene, "Reactor Glass Casing can stand in for any Steel Vat, so you can watch the core")
                .key().at(util.vector().blockSurface(util.grid().at(3, 5, 1), Direction.NORTH)).show();

        scene.world().showSection(util.select().layer(6), Direction.DOWN);
        scene.idle(20);
        PonderFx.view(scene, -67, 48);
        PonderFx.line(scene, "A complete lid seals the vessel. Only a sealed vessel can be held under pressure")
                .key().at(util.vector().topOf(util.grid().at(4, 6, 2))).show();

        scene.world().hideSection(util.select().layer(6), Direction.UP);
        scene.idle(25);
        PonderFx.line(scene, "Without a lid it is an open pool. It still runs, but its water boils at 100°C, "
                        + "too cool to raise useful steam")
                .at(util.vector().topOf(util.grid().at(4, 5, 2))).show();
        scene.world().showSection(util.select().layer(6), Direction.DOWN);
        scene.idle(15);

        PonderFx.view(scene, -12, 23);
        scene.world().restoreBlocks(ports);
        scene.effects().indicateSuccess(util.grid().at(4, 2, 1));
        scene.effects().indicateSuccess(util.grid().at(1, 2, 4));
        scene.idle(15);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(4, 3, 1), Direction.NORTH),
                Pointing.DOWN, 65).withItem(AllItems.WRENCH.asStack()).rightClick();
        PonderFx.line(scene, "Each flat side gets two nozzles. Use a Wrench on a nozzle, then another spot on that "
                        + "side to move it")
                .key().outline(ports).at(util.vector().blockSurface(util.grid().at(4, 3, 1), Direction.NORTH)).show();
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(4, 4, 1), Direction.NORTH),
                Pointing.DOWN, 35).withItem(AllItems.WRENCH.asStack()).rightClick();
        scene.idle(8);
        scene.world().modifyBlock(util.grid().at(4, 3, 1), s -> s.setValue(SteelVatBlock.PORT,
                SteelVatStructure.Port.NONE), false);
        scene.world().modifyBlock(util.grid().at(4, 4, 1), s -> s.setValue(SteelVatBlock.PORT,
                SteelVatStructure.Port.INPUT).setValue(SteelVatBlock.FACING, Direction.NORTH), false);
        scene.effects().indicateSuccess(util.grid().at(4, 4, 1));
        scene.idle(20);
        PonderFx.line(scene, "Hot water leaves through a red outlet")
                .color(PonderPalette.RED).outline(util.select().position(4, 2, 1))
                .at(util.vector().blockSurface(util.grid().at(4, 2, 1), Direction.NORTH))
                .show();
        PonderFx.line(scene, "Return cooled water through a blue inlet")
                .color(PonderPalette.BLUE).outline(util.select().position(4, 4, 1))
                .at(util.vector().blockSurface(util.grid().at(4, 4, 1), Direction.NORTH))
                .show();

        scene.world().restoreBlocks(util.select().fromTo(4, 3, 1, 4, 4, 1));
        scene.overlay().showControls(northWall, Pointing.DOWN, 90).withItem(AllItems.GOGGLES.asStack());
        PonderFx.line(scene, "Engineer's Goggles show the vessel's water, temperature, pressure "
                        + "and how fast the core is heating it")
                .key().color(PonderPalette.BLUE).at(northWall).show();
        scene.markAsFinished();
    }

    private static void installControlRods(CreateSceneBuilder scene, SceneBuildingUtil util, int x, int y, int z) {
        for (int i = 0; i < 3; i++) {
            scene.world().setBlock(util.grid().at(x, y + i, z), SplittheAtom.CONTROL_ROD.get().defaultBlockState()
                    .setValue(BlockStateProperties.DOWN, i > 0).setValue(BlockStateProperties.UP, i < 2), false);
        }
    }

    static void core(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("reactor_core", "Running a Reactor Core");
        PonderFx.plate(scene);
        scene.showBasePlate();

        BlockPos controller = util.grid().at(6, 1, 4);
        Selection rods = util.select().fromTo(4, 2, 2, 8, 4, 6).substract(util.select().position(controller));
        Selection vessel = util.select().fromTo(3, 1, 1, 9, 5, 7).substract(rods);
        Selection feed = util.select().fromTo(0, 1, 4, 2, 3, 5);
        Selection centreRod = util.select().fromTo(6, 2, 4, 6, 4, 4);
        Selection cross = util.select().fromTo(5, 2, 4, 7, 4, 4).add(util.select().fromTo(6, 2, 3, 6, 4, 5))
                .substract(centreRod);
        Vec3 core = util.vector().topOf(util.grid().at(6, 5, 4));
        Vec3 surface = util.vector().of(6.5, 5.6, 4.5);
        Vec3 glass = util.vector().blockSurface(util.grid().at(6, 3, 1), Direction.NORTH);

        scene.idle(10);
        scene.world().showSection(vessel, Direction.DOWN);
        scene.idle(20);
        PonderFx.line(scene, "This open vessel lets you see the rods. A working power plant needs a lid and a "
                        + "cooling loop")
                .key().at(glass).show();

        PonderFx.view(scene, -33, 64);
        scene.world().showSection(centreRod, Direction.DOWN);
        scene.idle(20);
        PonderFx.line(scene, "Fuel Rods stand inside the vessel, stacked as tall as you like")
                .key().at(util.vector().topOf(util.grid().at(6, 4, 4))).show();

        scene.world().showSection(cross, Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "Each neighbouring rod in the same layer adds 25%% heat to the centre rod. Diagonals "
                        + "count too")
                .key().outline(cross).color(PonderPalette.GREEN).at(util.vector().topOf(util.grid().at(6, 4, 4)))
                .show();

        scene.world().showSection(rods, Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "Four neighbours double the heat of the centre rod")
                .at(util.vector().topOf(util.grid().at(5, 4, 4))).show();
        PonderFx.line(scene, "Enrichment matters too: a rod at 6%% U-235 makes twice the heat of one at 3%%")
                .at(util.vector().topOf(util.grid().at(7, 4, 4))).show();

        PonderFx.line(scene, "Water moderates the reaction. As the water rises, more of each rod starts producing "
                        + "heat")
                .key().color(PonderPalette.RED).at(util.vector().topOf(util.grid().at(7, 4, 5))).show();

        Selection front = util.select().fromTo(3, 2, 1, 9, 5, 3);
        BlockPos top = util.grid().at(6, 4, 4);
        scene.world().hideSection(front, Direction.NORTH);
        PonderFx.view(scene, -14, 25);
        scene.world().hideSection(centreRod, Direction.UP);
        scene.idle(20);
        scene.overlay().showControls(util.vector().topOf(top), Pointing.DOWN, 35)
                .withItem(new ItemStack(SplittheAtom.CONTROL_ROD.get()));
        scene.idle(10);
        installControlRods(scene, util, 6, 2, 4);
        scene.world().showSection(centreRod, Direction.DOWN);
        scene.idle(25);
        PonderFx.line(scene, "Before filling, replace the centre column with Control Rods. Each section affects "
                        + "nearby fuel at its own height")
                .key().color(PonderPalette.RED).outline(centreRod).free()
                .at(util.vector().topOf(top)).longer(20).show();
        scene.world().showSection(front, Direction.SOUTH);
        scene.idle(15);

        PonderFx.view(scene, -73, 21);
        scene.world().showSection(feed, Direction.EAST);
        scene.idle(15);
        PonderFx.drivePump(scene, util, 2, 3, 4, 2, 3, 5, 64);
        PonderFx.pipeFlow(scene, PonderFx.COLD, 0.4F, 90, util.vector().centerOf(util.grid().at(0, 3, 4)),
                util.vector().centerOf(util.grid().at(3, 3, 4)));
        int pump = PonderFx.line(scene, "Pump water in through a blue inlet")
                .key().at(util.vector().topOf(util.grid().at(1, 3, 4))).showNoWait();
        scene.idle(20);
        fillGradually(scene, controller, 0, 0.45F, 6, 5);
        PonderFx.glow(scene, surface.add(0, -0.6, 0), 0.9, 0.25F, 40);
        fillGradually(scene, controller, 0.45F, 0.9F, 6, 5);
        scene.idle(Math.max(10, pump - 80));
        PonderFx.glow(scene, surface, 1.1, 0.8F, 520);
        PonderFx.view(scene, -22, 46);
        PonderFx.line(scene, "With the rods covered, the core makes heat and lights the water with a blue Cherenkov glow")
                .at(glass).show();

        PonderFx.line(scene, "One reactor-grade Fuel Rod block, its heat raised as steam and run through a turbine, "
                        + "is worth roughly 250,000 SU")
                .key().color(PonderPalette.GREEN).at(core).show();

        for (int i = 0; i < 6; i++) {
            PonderFx.steam(scene, surface.add((i % 3 - 1) * 0.8, 0, (i / 3 - 0.5) * 1.2), new Vec3(0, 0.08, 0),
                    0.3F, 160);
        }
        int boil = PonderFx.line(scene, "Water boils away from an open pool at 100°C. Keep the fuel covered to carry away heat")
                .key().color(PonderPalette.RED).at(surface).showNoWait();
        PonderFx.drivePump(scene, util, 2, 3, 4, 2, 3, 5, 0);
        fillGradually(scene, controller, 0.9F, 0.4F, 10, 8);
        PonderFx.drivePump(scene, util, 2, 3, 4, 2, 3, 5, 64);
        fillGradually(scene, controller, 0.4F, 0.9F, 6, 5);
        scene.idle(Math.max(10, boil - 110));

        PonderFx.view(scene, -44, 31);
        PonderFx.line(scene, "In a sealed vessel, hotter water slows the reaction between 290°C and 325°C")
                .key().at(core).show();
        PonderFx.line(scene, "The steam generators carry heat away. Watch the temperature as you change the load")
                .at(core).show();
        PonderFx.line(scene, "Hot fuel keeps releasing heat after shutdown. Keep the water circulating")
                .color(PonderPalette.GREEN).at(core).show();

        PonderFx.line(scene, "A running core is deadly. Sealed, the vessel holds it in; open or broken, it reaches "
                        + "48 blocks")
                .key().color(PonderPalette.RED).at(glass).show();
        PonderFx.line(scene, "Breaking the vessel releases water and exposes the core. Shut down and cool it before "
                        + "opening")
                .color(PonderPalette.RED).at(glass).show();
        PonderFx.line(scene, "Next: Control Rods to tune the heat, and a primary loop to carry it away")
                .at(core).show();
        scene.markAsFinished();
    }

    static void controlRods(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("control_rods", "Controlling the Core");
        PonderFx.plate(scene);
        scene.showBasePlate();

        BlockPos controller = util.grid().at(4, 1, 4);
        BlockPos guide = util.grid().at(4, 6, 4);
        BlockPos pulley = util.grid().at(4, 11, 4);
        BlockPos gearshift = util.grid().at(4, 11, 6);
        Selection vessel = util.select().fromTo(1, 1, 1, 7, 5, 7);
        Selection lid = util.select().layer(6).substract(util.select().position(guide));
        Selection rods = util.select().fromTo(4, 7, 4, 4, 10, 4);
        Selection drive = util.select().fromTo(4, 11, 4, 4, 11, 6);
        Selection fixed = util.select().fromTo(3, 3, 4, 3, 5, 4);
        Vec3 core = util.vector().centerOf(util.grid().at(4, 4, 4));
        Vec3 glass = util.vector().blockSurface(util.grid().at(4, 4, 1), Direction.NORTH);
        Vec3 readout = util.vector().blockSurface(util.grid().at(1, 4, 4), Direction.WEST);
        Selection interior = util.select().position(4, 2, 4);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (SteelVatStructure.isInterior(dx, dz, 2)) {
                    interior = interior.add(util.select().fromTo(4 + dx, 2, 4 + dz, 4 + dx, 5, 4 + dz));
                }
            }
        }
        Selection cutaway = util.select().fromTo(1, 2, 1, 3, 5, 7).add(util.select().fromTo(1, 2, 1, 7, 5, 3))
                .substract(interior);

        scene.idle(10);
        scene.world().showSection(vessel, Direction.DOWN);
        water(scene, controller, 0.35F);
        scene.idle(10);
        PonderFx.glow(scene, core.add(0, -1, 0), 1.0, 0.5F, 200);

        PonderFx.line(scene, "Control Rods soak up the neutrons that keep fuel burning, so they slow the core down")
                .key().at(glass).show();

        scene.world().hideSection(cutaway, Direction.WEST);
        water(scene, controller, 0);
        Selection foreground = util.select().fromTo(2, 3, 4, 2, 5, 4);
        scene.world().hideSection(foreground, Direction.WEST);
        PonderFx.view(scene, -69, 32);
        scene.world().hideSection(fixed, Direction.UP);
        scene.idle(20);
        installControlRods(scene, util, 3, 3, 4);
        scene.world().showSection(fixed, Direction.DOWN);
        scene.idle(20);
        PonderFx.line(scene, "Replace a column of fuel with Control Rods to see which neighbours they affect")
                .outline(fixed).free().at(util.vector().topOf(util.grid().at(3, 5, 4))).show();

        Selection sides = foreground.copy().add(util.select().fromTo(3, 3, 3, 3, 5, 3))
                .add(util.select().fromTo(3, 3, 5, 3, 5, 5));
        Selection corners = util.select().fromTo(4, 3, 3, 4, 5, 3).add(util.select().fromTo(4, 3, 5, 4, 5, 5));
        scene.world().showSection(foreground, Direction.EAST);
        PonderFx.view(scene, -30, 68);
        PonderFx.line(scene, "A Control Rod cuts the heat of each adjacent fuel block in half")
                .outline(sides).color(PonderPalette.RED).free().at(util.vector().topOf(util.grid().at(3, 5, 3))).show();
        PonderFx.line(scene, "A diagonal neighbour loses a quarter. Two side neighbours can suppress a fuel block "
                        + "completely")
                .outline(corners).color(PonderPalette.OUTPUT).free().at(util.vector().topOf(util.grid().at(4, 5, 3))).show();
        scene.world().restoreBlocks(fixed);
        scene.world().showSection(cutaway, Direction.EAST);
        scene.idle(15);
        water(scene, controller, 1);
        scene.idle(10);
        PonderFx.view(scene, -21, 39);
        scene.world().showSection(lid, Direction.DOWN);
        scene.idle(10);
        PonderFx.glow(scene, core, 1.0, 0.6F, 220);

        scene.world().showSection(util.select().position(guide), Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "To move them while the reactor runs, put a Control Rod Guide in the lid. "
                        + "Rods slide through it without breaking the seal")
                .key().at(util.vector().topOf(guide)).show();

        PonderFx.view(scene, -63, 19);
        ElementLink<WorldSectionElement> column = scene.world().showIndependentSection(rods, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "Align the pulley, rod column and guide. Leave enough room above the lid for the full "
                        + "stroke")
                .at(util.vector().blockSurface(util.grid().at(4, 9, 4), Direction.WEST)).show();

        PonderFx.view(scene, -41, 28);
        scene.world().setKineticSpeed(drive, 32);
        scene.world().movePulley(pulley, 4, 60);
        scene.world().moveSection(column, new Vec3(0, -4, 0), 60);
        scene.idle(60);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().modifyBlock(guide, s -> s.setValue(ControlRodGuideBlock.ROD, true), false);
        scene.idle(10);
        PonderFx.glow(scene, core, 1.0, 0.08F, 140);
        PonderFx.line(scene, "Core heat: low").color(PonderPalette.BLUE).at(readout).show();
        PonderFx.line(scene, "Lower the rods alongside the fuel to cut power")
                .key().at(glass).show();

        scene.world().setKineticSpeed(drive, -32);
        scene.world().movePulley(pulley, -2, 40);
        scene.world().moveSection(column, new Vec3(0, 2, 0), 40);
        scene.idle(40);
        scene.world().setKineticSpeed(drive, 0);
        PonderFx.glow(scene, core, 1.0, 0.25F, 160);
        PonderFx.line(scene, "Partial insertion").color(PonderPalette.OUTPUT).at(readout).show();
        PonderFx.line(scene, "Lift the column two blocks. Only the fuel still beside the rods stays suppressed")
                .key().at(util.vector().blockSurface(util.grid().at(4, 7, 4), Direction.WEST)).show();

        scene.world().setKineticSpeed(drive, -32);
        scene.world().movePulley(pulley, -2, 40);
        scene.world().moveSection(column, new Vec3(0, 2, 0), 40);
        scene.idle(40);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().modifyBlock(guide, s -> s.setValue(ControlRodGuideBlock.ROD, false), false);
        PonderFx.glow(scene, core, 1.0, 0.6F, 400);
        PonderFx.line(scene, "Fully withdrawn").color(PonderPalette.RED).at(readout).show();
        PonderFx.line(scene, "With the rods clear of the fuel, the reaction can rise quickly")
                .at(glass).show();
        PonderFx.line(scene, "Pulling too many rods can overheat the fuel and damage the vessel. Withdraw them in "
                        + "small steps")
                .key().color(PonderPalette.RED).at(glass).show();

        PonderFx.view(scene, -113, 23);
        scene.world().setBlock(gearshift, AllBlocks.GEARSHIFT.getDefaultState()
                .setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.Z), true);
        scene.world().setBlock(gearshift.above(), Blocks.LEVER.defaultBlockState()
                .setValue(LeverBlock.FACE, AttachFace.FLOOR), false);
        scene.world().showSection(util.select().position(gearshift.above()), Direction.DOWN);
        scene.idle(20);
        PonderFx.line(scene, "Put a Gearshift between the drive and the pulley so a redstone signal can reverse the "
                        + "shaft")
                .key().color(PonderPalette.GREEN).at(util.vector().blockSurface(gearshift, Direction.WEST)).show();
        scene.world().modifyBlock(gearshift.above(), s -> s.setValue(LeverBlock.POWERED, true), false);
        scene.effects().indicateRedstone(gearshift.above());
        scene.world().modifyBlock(gearshift, s -> s.setValue(BlockStateProperties.POWERED, true), false);
        scene.world().setKineticSpeed(drive, 32);
        scene.world().movePulley(pulley, 4, 50);
        scene.world().moveSection(column, new Vec3(0, -4, 0), 50);
        scene.idle(50);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().modifyBlock(guide, s -> s.setValue(ControlRodGuideBlock.ROD, true), false);
        PonderFx.glow(scene, core, 1.0, 0.08F, 140);
        PonderFx.line(scene, "Core heat: low").color(PonderPalette.BLUE).at(readout).show();
        PonderFx.line(scene, "Power the Gearshift to lower the rods again")
                .color(PonderPalette.GREEN).at(util.vector().blockSurface(gearshift, Direction.WEST)).show();
        PonderFx.view(scene, -26, 24);
        PonderFx.line(scene, "Keep the coolant moving after inserting the rods. The hot fuel still needs cooling")
                .at(glass).show();
        scene.markAsFinished();
    }

    static void loopBuild(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("primary_loop", "Building the Primary Loop");
        PonderFx.plate(scene);
        scene.showBasePlate();

        BlockPos controller = util.grid().at(4, 1, 4);
        Selection vessel = util.select().fromTo(2, 1, 2, 6, 5, 6);
        Selection generator = util.select().fromTo(8, 1, 3, 9, 3, 4);
        Selection hotLeg = util.select().fromTo(4, 2, 1, 8, 2, 1).add(util.select().position(8, 2, 2))
                .add(util.select().position(6, 1, 1));
        Selection coldLeg = util.select().position(7, 3, 4);
        BlockPos pump = util.grid().at(6, 2, 1);

        scene.idle(10);
        scene.world().showSection(vessel, Direction.DOWN);
        water(scene, controller, 0.9F);
        scene.idle(20);
        PonderFx.glow(scene, util.vector().centerOf(util.grid().at(4, 3, 4)), 0.6, 0.3F, 2000);
        PonderFx.line(scene, "The primary loop carries heat from the reactor to a Reinforced Tank")
                .key().at(util.vector().blockSurface(util.grid().at(3, 3, 2), Direction.NORTH)).show();

        scene.world().showSection(generator, Direction.DOWN);
        scene.idle(20);
        PonderFx.line(scene, "Connect both legs with Reactor Heat Pipes to turn the tank into a Steam Generator")
                .outline(generator).at(util.vector().blockSurface(util.grid().at(8, 2, 3), Direction.NORTH)).show();

        PonderFx.view(scene, 4, 41);
        scene.world().showSection(hotLeg, Direction.SOUTH);
        scene.idle(20);
        scene.overlay().showOutline(PonderPalette.RED, "outlet", util.select().position(4, 2, 2), 80);
        PonderFx.line(scene, "Connect a red outlet to the tank with Reactor Heat Pipes")
                .key().color(PonderPalette.RED).outline(hotLeg)
                .at(util.vector().topOf(util.grid().at(7, 2, 1))).show();

        PonderFx.view(scene, 153, 54);
        scene.world().showSection(coldLeg, Direction.WEST);
        scene.idle(20);
        scene.overlay().showOutline(PonderPalette.BLUE, "inlet", util.select().position(6, 3, 4), 80);
        PonderFx.line(scene, "Run a separate Reactor Heat Pipe from the tank to a blue inlet on the vessel")
                .color(PonderPalette.BLUE).outline(coldLeg)
                .at(util.vector().blockSurface(util.grid().at(7, 3, 4), Direction.SOUTH)).show();

        PonderFx.view(scene, 52, 60);
        PonderFx.line(scene, "Leave a gap between the runs. Joining the red and blue pipes bypasses the tank")
                .key().color(PonderPalette.RED).at(util.vector().topOf(util.grid().at(8, 2, 2))).show();

        PonderFx.drivePump(scene, util, 6, 2, 1, 6, 1, 1, 64);
        PonderFx.view(scene, -9, 28);
        scene.effects().rotationSpeedIndicator(util.grid().at(6, 1, 1));
        scene.idle(10);
        PonderFx.line(scene, "Water only moves when a pump drives it. Any pump, Mechanical or Industrial, moves "
                        + "4 mB a tick per RPM here")
                .key().at(util.vector().topOf(pump)).show();

        PonderFx.Line point = PonderFx.line(scene, "Aim the pump toward the tank on the hot leg, or toward the reactor on the return")
                .color(PonderPalette.GREEN).at(util.vector().topOf(pump));
        flows(scene, util, point.duration() + 10);
        point.show();

        scene.overlay().showControls(util.vector().topOf(pump), Pointing.DOWN, 40)
                .withItem(AllItems.WRENCH.asStack()).rightClick();
        scene.idle(10);
        scene.world().modifyBlock(pump, s -> s.setValue(BlockStateProperties.FACING, Direction.WEST), false);
        scene.effects().indicateRedstone(pump);
        scene.idle(10);
        PonderFx.line(scene, "This pump points back at the red outlet. Reverse it with a Wrench to restore flow")
                .key().color(PonderPalette.RED).at(util.vector().topOf(pump)).show();
        scene.world().modifyBlock(pump, s -> s.setValue(BlockStateProperties.FACING, Direction.EAST), false);
        scene.effects().indicateSuccess(pump);
        scene.idle(10);
        PonderFx.line(scene, "Only Reactor Heat Pipes form the Steam Generator. Use Reinforced Fluid Pipes for "
                        + "the steam outlet")
                .color(PonderPalette.RED).at(util.vector().topOf(util.grid().at(5, 2, 1))).show();

        PonderFx.view(scene, -37, 42);
        PonderFx.Line several = PonderFx.line(scene, "One vessel can feed several steam generators, each with its own "
                        + "hot and cold leg")
                .at(util.vector().blockSurface(util.grid().at(3, 3, 2), Direction.NORTH));
        flows(scene, util, several.duration() + 10);
        several.show();
        scene.markAsFinished();
    }

    private static void flows(CreateSceneBuilder scene, SceneBuildingUtil util, int ticks) {
        PonderFx.pipeFlow(scene, PonderFx.HOT, 0.5F, ticks, util.vector().centerOf(util.grid().at(4, 2, 2)),
                util.vector().centerOf(util.grid().at(4, 2, 1)),
                util.vector().centerOf(util.grid().at(8, 2, 1)), util.vector().centerOf(util.grid().at(8, 2, 3)));
        PonderFx.pipeFlow(scene, PonderFx.COLD, 0.5F, ticks, util.vector().centerOf(util.grid().at(8, 3, 4)),
                util.vector().centerOf(util.grid().at(6, 3, 4)));
    }

    static void loopRun(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("primary_loop_running", "Running the Primary Loop");
        PonderFx.plate(scene);
        scene.showBasePlate();

        BlockPos controller = util.grid().at(4, 1, 4);
        Selection pressuriser = util.select().fromTo(5, 3, 1, 5, 4, 1).add(util.select().position(5, 4, 0));
        Selection feedwater = util.select().fromTo(10, 1, 4, 11, 2, 4);
        Selection steamLine = util.select().fromTo(9, 4, 3, 9, 5, 3);
        Selection plant = util.select().fromTo(2, 1, 0, 11, 5, 6).substract(pressuriser).substract(steamLine)
                .substract(feedwater);

        scene.idle(10);
        scene.world().showSection(plant, Direction.DOWN);
        PonderFx.drivePump(scene, util, 6, 2, 1, 6, 1, 1, 64);
        water(scene, controller, 0.9F);
        scene.idle(20);
        PonderFx.glow(scene, util.vector().centerOf(util.grid().at(4, 3, 4)), 0.6, 0.4F, 1500);
        flows(scene, util, 1200);

        int fill = PonderFx.line(scene, "When the pump starts, the loop fills itself from the vessel. "
                        + "Keep the vessel's water above its red outlet")
                .key().at(util.vector().blockSurface(util.grid().at(4, 2, 2), Direction.NORTH)).showNoWait();
        scene.idle(20);
        fillGradually(scene, controller, 0.9F, 0.75F, 6, 8);
        scene.idle(Math.max(10, fill - 58));
        PonderFx.line(scene, "Filling takes 125 mB for each pipe and pump, and 25 mB for each tank block")
                .at(util.vector().topOf(util.grid().at(7, 2, 1))).show();

        PonderFx.view(scene, 18, 32);
        SteamScenes.tank(scene, util.grid().at(8, 1, 3), 0.6F, 0.2F);
        PonderFx.line(scene, "Hot coolant flows inside the tubes. Feedwater boils outside them, without mixing")
                .key().at(util.vector().blockSurface(util.grid().at(8, 2, 3), Direction.NORTH)).show();
        PonderFx.view(scene, -14, 22);
        PonderFx.drivePump(scene, util, 6, 2, 1, 6, 1, 1, 128);
        scene.effects().rotationSpeedIndicator(util.grid().at(6, 1, 1));
        PonderFx.line(scene, "The faster the pump turns, the more hot water reaches the tank, and the more heat it "
                        + "can carry away")
                .at(util.vector().topOf(util.grid().at(6, 2, 1))).show();

        PonderFx.view(scene, 62, 27);
        scene.world().showSection(feedwater, Direction.WEST);
        scene.idle(10);
        PonderFx.drivePump(scene, util, 10, 2, 4, 10, 1, 4, 32);
        PonderFx.pipeFlow(scene, PonderFx.COLD, 0.4F, 300, util.vector().centerOf(util.grid().at(11, 2, 4)),
                util.vector().centerOf(util.grid().at(9, 2, 4)));
        PonderFx.line(scene, "Pump fresh water or condensate into the tank to replace the steam you draw off")
                .key().color(PonderPalette.BLUE).at(util.vector().topOf(util.grid().at(10, 2, 4))).show();

        PonderFx.view(scene, 29, 44);
        scene.world().showSection(steamLine, Direction.DOWN);
        scene.idle(10);
        PonderFx.steam(scene, util.vector().topOf(util.grid().at(9, 5, 3)), new Vec3(0, 0.12, 0), 0.6F, 700);
        PonderFx.line(scene, "Steam gathers at the top. Take it off with Reinforced Fluid Pipes to drive a turbine")
                .key().at(util.vector().topOf(util.grid().at(9, 5, 3))).show();

        scene.world().showSection(pressuriser, Direction.DOWN);
        scene.idle(15);
        PonderFx.view(scene, -15, 30);
        PonderFx.line(scene, "Fit a Pressuriser to keep the primary coolant liquid at high temperatures")
                .at(util.vector().blockSurface(util.grid().at(5, 4, 1), Direction.NORTH)).show();

        Vec3 tankFace = util.vector().blockSurface(util.grid().at(8, 3, 3), Direction.NORTH);
        scene.overlay().showControls(tankFace, Pointing.LEFT, 160).withItem(AllItems.GOGGLES.asStack());
        PonderFx.line(scene, "Goggles on the tank show the loop's state, and if it isn't flowing, why")
                .key().color(PonderPalette.BLUE).at(tankFace).show();
        scene.markAsFinished();
    }

    static void pressuriser(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pressuriser", "Pressurising the Reactor");
        PonderFx.plate(scene);
        scene.showBasePlate();

        BlockPos controller = util.grid().at(4, 1, 4);
        Selection pressuriser = util.select().fromTo(5, 3, 1, 5, 4, 1);
        Selection shaft = util.select().position(5, 4, 0);
        Selection kinetic = util.select().fromTo(5, 4, 0, 5, 4, 1);
        Selection everything = util.select().fromTo(2, 1, 0, 11, 6, 6).substract(pressuriser).substract(shaft);
        BlockPos lower = util.grid().at(5, 3, 1);
        BlockPos upper = util.grid().at(5, 4, 1);
        BlockPos drive = util.grid().at(5, 4, 0);
        Vec3 face = util.vector().blockSurface(upper, Direction.WEST);
        Vec3 vesselFace = util.vector().blockSurface(util.grid().at(3, 3, 2), Direction.NORTH);
        Vec3 lid = util.vector().topOf(util.grid().at(4, 5, 4));

        scene.idle(10);
        scene.world().showSection(everything, Direction.DOWN);
        PonderFx.drivePump(scene, util, 6, 2, 1, 6, 1, 1, 64);
        PonderFx.drivePump(scene, util, 10, 2, 4, 10, 1, 4, 32);
        water(scene, controller, 0.85F);
        scene.idle(20);
        PonderFx.glow(scene, util.vector().centerOf(util.grid().at(4, 3, 4)), 0.6, 0.4F, 1500);
        flows(scene, util, 1500);

        PonderFx.line(scene, "Pressure is measured in kPa. Air is about 100 kPa, and 1 MPa is 1000 kPa")
                .key().at(vesselFace).show();
        PonderFx.line(scene, "At normal pressure water boils at 100°C, far too cool to raise good steam in the generator")
                .at(vesselFace).show();

        scene.world().showSection(pressuriser, Direction.DOWN);
        scene.idle(20);
        PonderFx.line(scene, "A Pressuriser holds the whole sealed vessel and its loop under pressure, so the water gets "
                        + "far hotter without boiling")
                .key().at(face).show();
        scene.overlay().showOutline(PonderPalette.WHITE, "port", util.select().position(lower)
                .add(util.select().position(5, 2, 1)), 100);
        PonderFx.view(scene, -48, 17);
        PonderFx.line(scene, "Set the bottom directly on the hot pipe. The sides have no fluid connections")
                .at(util.vector().blockSurface(lower, Direction.WEST)).show();

        PonderFx.view(scene, 16, 31);
        scene.world().showSection(shaft, Direction.SOUTH);
        scene.idle(10);
        scene.world().setKineticSpeed(kinetic, 128);
        scene.effects().rotationSpeedIndicator(drive);
        scene.idle(10);
        PonderFx.line(scene, "Drive its upper half with a shaft. The faster it turns, the higher the pressure: "
                        + "128 RPM holds about 10 MPa")
                .key().at(util.vector().blockSurface(drive, Direction.NORTH)).show();
        scene.world().setKineticSpeed(kinetic, 256);
        scene.effects().rotationSpeedIndicator(drive);
        PonderFx.line(scene, "256 RPM holds the full 20 MPa, past the 15 MPa that tanks and reinforced pipes can take. "
                        + "Pressure builds up over about twelve seconds, and it costs 8 SU per RPM")
                .at(util.vector().blockSurface(drive, Direction.NORTH)).show();

        PonderFx.line(scene, "At 15 MPa the boiling point rises to about 342°C. Keep checking temperature and water "
                        + "level")
                .key().color(PonderPalette.GREEN).at(lid).show();
        PonderFx.line(scene, "If pressure drops, water can boil even as core power falls. Check the gauges before "
                        + "slowing down")
                .color(PonderPalette.RED).at(util.vector().blockSurface(drive, Direction.NORTH)).show();

        scene.world().setKineticSpeed(kinetic, 32);
        scene.effects().rotationSpeedIndicator(drive);
        scene.idle(5);
        PonderFx.steam(scene, util.vector().topOf(upper), new Vec3(0, 0.18, 0), 1.2F, 70);
        PonderFx.view(scene, -25, 24);
        PonderFx.line(scene, "Slow it down and it vents steam from its relief valve until the pressure falls to match")
                .key().at(util.vector().topOf(upper)).show();

        scene.world().setKineticSpeed(kinetic, 0);
        PonderFx.steam(scene, lid.add(0, 0.2, 0), new Vec3(0, 0.12, 0), 2.0F, 160);
        PonderFx.steam(scene, util.vector().topOf(upper), new Vec3(0, 0.18, 0), 1.5F, 100);
        int dry = PonderFx.line(scene, "Stop it while the core is hot and the pressure drains away. The hot water "
                        + "flashes to steam and the vessel boils itself dry")
                .key().color(PonderPalette.RED).at(lid).showNoWait();
        fillGradually(scene, controller, 0.85F, 0.35F, 10, 10);
        scene.idle(Math.max(10, dry - 90));
        scene.world().setKineticSpeed(kinetic, 256);
        water(scene, controller, 0.85F);

        scene.overlay().showControls(face, Pointing.LEFT, 90).withItem(AllItems.GOGGLES.asStack());
        PonderFx.line(scene, "Goggles show the pressure it is holding")
                .color(PonderPalette.BLUE).at(face).show();
        PonderFx.view(scene, 18, 41);
        PonderFx.line(scene, "Next: the Steam Generator's steam goes to a turbine")
                .at(util.vector().blockSurface(util.grid().at(8, 3, 3), Direction.NORTH)).show();
        scene.markAsFinished();
    }
}
