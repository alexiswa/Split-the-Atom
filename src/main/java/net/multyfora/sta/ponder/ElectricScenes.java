package net.multyfora.sta.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.multyfora.sta.SplittheAtom;
import net.multyfora.sta.accumulator.AccumulatorBlock;
import net.multyfora.sta.cable.CableConnectorBlockEntity;
import net.multyfora.sta.cable.CableJunctionBlock;
import net.multyfora.sta.cable.ConnectorMode;
import net.multyfora.sta.cable.CableShape;
import net.multyfora.sta.cable.EncasedCableBlock;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class ElectricScenes {

    private ElectricScenes() {
    }

    static void charge(CreateSceneBuilder scene, Selection bank, int level) {
        scene.world().modifyBlocks(bank, s -> s.hasProperty(AccumulatorBlock.CHARGE)
                ? s.setValue(AccumulatorBlock.CHARGE, level) : s, false);
    }

    static void generator(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("electric_generator", "Generating Electricity");
        PonderFx.plate(scene);
        scene.showBasePlate();

        Selection big = util.select().fromTo(4, 1, 3, 6, 3, 5);
        Selection bigShaft = util.select().fromTo(2, 2, 4, 3, 2, 4);
        Selection small = util.select().fromTo(1, 1, 0, 2, 1, 0);
        Selection smallShaft = util.select().position(0, 1, 0);
        Selection output = util.select().fromTo(7, 2, 4, 10, 2, 4).add(util.select().position(10, 1, 4));
        Selection bank = util.select().fromTo(10, 1, 4, 10, 2, 4);
        BlockPos terminal = util.grid().at(4, 3, 4);
        Vec3 dial = util.vector().topOf(terminal);
        Vec3 bigFront = util.vector().blockSurface(util.grid().at(4, 2, 3), Direction.NORTH);

        scene.idle(10);
        scene.world().showSection(big, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(small, Direction.DOWN);
        scene.world().showSection(smallShaft, Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "The Electric Generator turns Rotational Force into FE, the energy most tech mods run on")
                .key().at(bigFront).show();
        PonderFx.line(scene, "Build a 1×1, 3×3 or 5×5 face. Extend it along the shaft for up to 10 blocks")
                .at(util.vector().blockSurface(util.grid().at(1, 1, 0), Direction.NORTH)).show();

        PonderFx.view(scene, -57, 21);
        scene.world().showSection(bigShaft, Direction.EAST);
        scene.idle(10);
        scene.world().setKineticSpeed(bigShaft.copy().add(big), 64);
        scene.world().setKineticSpeed(smallShaft.copy().add(small), 64);
        scene.effects().rotationSpeedIndicator(util.grid().at(3, 2, 4));
        PonderFx.line(scene, "Drive the centre shaft from either end. A shaft placed first sets the generator axis")
                .at(util.vector().blockSurface(util.grid().at(3, 2, 4), Direction.NORTH)).show();

        PonderFx.line(scene, "It never overstresses a network: it takes only the stress the other sources can spare, "
                        + "up to 4096 SU per generator block")
                .key().at(bigFront).show();

        PonderFx.view(scene, -26, 48);
        scene.overlay().showScrollInput(dial, Direction.UP, 140);
        PonderFx.line(scene, "Scroll the terminal dial to Ω for Alternator mode")
                .key().at(dial).show();
        PonderFx.line(scene, "In Alternator mode, turn the dial up to let it take more of the spare stress, "
                        + "or down to leave some for other machines")
                .at(dial).show();

        PonderFx.view(scene, 32, 24);
        scene.world().showSection(output, Direction.WEST);
        scene.idle(15);
        for (int x = 7; x <= 9; x++) {
            PonderFx.sparks(scene, util.vector().centerOf(util.grid().at(x, 2, 4)), 0.3F, 300);
        }
        PonderFx.path(scene, PonderPalette.GREEN, 145, util.vector().topOf(util.grid().at(7, 2, 4)),
                util.vector().topOf(util.grid().at(9, 2, 4)));
        int push = PonderFx.line(scene, "Follow the cable from the output connector to the Accumulator. Watch its charge rise")
                .key().at(util.vector().topOf(util.grid().at(7, 2, 4))).showNoWait();
        for (int level = 1; level <= 4; level++) {
            scene.idle(push / 5);
            charge(scene, bank, level);
        }
        scene.idle(push / 5 + 10);

        PonderFx.view(scene, -12, 31);
        PonderFx.line(scene, "Every SU it takes for a tick becomes 0.125 FE, less losses: a 1x1 keeps 85%%, "
                        + "a 3x3 92%% and a 5x5 97%%")
                .at(util.vector().blockSurface(util.grid().at(5, 3, 3), Direction.UP)).show();
        PonderFx.line(scene, "So 64,000 SU of spare stress through a 3x3 makes about 7,400 FE every tick")
                .color(PonderPalette.GREEN).at(util.vector().blockSurface(util.grid().at(5, 3, 3), Direction.UP))
                .show();

        scene.overlay().showControls(bigFront, Pointing.LEFT, 90).withItem(AllItems.GOGGLES.asStack());
        PonderFx.line(scene, "Goggles show the stress it takes, the FE it makes and its stored charge")
                .color(PonderPalette.BLUE).at(bigFront).show();
        scene.markAsFinished();
    }

    static void motor(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("electric_motor", "Running a Generator as a Motor");
        PonderFx.plate(scene);
        scene.showBasePlate();

        Selection big = util.select().fromTo(4, 1, 3, 6, 3, 5);
        Selection bigShaft = util.select().fromTo(2, 2, 4, 3, 2, 4);
        Selection input = util.select().fromTo(7, 2, 4, 10, 2, 4).add(util.select().position(10, 1, 4));
        Selection bank = util.select().fromTo(10, 1, 4, 10, 2, 4);
        Selection motor = big.copy().add(bigShaft);
        BlockPos sink = util.grid().at(9, 2, 4);
        BlockPos terminal = util.grid().at(4, 3, 4);
        Vec3 dial = util.vector().topOf(terminal);
        Vec3 front = util.vector().blockSurface(util.grid().at(5, 2, 3), Direction.NORTH);

        charge(scene, bank, 4);
        scene.idle(10);
        scene.world().showSection(big, Direction.DOWN);
        scene.world().showSection(bigShaft, Direction.DOWN);
        scene.world().showSection(input, Direction.WEST);
        scene.idle(20);

        PonderFx.line(scene, "A motor takes FE from a cable and drives a shaft")
                .key().at(front).show();

        PonderFx.view(scene, -24, 50);
        scene.overlay().showScrollInput(dial, Direction.UP, 120);
        PonderFx.line(scene, "Scroll past Ω to select a speed and direction")
                .key().at(dial).show();
        PonderFx.line(scene, "A motor never generates, and an alternator never drives")
                .at(dial).show();

        PonderFx.view(scene, 38, 26);
        scene.overlay().showScrollInput(util.vector().topOf(sink), Direction.UP, 70);
        scene.idle(10);
        scene.world().modifyBlockEntity(sink, CableConnectorBlockEntity.class, be -> be.setMode(ConnectorMode.PULL));
        PonderFx.path(scene, PonderPalette.OUTPUT, 130, util.vector().topOf(util.grid().at(9, 2, 4)),
                util.vector().topOf(util.grid().at(7, 2, 4)));
        for (int x = 7; x <= 9; x++) {
            PonderFx.sparks(scene, util.vector().centerOf(util.grid().at(x, 2, 4)), 0.3F, 240);
        }
        PonderFx.line(scene, "Set the connector on the Accumulator to Pull. It supplies FE to the motor")
                .at(util.vector().topOf(sink)).show();
        PonderFx.view(scene, -47, 22);
        scene.world().setKineticSpeed(motor, 64);
        scene.effects().rotationSpeedIndicator(util.grid().at(3, 2, 4));
        charge(scene, bank, 3);
        scene.idle(10);
        PonderFx.line(scene, "It drives its shaft at the dialled speed for as long as the FE lasts")
                .at(util.vector().blockSurface(util.grid().at(3, 2, 4), Direction.NORTH)).show();

        PonderFx.line(scene, "It keeps a small FE buffer of its own. The fuller it is, the more stress capacity "
                        + "the motor can offer")
                .key().at(front).show();
        PonderFx.line(scene, "Turning SU into FE and back loses some: through two 3x3 generators you get back about 85%%")
                .at(front).show();

        PonderFx.view(scene, -7, 31);
        charge(scene, bank, 1);
        scene.world().setKineticSpeed(motor, 32);
        scene.idle(15);
        charge(scene, bank, 0);
        scene.world().setKineticSpeed(motor, 0);
        PonderFx.line(scene, "An empty bank stops supplying FE. The motor stops when its own buffer runs out")
                .color(PonderPalette.RED).at(front).show();
        scene.markAsFinished();
    }

    static void cables(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cables", "Laying Cables");
        PonderFx.plate(scene);
        scene.showBasePlate();

        Selection generator = util.select().fromTo(0, 1, 3, 2, 1, 3);
        Selection bank = util.select().fromTo(9, 1, 3, 9, 2, 3);
        BlockPos source = util.grid().at(3, 1, 3);
        BlockPos sink = util.grid().at(8, 1, 3);
        Selection run = util.select().fromTo(4, 1, 3, 7, 1, 3);
        BlockPos middle = util.grid().at(5, 1, 3);

        scene.idle(10);
        scene.world().showSection(generator, Direction.DOWN);
        scene.world().showSection(bank, Direction.DOWN);
        scene.world().setKineticSpeed(generator, 64);
        scene.idle(20);
        PonderFx.line(scene, "Connect this rotating generator to the empty Accumulator")
                .outline(generator.copy().add(bank)).at(util.vector().blockSurface(util.grid().at(1, 1, 3),
                        Direction.NORTH)).show();

        PonderFx.view(scene, -8, 27);
        scene.world().showSection(util.select().position(source), Direction.EAST);
        scene.idle(5);
        scene.world().showSection(util.select().position(sink), Direction.WEST);
        scene.idle(10);
        PonderFx.line(scene, "FE travels along Cables between Cable Connectors. Place a connector against the face of "
                        + "each machine")
                .key().at(util.vector().topOf(source)).show();

        for (int x = 4; x <= 7; x++) {
            scene.world().showSection(util.select().position(x, 1, 3), Direction.DOWN);
            scene.idle(4);
        }
        scene.idle(10);
        PonderFx.line(scene, "Fill the gap with cable. Each piece joins at most two neighbours")
                .key().at(util.vector().topOf(middle)).show();
        PonderFx.line(scene, "Use a Wrench to change which neighbours a cable joins")
                .at(util.vector().topOf(util.grid().at(6, 1, 3))).show();

        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.5F, 260, util.vector().centerOf(source),
                util.vector().centerOf(sink));
        int flowing = PonderFx.line(scene, "Cables store nothing and carry any amount: whatever one connector takes in comes straight out of "
                        + "the other, up to 2048 cable blocks away")
                .at(util.vector().topOf(sink)).showNoWait();
        for (int level = 1; level <= 3; level++) {
            scene.idle(flowing / 4);
            charge(scene, bank, level);
        }
        scene.idle(flowing / 4 + 10);

        PonderFx.view(scene, 26, 48);
        Vec3 pigAt = util.vector().of(5.5, 1, 4.6);
        scene.world().createEntity(level -> {
            Pig pig = EntityType.PIG.create(level);
            pig.setPos(pigAt);
            pig.setYRot(180);
            pig.setNoAi(true);
            return pig;
        });
        scene.idle(10);
        for (int i = 0; i < 4; i++) {
            PonderFx.sparks(scene, util.vector().of(5.5, 1.4, 4.1), 4.0F, 10);
            scene.effects().emitParticles(util.vector().of(5.5, 1.6, 4.6), scene.effects().simpleParticleEmitter(
                    ParticleTypes.CRIT, new Vec3(0, 0.1, 0)), 3, 2);
            scene.idle(12);
        }
        PonderFx.line(scene, "Bare copper cable is live while power flows through it or a charged machine sits at its "
                        + "end. Any creature touching it gets a nasty shock")
                .key().color(PonderPalette.RED).at(util.vector().topOf(middle)).show();
        PonderFx.line(scene, "The more FE flowing, the harder it hits, up to four hearts. It stays live for two seconds after the "
                        + "flow stops").color(PonderPalette.RED)
                .at(util.vector().topOf(middle)).show();

        PonderFx.view(scene, -17, 37);
        scene.overlay().showControls(util.vector().topOf(middle), Pointing.DOWN, 40)
                .withItem(new ItemStack(Items.KELP))
                .rightClick();
        scene.idle(7);
        scene.world().modifyBlocks(run, s -> CableShape.copySides(s,
                SplittheAtom.INSULATED_CABLE.get().defaultBlockState()), false);
        scene.idle(10);
        PonderFx.line(scene, "Right-click it with Kelp to insulate it. Insulated cable never shocks")
                .color(PonderPalette.GREEN).at(util.vector().topOf(middle)).show();

        scene.overlay().showControls(util.vector().topOf(util.grid().at(6, 1, 3)), Pointing.DOWN, 40)
                .withItem(AllBlocks.BRASS_CASING.asStack())
                .rightClick();
        scene.idle(7);
        BlockState encased = SplittheAtom.ENCASED_CABLES.get(2).get().defaultBlockState()
                .setValue(EncasedCableBlock.INSULATED, true);
        scene.world().modifyBlock(util.grid().at(6, 1, 3), s -> CableShape.copySides(s, encased), false);
        scene.idle(10);
        PonderFx.line(scene, "Apply a casing to protect the run. A Wrench removes the casing")
                .key().at(util.vector().topOf(util.grid().at(6, 1, 3))).show();
        charge(scene, bank, 4);
        scene.markAsFinished();
    }

    static void connectorModes(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cable_connector", "Cable Connector Modes");
        PonderFx.plate(scene);
        scene.showBasePlate();

        BlockPos source = util.grid().at(3, 1, 3);
        BlockPos sink = util.grid().at(8, 1, 3);
        Selection bank = util.select().fromTo(9, 1, 3, 9, 2, 3);
        Vec3 box = util.vector().topOf(sink);

        Selection secondBank = util.select().fromTo(2, 1, 3, 2, 2, 3);
        Selection generator = util.select().fromTo(0, 1, 3, 2, 1, 3);
        BlockState cell = SplittheAtom.ACCUMULATOR.get().defaultBlockState()
                .setValue(AccumulatorBlock.CHARGE, 3);
        scene.world().setBlock(util.grid().at(2, 1, 3), cell.setValue(AccumulatorBlock.TOP, false), false);
        scene.world().setBlock(util.grid().at(2, 2, 3), cell.setValue(AccumulatorBlock.BOTTOM, false), false);
        charge(scene, bank, 1);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(2, 1, 3, 9, 2, 3), Direction.DOWN);
        scene.idle(20);

        Vec3 from = util.vector().centerOf(source);
        Vec3 to = util.vector().centerOf(sink);

        scene.overlay().showScrollInput(box, Direction.UP, 80);
        PonderFx.line(scene, "Scroll the value box on the connector beside the Accumulator to set its mode")
                .key().at(box).show();

        PonderFx.view(scene, -12, 39);
        PonderFx.Line auto = PonderFx.line(scene, "Auto allows transfer in either direction. Two storage banks in Auto balance their "
                        + "charge")
                .key().at(box);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.4F, auto.duration(), from, to);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.4F, auto.duration(), to, from);
        PonderFx.path(scene, PonderPalette.WHITE, auto.duration(), from.add(0, 0.45, 0), to.add(0, 0.45, 0));
        PonderFx.path(scene, PonderPalette.WHITE, auto.duration(), to.add(0, 0.8, 0), from.add(0, 0.8, 0));
        int balance = auto.showNoWait();
        scene.idle(balance / 3);
        charge(scene, secondBank, 2);
        charge(scene, bank, 2);
        scene.idle(balance - balance / 3 + 10);

        scene.overlay().showScrollInput(box, Direction.UP, 50);
        scene.idle(10);
        PonderFx.view(scene, 36, 28);
        scene.world().modifyBlockEntity(sink, CableConnectorBlockEntity.class, be -> be.setMode(ConnectorMode.PULL));
        PonderFx.Line pull = PonderFx.line(scene, "Pull takes up to 65,536 FE per tick out of the attached machine")
                .color(PonderPalette.OUTPUT).at(box);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.6F, pull.duration(), to, from);
        PonderFx.path(scene, PonderPalette.OUTPUT, pull.duration(), to.add(0, 0.4, 0), from.add(0, 0.4, 0));
        int transfer = pull.showNoWait();
        scene.idle(transfer / 3);
        charge(scene, bank, 1);
        charge(scene, secondBank, 3);
        scene.idle(transfer - transfer / 3 + 10);

        scene.world().hideSection(secondBank, Direction.UP);
        scene.idle(20);
        scene.world().restoreBlocks(secondBank);
        scene.world().showSection(generator, Direction.DOWN);
        scene.world().setKineticSpeed(generator, 64);
        scene.idle(15);

        scene.overlay().showScrollInput(box, Direction.UP, 50);
        scene.idle(10);
        PonderFx.view(scene, -29, 28);
        scene.world().modifyBlockEntity(sink, CableConnectorBlockEntity.class, be -> be.setMode(ConnectorMode.PUSH));
        PonderFx.Line push = PonderFx.line(scene, "Push sends FE into the attached machine and blocks the reverse direction")
                .color(PonderPalette.INPUT).at(box);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.6F, push.duration(), from, to);
        PonderFx.path(scene, PonderPalette.INPUT, push.duration(), from.add(0, 0.4, 0), to.add(0, 0.4, 0));
        push.show();

        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.5F, 200, from, to);
        int fill = PonderFx.line(scene, "Accumulators never push FE out by themselves, so their connectors decide which "
                        + "way it goes")
                .key().at(util.vector().blockSurface(util.grid().at(9, 2, 3), Direction.NORTH)).showNoWait();
        for (int level = 2; level <= 4; level++) {
            scene.idle(fill / 4);
            charge(scene, bank, level);
        }
        scene.idle(fill / 4 + 10);

        PonderFx.view(scene, 18, 34);
        scene.overlay().showScrollInput(box, Direction.UP, 70);
        scene.idle(10);
        scene.world().modifyBlockEntity(sink, CableConnectorBlockEntity.class, be -> be.setMode(ConnectorMode.PULL));
        PonderFx.path(scene, PonderPalette.OUTPUT, 150, to.add(0, 0.4, 0), from.add(0, 0.4, 0));
        PonderFx.line(scene, "Auto never pulls from a generator or feeds a motor. For a motor, set the bank's "
                        + "connector to Pull")
                .color(PonderPalette.RED).at(box).show();
        scene.markAsFinished();
    }

    static void splitter(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cable_splitter", "Splitting and Merging Cables");
        PonderFx.plate(scene);
        scene.showBasePlate();

        BlockPos junction = util.grid().at(5, 1, 4);
        Selection feed = util.select().fromTo(1, 1, 4, 4, 2, 4);
        Selection east = util.select().fromTo(6, 1, 4, 9, 2, 4);
        Selection north = util.select().fromTo(5, 1, 0, 5, 2, 3);
        Selection south = util.select().fromTo(5, 1, 5, 5, 2, 8);
        Selection banks = util.select().fromTo(9, 1, 4, 9, 2, 4).add(util.select().fromTo(5, 1, 0, 5, 2, 0))
                .add(util.select().fromTo(5, 1, 8, 5, 2, 8));
        Selection feedBank = util.select().fromTo(1, 1, 4, 1, 2, 4);
        Vec3 centre = util.vector().centerOf(junction);

        charge(scene, feedBank, 4);
        scene.idle(10);
        scene.world().showSection(feed, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(junction), Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "A cable joins only two neighbours. To branch a line, use a Cable Splitter")
                .key().at(util.vector().topOf(junction)).show();
        PonderFx.view(scene, -58, 24);
        PonderFx.line(scene, "Connect the supply to the large copper socket")
                .color(PonderPalette.INPUT).at(util.vector().blockSurface(junction, Direction.WEST)).show();

        PonderFx.view(scene, -14, 60);
        scene.world().showSection(east, Direction.WEST);
        scene.world().showSection(north, Direction.SOUTH);
        scene.world().showSection(south, Direction.NORTH);
        scene.idle(15);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.3F, 200, util.vector().centerOf(util.grid().at(2, 1, 4)),
                centre);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.3F, 200, centre,
                util.vector().centerOf(util.grid().at(8, 1, 4)));
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.3F, 200, centre,
                util.vector().centerOf(util.grid().at(5, 1, 1)));
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.3F, 200, centre,
                util.vector().centerOf(util.grid().at(5, 1, 7)));
        int share = PonderFx.line(scene, "The three brass sockets share the output. Watch the three banks charge together")
                .color(PonderPalette.OUTPUT).at(util.vector().blockSurface(junction, Direction.NORTH)).showNoWait();
        for (int level = 1; level <= 3; level++) {
            scene.idle(share / 4);
            charge(scene, banks, level);
            charge(scene, feedBank, 4 - level);
        }
        scene.idle(share / 4 + 10);

        PonderFx.line(scene, "Copper ring in, brass ring out: every junction follows that rule, and nothing flows "
                        + "backwards through one")
                .at(util.vector().topOf(junction)).show();

        PonderFx.view(scene, -47, 28);
        scene.overlay().showControls(util.vector().topOf(junction), Pointing.DOWN, 40)
                .withItem(AllItems.WRENCH.asStack())
                .rightClick();
        scene.idle(7);
        scene.world().hideSection(north.copy().add(south), Direction.UP);
        scene.idle(15);
        scene.world().modifyBlock(junction, s -> s.setValue(CableJunctionBlock.AXIS, Direction.Axis.Z), false);
        scene.idle(10);
        PonderFx.line(scene, "Wrench the junction to change its plane. Reconnect the branches to the new socket "
                        + "positions")
                .key().at(util.vector().topOf(junction)).show();
        scene.overlay().showControls(util.vector().topOf(junction), Pointing.DOWN, 30)
                .withItem(AllItems.WRENCH.asStack())
                .rightClick();
        scene.idle(7);
        scene.world().modifyBlock(junction, s -> s.setValue(CableJunctionBlock.AXIS, Direction.Axis.Y), false);
        scene.idle(20);

        PonderFx.view(scene, -27, 56);
        scene.world().showSection(north.copy().add(south), Direction.DOWN);
        scene.idle(15);
        scene.world().setBlock(junction, SplittheAtom.CABLE_MERGER.get().defaultBlockState()
                .setValue(CableJunctionBlock.FACING, Direction.WEST)
                .setValue(CableJunctionBlock.AXIS, Direction.Axis.Y), true);
        scene.effects().indicateSuccess(junction);
        scene.idle(15);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.3F, 200, util.vector().centerOf(util.grid().at(8, 1, 4)),
                centre);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.3F, 200, util.vector().centerOf(util.grid().at(5, 1, 1)),
                centre);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.3F, 200, util.vector().centerOf(util.grid().at(5, 1, 7)),
                centre);
        PonderFx.flow(scene, ParticleTypes.ELECTRIC_SPARK, 0.3F, 200, centre,
                util.vector().centerOf(util.grid().at(2, 1, 4)));
        PonderFx.line(scene, "A Merger reverses the layout. Three copper inputs feed one brass output")
                .key().at(util.vector().topOf(junction)).show();
        scene.markAsFinished();
    }

    static void accumulator(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("accumulator", "Storing Energy in Accumulators");
        PonderFx.plate(scene);
        scene.showBasePlate();

        Selection bank = util.select().fromTo(2, 1, 2, 3, 4, 3);
        Selection input = util.select().fromTo(0, 1, 3, 1, 1, 3);
        Selection comparator = util.select().fromTo(0, 1, 2, 1, 1, 2);
        BlockPos comparatorPos = util.grid().at(1, 1, 2);
        BlockPos lamp = util.grid().at(0, 1, 2);
        Vec3 front = util.vector().blockSurface(util.grid().at(2, 2, 2), Direction.NORTH);

        charge(scene, bank, 0);
        scene.idle(10);
        for (int y = 1; y <= 4; y++) {
            scene.world().showSection(util.select().fromTo(2, y, 2, 3, y, 3), Direction.DOWN);
            scene.idle(6);
        }
        scene.idle(10);
        PonderFx.line(scene, "Accumulators store FE. Like Fluid Tanks they join into one bank, up to 5x5 wide "
                        + "and 16 blocks tall")
                .key().at(front).show();
        PonderFx.line(scene, "Every block holds 2,000,000 FE, so a full 5x5x16 bank holds 800 million")
                .at(front).show();
        PonderFx.view(scene, -12, 47);
        PonderFx.line(scene, "Place a block on the bank to add a full layer. Sneak to add a single block")
                .at(front).show();

        PonderFx.view(scene, -65, 24);
        scene.world().showSection(input, Direction.EAST);
        scene.idle(10);
        PonderFx.sparks(scene, util.vector().centerOf(util.grid().at(1, 1, 3)), 0.4F, 80);
        for (int level = 1; level <= 4; level++) {
            charge(scene, bank, level);
            scene.idle(15);
        }
        PonderFx.line(scene, "Connect a cable on any face. The gauges rise as the bank charges")
                .key().at(util.vector().blockSurface(util.grid().at(2, 3, 2), Direction.WEST)).show();
        PonderFx.line(scene, "Set the connector to Pull to discharge the bank")
                .at(util.vector().topOf(util.grid().at(1, 1, 3))).show();

        PonderFx.view(scene, -22, 19);
        scene.world().showSection(comparator, Direction.DOWN);
        scene.idle(10);
        scene.world().modifyBlock(comparatorPos, s -> s.setValue(ComparatorBlock.POWERED, true), false);
        scene.world().modifyBlock(lamp, s -> s.setValue(RedstoneLampBlock.LIT, true), false);
        scene.effects().indicateRedstone(comparatorPos);
        PonderFx.line(scene, "A Comparator next to it reads how full it is")
                .key().at(util.vector().topOf(comparatorPos)).show();

        scene.world().destroyBlock(util.grid().at(2, 4, 2));
        scene.world().destroyBlock(util.grid().at(3, 4, 3));
        scene.idle(15);
        PonderFx.view(scene, -46, 43);
        PonderFx.line(scene, "Breaking blocks off a bank leaves every remaining block its share of the charge")
                .at(util.vector().topOf(util.grid().at(3, 3, 2))).show();
        scene.world().restoreBlocks(util.select().fromTo(2, 4, 2, 3, 4, 3));
        scene.idle(10);

        scene.overlay().showControls(front, Pointing.LEFT, 90).withItem(AllItems.GOGGLES.asStack());
        PonderFx.line(scene, "Goggles show the stored charge")
                .color(PonderPalette.BLUE).at(front).show();
        scene.markAsFinished();
    }
}
