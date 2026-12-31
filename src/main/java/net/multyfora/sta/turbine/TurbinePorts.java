package net.multyfora.sta.turbine;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;

import net.multyfora.sta.fluid.StaFluids;
import net.multyfora.sta.heat.HeatTuning;
import net.multyfora.sta.heat.SteamSink;
import net.multyfora.sta.pipe.SteamNetwork;
import net.multyfora.sta.pipe.SteamVents;
import net.multyfora.sta.tank.ReinforcedTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class TurbinePorts {

    public enum Status {
        CONNECTED, NO_PIPE, NOTHING_ON_PIPE, VENTING
    }

    @Nullable
    private ReinforcedTankBlockEntity supplyVessel;
    @Nullable
    private SteamSink exhaustSink;
    @Nullable
    private TurbinePortBlockEntity upstream;
    @Nullable
    private TurbinePortBlockEntity downstream;
    private Status inletStatus = Status.NO_PIPE;
    private Status exhaustStatus = Status.NO_PIPE;
    private List<SteamVents.Mouth> exhaustVents = List.of();
    private SteamNetwork.Route inletRoute;
    private SteamNetwork.Route exhaustRoute;
    private int cooldown;

    public void tick(Level level, TurbineLayout layout) {
        if (cooldown-- > 0 && valid()) {
            return;
        }
        cooldown = TurbineTuning.PORT_SCAN_INTERVAL;
        refresh(level, layout);
    }

    public void refresh(Level level, TurbineLayout layout) {
        supplyVessel = null;
        exhaustSink = null;
        upstream = downstream = null;
        exhaustVents = List.of();

        inletRoute = exhaustRoute = null;
        BlockPos inlet = layout.inletPort();
        Direction inletSide = layout.inletOpening();
        inletStatus = opensOnto(level, inlet, inletSide) ? Status.NOTHING_ON_PIPE : Status.NO_PIPE;
        if (inletStatus != Status.NO_PIPE) {
            inletRoute = SteamNetwork.port(level, inlet, inletSide, true);
            if (inletRoute == null) {
                cooldown = 0;
            } else {
                supplyVessel = inletRoute.vessel(level);
                if (supplyVessel == null) {
                    upstream = inletRoute.turbine(level, layout.chest(), TurbinePortBlock.Role.EXHAUST);
                }
            }
            if (supplyVessel != null || upstream != null && upstream.chest() != null) {
                inletStatus = Status.CONNECTED;
            }
        }

        BlockPos exhaust = layout.exhaustPort();
        Direction exhaustSide = layout.exhaustOpening();
        exhaustStatus = opensOnto(level, exhaust, exhaustSide) ? Status.NOTHING_ON_PIPE : Status.NO_PIPE;
        if (exhaustStatus != Status.NO_PIPE) {
            exhaustRoute = SteamNetwork.port(level, exhaust, exhaustSide, false);
            if (exhaustRoute == null) {
                cooldown = 0;
                return;
            }
            exhaustSink = exhaustRoute.sink(level);
            if (exhaustSink == null) {
                downstream = exhaustRoute.turbine(level, layout.chest(), TurbinePortBlock.Role.INLET);
            }
            if (exhaustSink != null || downstream != null && downstream.chest() != null) {
                exhaustStatus = Status.CONNECTED;
            }
        }
        if (exhaustSink == null && downstream == null && level instanceof ServerLevel server) {
            List<SteamVents.Mouth> vents = new ArrayList<>();
            if (exhaustStatus == Status.NO_PIPE) {
                if (SteamVents.opensToAir(server, exhaust, exhaustSide)) {
                    vents.add(new SteamVents.Mouth(exhaust, exhaustSide, 0.0D, true));
                }
            } else {
                exhaustRoute.vent(server, vents);
            }
            if (!vents.isEmpty()) {
                exhaustVents = List.copyOf(vents);
                exhaustStatus = Status.VENTING;
            }
        }
    }

    private boolean valid() {
        return (inletRoute == null || inletRoute.valid()) && (exhaustRoute == null || exhaustRoute.valid())
                && (supplyVessel == null || !supplyVessel.isRemoved())
                && (!(exhaustSink instanceof BlockEntity be) || !be.isRemoved())
                && (upstream == null || upstream.chest() != null)
                && (downstream == null || downstream.chest() != null);
    }

    public static boolean opensOnto(Level level, BlockPos port, Direction opening) {
        BlockPos outer = port.relative(opening);
        if (!level.isLoaded(outer)) {
            return false;
        }
        FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, outer);
        if (pipe != null) {
            return pipe.canHaveFlowToward(level.getBlockState(outer), opening.getOpposite());
        }
        return level.getCapability(Capabilities.FluidHandler.BLOCK, outer, opening.getOpposite()) != null;
    }

    @Nullable
    public TurbineSteamPath.Supply supply(Level level) {
        ReinforcedTankBlockEntity vessel = supplyVessel;
        if (vessel == null || vessel.isRemoved()) {
            return null;
        }
        return new TurbineSteamPath.Supply() {

            @Override
            public double pressure() {
                return vessel.getPressure();
            }

            @Override
            public double temperature() {
                return vessel.getTemperature();
            }

            @Override
            public int draw(int amount) {
                if (amount <= 0) {
                    return 0;
                }
                IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, vessel.getBlockPos(), null);
                if (handler == null) {
                    return 0;
                }
                return handler.drain(new FluidStack(StaFluids.STEAM.get(), amount), FluidAction.EXECUTE).getAmount();
            }
        };
    }

    public boolean feedsTurbine() {
        return downstream != null;
    }

    @Nullable
    public TurbineSteamPath.Exhaust exhaust() {
        if (downstream != null) {
            TurbineSteamChestBlockEntity target = downstream.chest();
            if (target == null) {
                return null;
            }
            return new TurbineSteamPath.Exhaust() {

                @Override
                public double pressure() {
                    return target.steam().chestPressure(target.size());
                }

                @Override
                public int accept(TurbineSteamPath source, TurbineSize size) {
                    int moved = target.steam().admitExhaust(target.size(), source, size);
                    if (moved > 0) {
                        target.setChanged();
                    }
                    return moved;
                }
            };
        }
        SteamSink sink = exhaustSink;
        if (sink == null && !exhaustVents.isEmpty()) {
            return new TurbineSteamPath.Exhaust() {

                @Override
                public double pressure() {
                    return HeatTuning.AMBIENT_PRESSURE;
                }

                @Override
                public int accept(TurbineSteamPath source, TurbineSize size) {
                    return source.hood();
                }
            };
        }
        if (sink == null || sink instanceof BlockEntity be && be.isRemoved()) {
            return null;
        }
        return new TurbineSteamPath.Exhaust() {

            @Override
            public double pressure() {
                return sink.getPressure();
            }

            @Override
            public int accept(TurbineSteamPath source, TurbineSize size) {
                return sink.receiveSteam(source.hood());
            }
        };
    }

    public double supplyPressure() {
        return supplyVessel == null ? HeatTuning.AMBIENT_PRESSURE : supplyVessel.getPressure();
    }

    public double supplyTemperature() {
        return supplyVessel == null ? HeatTuning.BOILING_POINT : supplyVessel.getTemperature();
    }

    @Nullable
    public SteamSink exhaustSink() {
        return exhaustSink;
    }

    public List<SteamVents.Mouth> exhaustVents() {
        return exhaustVents;
    }

    public Status inletStatus() {
        return inletStatus;
    }

    public Status exhaustStatus() {
        return exhaustStatus;
    }

    public void forget() {
        inletRoute = exhaustRoute = null;
        supplyVessel = null;
        exhaustSink = null;
        upstream = downstream = null;
        exhaustVents = List.of();
        inletStatus = exhaustStatus = Status.NO_PIPE;
        cooldown = 0;
    }
}
