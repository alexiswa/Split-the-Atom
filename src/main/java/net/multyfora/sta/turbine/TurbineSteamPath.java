package net.multyfora.sta.turbine;

import org.jetbrains.annotations.Nullable;

import net.multyfora.sta.heat.HeatTuning;
import net.multyfora.sta.heat.TankHeat;
import net.multyfora.sta.heat.WaterPhysics;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public final class TurbineSteamPath {

    public interface Supply {

        double pressure();

        double temperature();

        int draw(int amount);
    }

    public interface Exhaust {

        double pressure();

        int accept(TurbineSteamPath source, TurbineSize size);
    }

    private static final String KEY_CHEST = "Chest";
    private static final String KEY_CHEST_PRESSURE = "ChestPressure";
    private static final String KEY_CHEST_TEMPERATURE = "ChestTemperature";
    private static final String KEY_CHEST_QUALITY = "ChestQuality";
    private static final String KEY_CROSSOVER = "Crossover";
    private static final String KEY_CROSSOVER_TEMPERATURE = "CrossoverTemperature";
    private static final String KEY_CROSSOVER_QUALITY = "CrossoverQuality";
    private static final String KEY_HOOD = "Hood";
    private static final String KEY_HOOD_TEMPERATURE = "HoodTemperature";
    private static final String KEY_HOOD_QUALITY = "HoodQuality";
    private static final String KEY_HP_CARRY = "HpCarry";
    private static final String KEY_LP_CARRY = "LpCarry";

    private int chest;
    private double chestPressure = HeatTuning.AMBIENT_PRESSURE;
    private double chestKelvin = HeatTuning.AMBIENT_TEMPERATURE;
    private double chestQuality = 1.0D;
    private int crossover;
    private double crossoverKelvin = HeatTuning.AMBIENT_TEMPERATURE;
    private double crossoverQuality = 1.0D;
    private int hood;
    private double hoodKelvin = HeatTuning.BOILING_POINT;
    private double hoodQuality = 1.0D;
    private int externalAdmission;
    private double hpCarry;
    private double lpCarry;

    private int admitted;
    private int hpFlow;
    private int lpFlow;
    private int exhausted;
    private double hpKw;
    private double lpKw;
    private double inletPressure = HeatTuning.AMBIENT_PRESSURE;
    private double crossoverPressure = HeatTuning.AMBIENT_PRESSURE;
    private double hoodPressure = HeatTuning.AMBIENT_PRESSURE;

    public void tick(TurbineSize size, @Nullable Supply supply, @Nullable Exhaust exhaust) {
        admitted = externalAdmission;
        externalAdmission = 0;
        double supplyPressure = supply == null ? 0.0D : supply.pressure();
        if (supply != null && supplyPressure > chestPressure(size)) {
            int wanted = (int) Math.floor(size.chestCapacity() - chest * chestPressure / supplyPressure);
            int drawn = Mth.clamp(supply.draw(Mth.clamp(wanted, 0, chestRoom(size))), 0, chestRoom(size));
            admit(drawn, supplyPressure, supply.temperature(), 1.0D);
            admitted += drawn;
        }

        double sink = exhaust == null ? HeatTuning.TANK_MIN_PRESSURE : exhaust.pressure();

        ExpansionSection hp = size.hp();
        ExpansionSection lp = size.lp();
        hpFlow = lpFlow = 0;
        hpKw = lpKw = 0.0D;
        inletPressure = chestPressure(size);
        if (hp != null && lp != null) {
            crossoverPressure = crossoverPressure(size, hoodPressure(size, sink));
            double hpSwallow = Math.min(hp.swallowing(inletPressure, crossoverPressure),
                    size.designFlow() * TurbineTuning.GOVERNOR_FLOW_LIMIT);
            hpFlow = take(hpSwallow + hpCarry, chest, size.crossoverCapacity() - crossover);
            hpCarry = carry(hpSwallow + hpCarry, hpFlow);
            if (hpFlow > 0) {
                ExpansionSection.Result high = hp.expand(hpFlow, chestKelvin, chestQuality, inletPressure, crossoverPressure);
                hpKw = high.kilowatts();
                chest -= hpFlow;
                crossoverKelvin = TankHeat.mix(crossoverKelvin, crossover, hpFlow, high.exitKelvin());
                crossoverQuality = TankHeat.mix(crossoverQuality, crossover, hpFlow, high.exitQuality());
                crossover += hpFlow;
            }

            hoodPressure = hoodPressure(size, sink);
            crossoverPressure = crossoverPressure(size, hoodPressure);
            double lpSwallow = lp.swallowing(crossoverPressure, hoodPressure);
            lpFlow = take(lpSwallow + lpCarry, crossover, size.hoodCapacity() - hood);
            lpCarry = carry(lpSwallow + lpCarry, lpFlow);
            if (lpFlow > 0) {
                ExpansionSection.Result low = lp.expand(lpFlow, crossoverKelvin, crossoverQuality,
                        crossoverPressure, hoodPressure);
                lpKw = low.kilowatts();
                crossover -= lpFlow;
                collect(lpFlow, low);
            }
        } else {
            boolean high = hp != null;
            ExpansionSection section = high ? hp : lp;
            hoodPressure = hoodPressure(size, sink);
            crossoverPressure = hoodPressure;
            double swallow = Math.min(section.swallowing(inletPressure, hoodPressure),
                    size.designFlow() * TurbineTuning.GOVERNOR_FLOW_LIMIT);
            double owed = swallow + (high ? hpCarry : lpCarry);
            int flow = take(owed, chest, size.hoodCapacity() - hood);
            double kilowatts = 0.0D;
            if (flow > 0) {
                ExpansionSection.Result result = section.expand(flow, chestKelvin, chestQuality, inletPressure, hoodPressure);
                kilowatts = result.kilowatts();
                chest -= flow;
                collect(flow, result);
            }
            if (high) {
                hpFlow = flow;
                hpKw = kilowatts;
                hpCarry = carry(owed, flow);
            } else {
                lpFlow = flow;
                lpKw = kilowatts;
                lpCarry = carry(owed, flow);
            }
        }

        exhausted = exhaust == null || hood <= 0 ? 0 : Mth.clamp(exhaust.accept(this, size), 0, hood);
        hood -= exhausted;
        hoodPressure = hoodPressure(size, exhaust == null ? sink : exhaust.pressure());
    }

    private static int take(double wanted, int available, int room) {
        return Math.max(0, Math.min((int) Math.floor(wanted), Math.min(available, room)));
    }

    private static double carry(double wanted, int moved) {
        double left = wanted - moved;
        return left >= 1.0D ? 0.0D : Math.max(0.0D, left);
    }

    public int fillChest(TurbineSize size, int amount, double pressure, double kelvin, boolean execute) {
        int taken = Math.max(0, Math.min(amount, chestRoom(size)));
        if (execute && taken > 0) {
            admit(taken, pressure, kelvin, 1.0D);
            externalAdmission += taken;
        }
        return taken;
    }

    public int drainHood(int amount, boolean execute) {
        int taken = Math.max(0, Math.min(amount, hood));
        if (execute) {
            hood -= taken;
        }
        return taken;
    }

    private void collect(int amount, ExpansionSection.Result result) {
        hoodKelvin = TankHeat.mix(hoodKelvin, hood, amount, result.exitKelvin());
        hoodQuality = TankHeat.mix(hoodQuality, hood, amount, result.exitQuality());
        hood += amount;
    }

    int admitExhaust(TurbineSize size, TurbineSteamPath source, TurbineSize sourceSize) {
        double dropPerMb = source.chestPressure / sourceSize.hoodCapacity();
        double pressure = dropPerMb * source.hood;
        double difference = pressure - chestPressure(size);
        if (source == this || difference <= 0.0D) {
            return 0;
        }
        double risePerMb = pressure / size.chestCapacity();
        int moved = take(difference / (dropPerMb + risePerMb), source.hood, chestRoom(size));
        admit(moved, pressure, source.hoodKelvin, source.hoodQuality);
        externalAdmission += moved;
        return moved;
    }

    private void admit(int amount, double pressure, double kelvin, double quality) {
        if (amount <= 0) {
            return;
        }
        chestPressure = TankHeat.mix(chestPressure, chest, amount, pressure);
        chestKelvin = TankHeat.mix(chestKelvin, chest, amount, kelvin);
        chestQuality = TankHeat.mix(chestQuality, chest, amount, quality);
        chest += amount;
    }

    private int chestRoom(TurbineSize size) {
        return Math.max(0, size.chestCapacity() - chest);
    }

    double chestPressure(TurbineSize size) {
        return Math.max(HeatTuning.TANK_MIN_PRESSURE, chestPressure * chest / (double) size.chestCapacity());
    }

    private double hoodPressure(TurbineSize size, double sink) {
        return Math.max(sink, chestPressure * hood / (double) size.hoodCapacity());
    }

    private double crossoverPressure(TurbineSize size, double hood) {
        return Math.max(hood, chestPressure * crossover / (double) size.crossoverCapacity());
    }

    public int held() {
        return chest + crossover + hood;
    }

    public void clear() {
        chest = 0;
        crossover = 0;
        hood = 0;
        hpCarry = 0.0D;
        lpCarry = 0.0D;
        chestQuality = crossoverQuality = hoodQuality = 1.0D;
        externalAdmission = admitted = hpFlow = lpFlow = exhausted = 0;
        hpKw = lpKw = 0.0D;
    }

    public double shaftKw() {
        return (hpKw + lpKw) * TurbineTuning.MECHANICAL_EFFICIENCY;
    }

    public double hpKw() {
        return hpKw * TurbineTuning.MECHANICAL_EFFICIENCY;
    }

    public double lpKw() {
        return lpKw * TurbineTuning.MECHANICAL_EFFICIENCY;
    }

    public int chest() {
        return chest;
    }

    public int crossover() {
        return crossover;
    }

    public int hood() {
        return hood;
    }

    public int admitted() {
        return admitted;
    }

    public int hpFlow() {
        return hpFlow;
    }

    public int lpFlow() {
        return lpFlow;
    }

    public int exhausted() {
        return exhausted;
    }

    public double inletPressure() {
        return inletPressure;
    }

    public double crossoverPressure() {
        return crossoverPressure;
    }

    public double hoodPressure() {
        return hoodPressure;
    }

    public double inletKelvin() {
        return chestKelvin;
    }

    public double crossoverQuality() {
        return crossoverQuality;
    }

    public double hoodKelvin() {
        return hoodKelvin;
    }

    public double inletQuality() {
        return chestQuality;
    }

    public double hoodQuality() {
        return hoodQuality;
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(KEY_CHEST, chest);
        tag.putDouble(KEY_CHEST_PRESSURE, chestPressure);
        tag.putDouble(KEY_CHEST_TEMPERATURE, chestKelvin);
        tag.putDouble(KEY_CHEST_QUALITY, chestQuality);
        tag.putInt(KEY_CROSSOVER, crossover);
        tag.putDouble(KEY_CROSSOVER_TEMPERATURE, crossoverKelvin);
        tag.putDouble(KEY_CROSSOVER_QUALITY, crossoverQuality);
        tag.putInt(KEY_HOOD, hood);
        tag.putDouble(KEY_HOOD_TEMPERATURE, hoodKelvin);
        tag.putDouble(KEY_HOOD_QUALITY, hoodQuality);
        tag.putDouble(KEY_HP_CARRY, hpCarry);
        tag.putDouble(KEY_LP_CARRY, lpCarry);
        return tag;
    }

    public void read(CompoundTag tag) {
        chest = Math.max(0, tag.getInt(KEY_CHEST));
        chestPressure = tag.contains(KEY_CHEST_PRESSURE) ? tag.getDouble(KEY_CHEST_PRESSURE) : HeatTuning.AMBIENT_PRESSURE;
        chestKelvin = tag.contains(KEY_CHEST_TEMPERATURE) ? tag.getDouble(KEY_CHEST_TEMPERATURE)
                : HeatTuning.AMBIENT_TEMPERATURE;
        chestQuality = tag.contains(KEY_CHEST_QUALITY) ? tag.getDouble(KEY_CHEST_QUALITY) : 1.0D;
        crossover = Math.max(0, tag.getInt(KEY_CROSSOVER));
        crossoverKelvin = tag.contains(KEY_CROSSOVER_TEMPERATURE) ? tag.getDouble(KEY_CROSSOVER_TEMPERATURE)
                : HeatTuning.AMBIENT_TEMPERATURE;
        crossoverQuality = tag.contains(KEY_CROSSOVER_QUALITY) ? tag.getDouble(KEY_CROSSOVER_QUALITY) : 1.0D;
        hood = Math.max(0, tag.getInt(KEY_HOOD));
        hoodKelvin = tag.contains(KEY_HOOD_TEMPERATURE) ? tag.getDouble(KEY_HOOD_TEMPERATURE)
                : WaterPhysics.boilingPointKelvin(hoodPressure);
        hoodQuality = tag.contains(KEY_HOOD_QUALITY) ? tag.getDouble(KEY_HOOD_QUALITY) : 1.0D;
        hpCarry = tag.getDouble(KEY_HP_CARRY);
        lpCarry = tag.getDouble(KEY_LP_CARRY);
    }
}
