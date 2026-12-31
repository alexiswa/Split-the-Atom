package net.multyfora.sta.tower;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.multyfora.sta.instrument.Measurable;
import net.multyfora.sta.SplittheAtom;
import net.multyfora.sta.StaGoggles;
import net.multyfora.sta.condenser.CondenserBlockEntity;
import net.multyfora.sta.heat.HeatTuning;
import net.multyfora.sta.heat.TankHeat;
import net.multyfora.sta.particle.CoolingPlumeParticle;
import net.multyfora.sta.pipe.PipePressure;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class CoolingTowerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, Measurable {

    private static final String KEY_WATER = "Water";
    private static final String KEY_TEMPERATURE = "Temperature";
    private static final String KEY_INLET = "InletTemperature";
    private static final String KEY_OUTLET = "OutletTemperature";
    private static final String KEY_FLOW = "Flow";
    private static final String KEY_EVAPORATION = "Evaporation";
    private static final String KEY_EVAPORATION_REMAINDER = "EvaporationRemainder";
    private static final String KEY_DRAFT = "Draft";
    private static final String KEY_RISE = "SteamRise";
    private static final String KEY_UP_SHARE = "SteamUpShare";
    private static final String KEY_CHOKED = "Choked";
    private static final String KEY_MEASURED = "DraftMeasured";

    private static final int HEADER_REFRESH = 20;

    @Nullable
    private List<CoolingTowerBlockEntity> header;
    private long headerAt;
    private int nextSpray;
    private int water;
    private int pendingSpray;
    private double evaporationRemainder;
    private double supplyKelvin = HeatTuning.AMBIENT_TEMPERATURE;
    private double kelvin = HeatTuning.AMBIENT_TEMPERATURE;
    private double inletKelvin = HeatTuning.AMBIENT_TEMPERATURE;
    private double outletKelvin = HeatTuning.AMBIENT_TEMPERATURE;
    private int sprayedIn;
    private double evaporatedIn;
    private double flow;
    private double evaporation;
    private double sentFlow;
    private double sentEvaporation;
    private DraftSite site;
    private double draft = CoolingTowerTuning.DRAFT_UNKNOWN;
    private double rise;
    private double upShare;
    private boolean choked;
    private boolean measured;
    private long sprayedTick = Long.MIN_VALUE;
    private int sprayedThisTick;
    private boolean fed;
    private int scanCooldown;
    private boolean dirty;

    private final IFluidHandler spray = new Spray();
    private final IFluidHandler basin = new Basin();

    public CoolingTowerBlockEntity(BlockPos pos, BlockState state) {
        this(SplittheAtom.COOLING_TOWER_ENTITY.get(), pos, state);
    }

    public CoolingTowerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, SplittheAtom.COOLING_TOWER_ENTITY.get(),
                (be, side) -> be.isBasin() ? be.basin : be.spray);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    private CoolingTowerBlock.Part part() {
        return getBlockState().getBlock() instanceof CoolingTowerBlock block ? block.part()
                : CoolingTowerBlock.Part.SPRAY;
    }

    public boolean isBasin() {
        return part() == CoolingTowerBlock.Part.BASIN;
    }

    public boolean isSpray() {
        return part() == CoolingTowerBlock.Part.SPRAY;
    }

    private int landing() {
        if (level == null) {
            return -1;
        }
        BlockPos.MutableBlockPos cursor = worldPosition.mutable();
        for (int fall = 0; fall <= CoolingTowerTuning.MAX_FALL; fall++) {
            cursor.move(0, -1, 0);
            BlockState here = level.getBlockState(cursor);
            if (here.getBlock() instanceof CoolingTowerBasinBlock) {
                return fall;
            }
            if (!here.getCollisionShape(level, cursor).isEmpty()) {
                return -1;
            }
        }
        return -1;
    }

    public CoolingTowerBlockEntity basinBelow() {
        int fall = landing();
        return fall >= 0 && level.getBlockEntity(worldPosition.below(fall + 1)) instanceof CoolingTowerBlockEntity foot
                ? foot : null;
    }

    public int fallBelow() {
        return Math.max(0, landing());
    }

    public static double airflow(double draft) {
        double pull = Math.max(0.0D, Math.min(1.0D, draft));
        return CoolingTowerTuning.DRAFT_FLOOR
                + (CoolingTowerTuning.DRAFT_CEILING - CoolingTowerTuning.DRAFT_FLOOR) * pull * Math.sqrt(pull);
    }

    public static double draftOf(double rise) {
        return Math.sqrt(Math.max(0.0D, Math.min(1.0D, rise / CoolingTowerTuning.DRAFT_FULL_RISE)));
    }

    public static double cooled(double in, int fall, double draft) {
        if (in <= CoolingTowerTuning.WET_BULB || fall <= 0) {
            return in;
        }
        return CoolingTowerTuning.WET_BULB + (in - CoolingTowerTuning.WET_BULB)
                * Math.exp(-CoolingTowerTuning.FALL_TRANSFER * fall * airflow(draft));
    }

    public List<CoolingTowerBlockEntity> header() {
        if (level == null) {
            return List.of(this);
        }
        long now = level.getGameTime();
        if (header != null && now - headerAt < HEADER_REFRESH && now >= headerAt) {
            return header;
        }
        List<CoolingTowerBlockEntity> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<CoolingTowerBlockEntity> frontier = new ArrayDeque<>();
        frontier.add(this);
        seen.add(worldPosition);
        while (!frontier.isEmpty() && found.size() < CoolingTowerTuning.MAX_HEADER) {
            CoolingTowerBlockEntity current = frontier.removeFirst();
            found.add(current);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighbour = current.worldPosition.relative(direction);
                if (seen.add(neighbour) && level.isLoaded(neighbour)
                        && level.getBlockEntity(neighbour) instanceof CoolingTowerBlockEntity next && next.isSpray()) {
                    frontier.addLast(next);
                }
            }
        }
        List<CoolingTowerBlockEntity> shared = Collections.unmodifiableList(found);
        if (frontier.isEmpty() && isSpray()) {
            for (CoolingTowerBlockEntity member : shared) {
                member.header = shared;
                member.headerAt = now;
            }
        }
        return shared;
    }

    void clearHeader() {
        if (header != null) {
            for (CoolingTowerBlockEntity member : header) {
                member.header = null;
            }
        }
    }

    private record Outlet(CoolingTowerBlockEntity spray, CoolingTowerBlockEntity foot, int capacity, int index) {
    }

    @Nullable
    private Outlet outlet(int index) {
        int used = sprayedTick == level.getGameTime() ? sprayedThisTick : 0;
        if (used >= CoolingTowerTuning.SPRAY_RATE || isRemoved()) {
            return null;
        }
        CoolingTowerBlockEntity foot = basinBelow();
        if (foot == null || foot.water >= CoolingTowerTuning.BASIN_CAPACITY) {
            return null;
        }
        return new Outlet(this, foot, Math.min(CoolingTowerTuning.SPRAY_RATE - used,
                CoolingTowerTuning.BASIN_CAPACITY - foot.water), index);
    }

    private int sprayWater(FluidStack resource, IFluidHandler.FluidAction action) {
        if (level == null || isRemoved() || resource.isEmpty() || !resource.getFluid().isSame(Fluids.WATER)) {
            return 0;
        }
        List<CoolingTowerBlockEntity> members = header();
        CoolingTowerBlockEntity first = members.getFirst();
        List<Outlet> outlets = new ArrayList<>(members.size());
        int capacity = 0;
        for (int i = 0; i < members.size(); i++) {
            int index = (first.nextSpray + i) % members.size();
            Outlet outlet = members.get(index).outlet(index);
            if (outlet == null) {
                continue;
            }
            capacity += outlet.capacity();
            if (action.simulate() && capacity >= resource.getAmount()) {
                return resource.getAmount();
            }
            outlets.add(outlet);
        }
        int accepted = Math.min(resource.getAmount(), capacity);
        if (action.simulate() || accepted == 0) {
            return accepted;
        }
        int share = accepted / outlets.size();
        int extra;
        while (true) {
            extra = accepted;
            int open = 0;
            for (Outlet outlet : outlets) {
                extra -= Math.min(share, outlet.capacity());
                if (outlet.capacity() > share) {
                    open++;
                }
            }
            if (open == 0 || extra < open) {
                break;
            }
            share += extra / open;
        }
        for (Outlet outlet : outlets) {
            int amount = Math.min(share, outlet.capacity());
            if (extra > 0 && amount < outlet.capacity()) {
                amount++;
                extra--;
                first.nextSpray = (outlet.index() + 1) % members.size();
            }
            if (amount > 0) {
                outlet.spray().rain(outlet.foot(), amount, supplyKelvin);
            }
        }
        fed = true;
        return accepted;
    }

    private void rain(CoolingTowerBlockEntity foot, int taken, double warm) {
        long now = level.getGameTime();
        sprayedThisTick = sprayedTick == now ? sprayedThisTick + taken : taken;
        sprayedTick = now;
        int fall = worldPosition.getY() - foot.worldPosition.getY() - 1;
        inletKelvin = warm;
        double out = cooled(warm, fall, draft);
        double heat = taken * HeatTuning.TANK_LIQUID_SPECIFIC_HEAT * (warm - out);
        double evaporated = Math.min(taken, Math.max(0.0D, heat) / CoolingTowerTuning.EVAPORATION_HEAT);
        evaporationRemainder += evaporated;
        int lost = (int) evaporationRemainder;
        evaporationRemainder -= lost;
        int landed = taken - lost;
        foot.kelvin = TankHeat.mix(foot.kelvin, foot.water, landed, out);
        foot.water += landed;
        foot.dirty = true;
        outletKelvin = out;
        sprayedIn += taken;
        evaporatedIn += evaporated;
        dirty = true;
    }

    public void sprayWarm(int amount, double warm) {
        if (isSpray() && level != null && amount > 0) {
            Outlet outlet = outlet(0);
            if (outlet != null) {
                rain(outlet.foot(), Math.min(amount, outlet.capacity()), warm);
            }
        }
    }

    public void drawDown(int level) {
        if (isBasin() && water > level) {
            water = level;
            dirty = true;
        }
    }

    @Override
    public void invalidate() {
        clearHeader();
        super.invalidate();
        if (site != null && level != null) {
            DraftSite.leave(site, level, worldPosition);
        }
        site = null;
    }

    private void followSteam() {
        site = DraftSite.resolve(site, level, worldPosition);
        site.tick(level);
        if (level.isClientSide) {
            CoolingPlumeParticle.keep(level, site);
            return;
        }
        DraftField field = site.field();
        if (field == null) {
            return;
        }
        double pull = field.choked() ? 0.0D : draftOf(field.rise());
        if (!measured || choked != field.choked() || Math.abs(pull - draft) > 1.0E-3D
                || Math.abs(field.rise() - rise) > 0.05D) {
            measured = true;
            choked = field.choked();
            draft = pull;
            rise = field.rise();
            upShare = field.upShare();
            dirty = true;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && isSpray()) {
            followSteam();
        }
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (isSpray()) {
            flow += (sprayedIn - flow) * 0.05D;
            evaporation += (evaporatedIn - evaporation) * 0.05D;
            pendingSpray += sprayedIn;
            sprayedIn = 0;
            evaporatedIn = 0.0D;
            if (fed && --scanCooldown <= 0) {
                fed = false;
                scanCooldown = CoolingTowerTuning.SCAN_INTERVAL;
                CondenserBlockEntity source = PipePressure.findOnRuns(server, worldPosition,
                        CondenserBlockEntity.class, CoolingTowerTuning.PIPE_SCAN_BUDGET);
                supplyKelvin = source != null && source.isFormed() ? source.getCoolantOutletTemperature()
                        : HeatTuning.AMBIENT_TEMPERATURE;
            }
            if (pendingSpray > 0 && server.getGameTime() % 3 == 0) {
                drizzle(server);
                pendingSpray = 0;
            }
            if (Math.abs(flow - sentFlow) > 0.5D || Math.abs(evaporation - sentEvaporation) > 0.02D
                    || (flow < 0.05D && sentFlow >= 0.05D)) {
                dirty = true;
            }
        } else {
            if (water > 0) {
                kelvin += (HeatTuning.AMBIENT_TEMPERATURE - kelvin) * CoolingTowerTuning.BASIN_LOSS;
            }
            level(Direction.EAST);
            level(Direction.SOUTH);
            boolean shown = getBlockState().getValue(CoolingTowerBasinBlock.FILLED);
            boolean show = shown ? water > 0 : water >= CoolingTowerTuning.BASIN_SHOWS_WATER;
            if (show != shown) {
                server.setBlock(worldPosition, getBlockState().setValue(CoolingTowerBasinBlock.FILLED, show),
                        Block.UPDATE_CLIENTS);
            }
        }
        if (dirty && server.getGameTime() % 10 == 0) {
            dirty = false;
            sentFlow = flow;
            sentEvaporation = evaporation;
            setChanged();
            sendData();
        }
    }

    private void level(Direction direction) {
        if (!(level.getBlockEntity(worldPosition.relative(direction)) instanceof CoolingTowerBlockEntity other)
                || !other.isBasin()) {
            return;
        }
        CoolingTowerBlockEntity from = water >= other.water ? this : other;
        CoolingTowerBlockEntity to = from == this ? other : this;
        int moved = (from.water - to.water) / 2;
        if (moved <= 0) {
            return;
        }
        to.kelvin = TankHeat.mix(to.kelvin, to.water, moved, from.kelvin);
        to.water += moved;
        from.water -= moved;
        to.dirty = true;
        from.dirty = true;
    }

    private void drizzle(ServerLevel server) {
        if (landing() <= 0) {
            return;
        }
        int drops = Math.min(4, 1 + pendingSpray / 75);
        int start = server.random.nextInt(4);
        for (int i = 0; i < drops; i++) {
            int jet = start + i;
            double x = (jet & 1) == 0 ? 6.5D : 9.5D;
            double z = (jet & 2) == 0 ? 6.5D : 9.5D;
            server.sendParticles(ParticleTypes.FALLING_WATER, worldPosition.getX() + x / 16.0D,
                    worldPosition.getY() - 0.0625D, worldPosition.getZ() + z / 16.0D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    public DraftSite getSite() {
        return site;
    }

    public int getWater() {
        return water;
    }

    public double getTemperature() {
        return kelvin;
    }

    public double getInletTemperature() {
        return inletKelvin;
    }

    public double getOutletTemperature() {
        return outletKelvin;
    }

    public double getFlow() {
        return flow;
    }

    public double getEvaporation() {
        return evaporation;
    }

    public double getDraft() {
        return draft;
    }

    public double getSteamRise() {
        return rise;
    }

    public boolean isDraftMeasured() {
        return measured;
    }

    public boolean isChoked() {
        return choked;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        StaGoggles.header(tooltip, "cooling_tower");
        CoolingTowerBlockEntity foot = isBasin() ? this : basinBelow();
        if (isSpray()) {
            int fall = fallBelow();
            if (foot == null) {
                StaGoggles.note(tooltip, ChatFormatting.RED, "cooling_tower_no_basin");
            } else if (fall == 0) {
                StaGoggles.note(tooltip, ChatFormatting.RED, "cooling_tower_no_fall");
            }
            StaGoggles.stat(tooltip, "cooling_tower_spray", ChatFormatting.AQUA, "cooling_tower_range",
                    StaGoggles.number(flow), StaGoggles.celsius(inletKelvin), StaGoggles.celsius(outletKelvin));
            if (!measured) {
                StaGoggles.note(tooltip, ChatFormatting.DARK_GRAY, "cooling_tower_measuring");
            } else if (choked) {
                StaGoggles.note(tooltip, ChatFormatting.RED, "cooling_tower_choked");
            } else {
                StaGoggles.stat(tooltip, "cooling_tower_draft", draft >= 0.8D ? ChatFormatting.GREEN
                        : draft >= CoolingTowerTuning.DRAFT_POOR ? ChatFormatting.GOLD : ChatFormatting.RED,
                        "cooling_tower_draft_value", StaGoggles.percent(draft));
                if (draft < CoolingTowerTuning.DRAFT_POOR) {
                    StaGoggles.note(tooltip, ChatFormatting.GRAY, "cooling_tower_spills");
                }
            }
        }
        if (foot != null) {
            StaGoggles.stat(tooltip, "cooling_tower_basin", ChatFormatting.BLUE, "amount_at",
                    StaGoggles.whole(foot.water), StaGoggles.whole(CoolingTowerTuning.BASIN_CAPACITY),
                    StaGoggles.celsius(foot.kelvin));
        }
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt(KEY_WATER, water);
        tag.putDouble(KEY_TEMPERATURE, kelvin);
        tag.putDouble(KEY_INLET, inletKelvin);
        tag.putDouble(KEY_OUTLET, outletKelvin);
        tag.putDouble(KEY_FLOW, flow);
        tag.putDouble(KEY_EVAPORATION, evaporation);
        if (!clientPacket && isSpray()) {
            tag.putDouble(KEY_EVAPORATION_REMAINDER, evaporationRemainder);
        }
        tag.putDouble(KEY_DRAFT, draft);
        tag.putDouble(KEY_RISE, rise);
        tag.putDouble(KEY_UP_SHARE, upShare);
        tag.putBoolean(KEY_CHOKED, choked);
        tag.putBoolean(KEY_MEASURED, measured);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        water = Math.max(0, tag.getInt(KEY_WATER));
        kelvin = tag.contains(KEY_TEMPERATURE) ? tag.getDouble(KEY_TEMPERATURE) : HeatTuning.AMBIENT_TEMPERATURE;
        inletKelvin = tag.contains(KEY_INLET) ? tag.getDouble(KEY_INLET) : HeatTuning.AMBIENT_TEMPERATURE;
        outletKelvin = tag.contains(KEY_OUTLET) ? tag.getDouble(KEY_OUTLET) : HeatTuning.AMBIENT_TEMPERATURE;
        flow = tag.getDouble(KEY_FLOW);
        evaporation = tag.getDouble(KEY_EVAPORATION);
        if (!clientPacket) {
            evaporationRemainder = tag.getDouble(KEY_EVAPORATION_REMAINDER);
        }
        draft = tag.contains(KEY_DRAFT) ? tag.getDouble(KEY_DRAFT) : CoolingTowerTuning.DRAFT_UNKNOWN;
        rise = tag.getDouble(KEY_RISE);
        upShare = tag.getDouble(KEY_UP_SHARE);
        choked = tag.getBoolean(KEY_CHOKED);
        measured = tag.getBoolean(KEY_MEASURED);
    }

    private class Spray implements IFluidHandler {

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return CoolingTowerTuning.SPRAY_RATE;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.getFluid().isSame(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return sprayWater(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    private class Basin implements IFluidHandler {

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return water <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, water);
        }

        @Override
        public int getTankCapacity(int tank) {
            return CoolingTowerTuning.BASIN_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.getFluid().isSame(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !resource.getFluid().isSame(Fluids.WATER)) {
                return 0;
            }
            int taken = Math.min(resource.getAmount(), CoolingTowerTuning.BASIN_CAPACITY - water);
            if (taken > 0 && action.execute()) {
                kelvin = TankHeat.mix(kelvin, water, taken, HeatTuning.AMBIENT_TEMPERATURE);
                water += taken;
                dirty = true;
            }
            return Math.max(0, taken);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return resource.getFluid().isSame(Fluids.WATER) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            int amount = Math.min(maxDrain, water);
            if (amount <= 0) {
                return FluidStack.EMPTY;
            }
            if (action.execute()) {
                water -= amount;
                dirty = true;
            }
            return new FluidStack(Fluids.WATER, amount);
        }
    }
}
