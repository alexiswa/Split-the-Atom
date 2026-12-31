package net.multyfora.sta.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.multyfora.sta.heat.HeatTuning;
import net.multyfora.sta.instrument.Alarm;
import net.multyfora.sta.instrument.Channel;
import net.multyfora.sta.instrument.Instruments;
import net.multyfora.sta.instrument.InstrumentBlock;
import net.multyfora.sta.instrument.SystemKind;
import net.multyfora.sta.instrument.SystemLinkBlockEntity;
import net.multyfora.sta.instrument.SystemReading;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

final class InstrumentScenes {

    private InstrumentScenes() {
    }

    private static CompoundTag reading(double pressure, double target, float rpm, boolean venting) {
        double max = HeatTuning.PRESSURISER_MAX_PRESSURE;
        return SystemReading.builder(SystemKind.PRESSURISER)
                .value(Channel.PRESSURE, pressure, max)
                .value(Channel.SET_POINT, target, max)
                .value(Channel.SPEED, rpm, 256.0D)
                .alarm(Alarm.HIGH_PRESSURE, pressure >= HeatTuning.TANK_MAX_PRESSURE * 0.9D)
                .alarm(Alarm.VENTING, venting)
                .alarm(Alarm.IDLE, rpm == 0.0F)
                .alarm(Alarm.AT_PRESSURE, rpm != 0.0F && Math.abs(pressure - target) <= target * 0.03D)
                .build()
                .write();
    }

    private static void feed(CreateSceneBuilder scene, Selection link, CompoundTag reading) {
        scene.world().modifyBlockEntityNBT(link, SystemLinkBlockEntity.class,
                nbt -> nbt.put(SystemLinkBlockEntity.KEY_READING, reading.copy()));
    }

    static void basics(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("instrument", "Monitoring a Plant");
        PonderFx.plate(scene);
        scene.showBasePlate();

        Selection pressuriser = util.select().fromTo(0, 1, 2, 1, 2, 2);
        Selection link = util.select().position(1, 3, 2);
        Selection wall = util.select().fromTo(2, 1, 6, 6, 3, 6);
        Selection screen = util.select().position(3, 2, 5);
        Selection gauge = util.select().position(4, 2, 5);
        Selection meter = util.select().position(5, 2, 5);
        Selection lamp = util.select().position(3, 3, 5);
        Selection annunciator = util.select().position(4, 3, 5);
        Selection cased = util.select().position(6, 1, 4);
        BlockPos linkPos = util.grid().at(1, 3, 2);
        Vec3 linkTop = util.vector().topOf(linkPos);
        Vec3 pressuriserFront = util.vector().blockSurface(util.grid().at(1, 1, 2), Direction.NORTH);

        feed(scene, link, reading(HeatTuning.AMBIENT_PRESSURE, HeatTuning.AMBIENT_PRESSURE, 0.0F, false));
        scene.idle(10);
        scene.world().showSection(pressuriser, Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "Use a System Link to watch this Pressuriser from a control room")
                .key().at(pressuriserFront).show();

        PonderFx.view(scene, -55, 45);
        scene.world().showSection(link, Direction.DOWN);
        scene.idle(15);
        PonderFx.line(scene, "Place a System Link on any block of the machine. It reads it twice a second, and its "
                        + "bulb turns amber or red when something is wrong")
                .key().at(linkTop).outline(link).show();

        scene.overlay().showControls(linkTop, Pointing.DOWN, 60).rightClick()
                .withItem(Instruments.ANALOGUE_GAUGE.get().asItem().getDefaultInstance());
        scene.idle(10);
        PonderFx.line(scene, "Right-click the link with a gauge, then place the gauge within 128 blocks")
                .at(linkTop).show();

        PonderFx.view(scene, -5, 17);
        scene.world().showSection(wall, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(screen, Direction.NORTH);
        scene.world().showSection(gauge, Direction.NORTH);
        scene.world().showSection(meter, Direction.NORTH);
        scene.world().showSection(lamp, Direction.NORTH);
        scene.world().showSection(annunciator, Direction.NORTH);
        scene.idle(15);

        scene.world().setKineticSpeed(pressuriser, 128);
        double target = HeatTuning.AMBIENT_PRESSURE + (HeatTuning.PRESSURISER_MAX_PRESSURE
                - HeatTuning.AMBIENT_PRESSURE) * 0.5D;
        for (int i = 1; i <= 8; i++) {
            feed(scene, link, reading(HeatTuning.AMBIENT_PRESSURE + (target - HeatTuning.AMBIENT_PRESSURE) * i / 8.0D,
                    target, 128.0F, false));
            scene.idle(8);
        }
        Vec3 screenFace = util.vector().blockSurface(util.grid().at(3, 2, 5), Direction.NORTH);
        PonderFx.line(scene, "The screen follows pressure as the shaft speeds up. Right-click for alarms or a trend "
                        + "graph")
                .key().at(screenFace).show();
        PonderFx.line(scene, "Analogue Gauges and Level Meters follow one value. Right-click to choose which; a "
                        + "Comparator reads how full the scale is")
                .at(util.vector().blockSurface(util.grid().at(4, 2, 5), Direction.NORTH)).show();

        scene.world().setKineticSpeed(pressuriser, 32);
        double lower = HeatTuning.AMBIENT_PRESSURE + (HeatTuning.PRESSURISER_MAX_PRESSURE
                - HeatTuning.AMBIENT_PRESSURE) * 0.125D;
        feed(scene, link, reading(target * 0.8D, lower, 32.0F, true));
        scene.idle(10);
        Vec3 lampFace = util.vector().blockSurface(util.grid().at(3, 3, 5), Direction.NORTH);
        PonderFx.line(scene, "Slowing the shaft opens the vent. The Warning Light signals the alarm with redstone")
                .key().color(PonderPalette.RED).at(lampFace).show();
        PonderFx.line(scene, "Annunciator Panels show six alarms at once. A second panel can show the next six")
                .at(util.vector().blockSurface(util.grid().at(4, 3, 5), Direction.NORTH)).show();
        feed(scene, link, reading(lower, lower, 32.0F, false));
        scene.idle(20);

        PonderFx.view(scene, 29, 27);
        scene.world().showSection(cased, Direction.DOWN);
        scene.idle(15);
        Vec3 casedTop = util.vector().topOf(util.grid().at(6, 1, 4));
        PonderFx.line(scene, "A wall mount sits flat. A floor mount has a deeper case. Wrench a wall instrument to "
                        + "switch styles")
                .key().at(casedTop).show();
        scene.overlay().showControls(screenFace, Pointing.DOWN, 40).rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        scene.world().modifyBlocks(screen, s -> s.setValue(InstrumentBlock.FLAT, false), false);
        scene.idle(40);
        scene.markAsFinished();
    }
}
