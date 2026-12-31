package net.multyfora.sta.pipe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.multyfora.sta.SplittheAtom;
import net.multyfora.sta.condenser.CondenserBlockEntity;
import net.multyfora.sta.heat.SteamSink;
import net.multyfora.sta.tank.ReinforcedTankBlockEntity;
import net.multyfora.sta.turbine.TurbinePortBlock;
import net.multyfora.sta.turbine.TurbinePortBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = SplittheAtom.MODID)
public final class SteamNetwork {

    private static final int DISCOVERY_PER_TICK = 512;
    private static final Map<ServerLevel, Cache> LEVELS = new IdentityHashMap<>();
    private static final Direction[] SIDES = Direction.values();

    private final ArrayDeque<Node> frontier = new ArrayDeque<>();
    private final LongOpenHashSet members = new LongOpenHashSet();
    private final LongOpenHashSet chunks = new LongOpenHashSet();
    private boolean valid = true;

    private static final class Cache {
        final Long2ObjectOpenHashMap<Node> nodes = new Long2ObjectOpenHashMap<>();
        final Long2ObjectOpenHashMap<Set<SteamNetwork>> chunks = new Long2ObjectOpenHashMap<>();
        SteamNetwork building;
        int remaining = DISCOVERY_PER_TICK;

        void advance(ServerLevel level) {
            while (building != null && remaining > 0) {
                remaining--;
                SteamNetwork network = building;
                network.expand(level, this, network.frontier.removeFirst());
                if (network.frontier.isEmpty()) {
                    building = null;
                }
            }
        }

        @Nullable
        Node get(ServerLevel level, BlockPos pos) {
            Node node = nodes.get(pos.asLong());
            if (node == null && building == null && remaining > 0 && PipePressure.carriesFluid(level, pos)) {
                building = new SteamNetwork();
                node = building.add(this, pos.immutable());
                advance(level);
            }
            return node == null || !node.network.valid || !node.network.frontier.isEmpty() ? null : node;
        }
    }

    private static final class Node {
        final SteamNetwork network;
        final BlockPos pos;
        final List<Edge> edges = new ArrayList<>(2);
        Direction pump;
        boolean weak;
        Route inward;
        Route outward;
        Pressure pressure;

        Node(SteamNetwork network, BlockPos pos) {
            this.network = network;
            this.pos = pos;
        }

        boolean opens(Direction side) {
            for (Edge edge : edges) {
                if (edge.side == side) {
                    return true;
                }
            }
            return false;
        }

        boolean passes(Direction travel) {
            return pump == null || pump == travel;
        }
    }

    private record Edge(Direction side, Node next, boolean vent) {
    }

    private record Terminal(BlockPos pos, Direction face) {
    }

    private record Drive(BlockPos pump, Drive previous) {
        double speed(ServerLevel level) {
            double speed = 0;
            for (Drive d = this; d != null; d = d.previous) {
                if (level.getBlockEntity(d.pump) instanceof KineticBlockEntity be) {
                    speed = Math.max(speed, Math.abs(be.getSpeed()));
                }
            }
            return speed;
        }
    }

    private record Vent(BlockPos pos, Direction side, Drive drive) {
    }

    private record Step(Node node, Drive drive) {
    }

    public static final class Route {
        private final SteamNetwork network;
        private final List<Terminal> terminals = new ArrayList<>();
        private final List<Vent> vents = new ArrayList<>();
        private final List<BlockPos> weak = new ArrayList<>();

        private Route(SteamNetwork network) {
            this.network = network;
        }

        public boolean valid() {
            return network == null || network.valid;
        }

        @Nullable
        public ReinforcedTankBlockEntity vessel(Level level) {
            for (Terminal end : terminals) {
                if (level.getBlockEntity(end.pos) instanceof ReinforcedTankBlockEntity tank
                        && level.isLoaded(tank.getController())) {
                    return tank.vessel();
                }
            }
            return null;
        }

        @Nullable
        public SteamSink sink(Level level) {
            for (Terminal end : terminals) {
                var target = level.getBlockEntity(end.pos);
                if (target instanceof ReinforcedTankBlockEntity tank && level.isLoaded(tank.getController())) {
                    return tank.vessel();
                }
                if (target instanceof CondenserBlockEntity condenser && !condenser.isWaterboxFace(end.face)
                        && condenser.getShape() != null && level.isLoaded(condenser.getShape().min())) {
                    SteamSink sink = condenser.controller();
                    if (sink != null) {
                        return sink;
                    }
                }
            }
            return null;
        }

        @Nullable
        public TurbinePortBlockEntity turbine(Level level, BlockPos controller, TurbinePortBlock.Role role) {
            for (Terminal end : terminals) {
                if (level.getBlockEntity(end.pos) instanceof TurbinePortBlockEntity port && port.role() == role
                        && port.controllerPos() != null && !controller.equals(port.controllerPos())) {
                    return port;
                }
            }
            return null;
        }

        public void vent(ServerLevel level, List<SteamVents.Mouth> mouths) {
            for (Vent vent : vents) {
                double speed = vent.drive == null ? 0 : vent.drive.speed(level);
                SteamVents.add(mouths, new SteamVents.Mouth(vent.pos, vent.side, speed, true));
            }
        }
    }

    private static final class Pressure {
        final List<BlockPos> tanks = new ArrayList<>();
        long sampled = Long.MIN_VALUE;
        PipePressure.Reading reading = PipePressure.Reading.NONE;

        PipePressure.Reading read(ServerLevel level) {
            long now = level.getGameTime();
            if (now == sampled) {
                return reading;
            }
            sampled = now;
            double pressure = -1;
            double temperature = -1;
            for (BlockPos pos : tanks) {
                if (level.getBlockEntity(pos) instanceof ReinforcedTankBlockEntity tank
                        && level.isLoaded(tank.getController())) {
                    pressure = Math.max(pressure, tank.getPressure());
                    temperature = Math.max(temperature, tank.getTemperature());
                }
            }
            reading = pressure < 0 ? PipePressure.Reading.NONE : new PipePressure.Reading(pressure, temperature, true);
            return reading;
        }
    }

    private SteamNetwork() {
    }

    private void watch(Cache cache, BlockPos pos) {
        long chunk = ChunkPos.asLong(pos);
        if (chunks.add(chunk)) {
            cache.chunks.computeIfAbsent(chunk, key -> new HashSet<>()).add(this);
        }
    }

    private Node add(Cache cache, BlockPos pos) {
        Node node = new Node(this, pos);
        cache.nodes.put(pos.asLong(), node);
        members.add(pos.asLong());
        watch(cache, pos);
        frontier.addLast(node);
        return node;
    }

    private void expand(ServerLevel level, Cache cache, Node node) {
        BlockPos pos = node.pos;
        BlockState state = level.getBlockState(pos);
        if (PipePressure.isClosedValve(state) || !PipePressure.admitsSteam(level, pos)) {
            return;
        }
        if (PipePressure.isPump(state)) {
            node.pump = state.getValue(BlockStateProperties.FACING);
        }
        node.weak = PipePressure.isPipe(state) && !PipePressure.isReinforced(state);
        List<Direction> sides = PipePressure.connections(level, pos);
        if (sides == null) {
            return;
        }
        for (Direction side : SIDES) {
            BlockPos other = pos.relative(side);
            watch(cache, other);
            if (!sides.contains(side) || !level.isLoaded(other) || !PipePressure.joins(level, pos, side)) {
                continue;
            }
            if (PipePressure.carriesFluid(level, other)) {
                if (!PipePressure.admitsSteam(level, other)) {
                    continue;
                }
                Node next = cache.nodes.get(other.asLong());
                if (next != null && next.network != this) {
                    next.network.invalidate(cache);
                    next = null;
                }
                if (next == null) {
                    next = add(cache, other);
                }
                node.edges.add(new Edge(side, next, false));
            } else {
                var target = level.getBlockEntity(other);
                boolean endpoint = target instanceof ReinforcedTankBlockEntity || target instanceof CondenserBlockEntity
                        || target instanceof TurbinePortBlockEntity;
                if (endpoint || FluidPropagator.isOpenEnd(level, pos, side)) {
                    node.edges.add(new Edge(side, null, !endpoint));
                }
            }
        }
    }

    @Nullable
    private static Node lookup(ServerLevel level, BlockPos start) {
        return LEVELS.computeIfAbsent(level, key -> new Cache()).get(level, start);
    }

    @Nullable
    public static Route port(Level level, BlockPos port, Direction opening, boolean inward) {
        BlockPos first = port.relative(opening);
        if (level instanceof ServerLevel server && PipePressure.carriesFluid(level, first)) {
            return route(server, first, opening, inward);
        }
        Route direct = new Route(null);
        if (level.isLoaded(first) && PipePressure.joins(level, port, opening)) {
            direct.terminals.add(new Terminal(first, opening.getOpposite()));
        }
        return direct;
    }

    @Nullable
    static Route route(ServerLevel level, BlockPos start, Direction entry, boolean inward) {
        Node node = lookup(level, start);
        if (node == null) {
            return null;
        }
        if (!node.passes(inward ? entry.getOpposite() : entry) || !node.opens(entry.getOpposite())) {
            return new Route(node.network);
        }
        if (inward) {
            if (node.inward == null) {
                node.inward = trace(node, true);
            }
            return node.inward;
        }
        if (node.outward == null) {
            node.outward = trace(node, false);
        }
        return node.outward;
    }

    private static Route trace(Node start, boolean inward) {
        Route route = new Route(start.network);
        Set<Node> visited = new HashSet<>();
        ArrayDeque<Step> queue = new ArrayDeque<>();
        queue.add(new Step(start, null));
        visited.add(start);
        while (!queue.isEmpty()) {
            Step step = queue.removeFirst();
            Node node = step.node;
            Drive drive = node.pump == null ? step.drive : new Drive(node.pos, step.drive);
            if (!inward && node.weak) {
                route.weak.add(node.pos);
            }
            for (Edge edge : node.edges) {
                Direction travel = inward ? edge.side.getOpposite() : edge.side;
                if (!node.passes(travel)) {
                    continue;
                }
                if (edge.next != null) {
                    if (edge.next.passes(travel) && visited.add(edge.next)) {
                        queue.addLast(new Step(edge.next, drive));
                    }
                } else if (edge.vent) {
                    route.vents.add(new Vent(node.pos, edge.side, drive));
                } else {
                    route.terminals.add(new Terminal(node.pos.relative(edge.side), edge.side.getOpposite()));
                }
            }
        }
        return route;
    }

    @Nullable
    static PipePressure.Reading pressure(ServerLevel level, BlockPos start) {
        Node node = lookup(level, start);
        if (node == null) {
            return null;
        }
        if (node.pressure == null) {
            Pressure pressure = new Pressure();
            Set<Node> visited = new HashSet<>();
            ArrayDeque<Node> segment = new ArrayDeque<>();
            ArrayDeque<Node> upstream = new ArrayDeque<>();
            segment.add(node);
            visited.add(node);
            while (!segment.isEmpty() || !upstream.isEmpty()) {
                boolean local = !segment.isEmpty();
                Node current = (local ? segment : upstream).removeFirst();
                if (local) {
                    current.pressure = pressure;
                }
                for (Edge edge : current.edges) {
                    Direction travel = edge.side.getOpposite();
                    if (!current.passes(travel)) {
                        continue;
                    }
                    if (edge.next == null) {
                        BlockPos pos = current.pos.relative(edge.side);
                        if (level.getBlockEntity(pos) instanceof ReinforcedTankBlockEntity) {
                            pressure.tanks.add(pos);
                        }
                    } else if (edge.next.passes(travel) && visited.add(edge.next)) {
                        (local && edge.next.pump == null ? segment : upstream).addLast(edge.next);
                    }
                }
            }
        }
        return node.pressure.read(level);
    }

    public static void burst(ServerLevel level, BlockPos start, Direction entry) {
        Route route = route(level, start, entry, false);
        if (route != null && !route.weak.isEmpty()) {
            PipePressure.destroyWeak(level, route.weak);
        }
    }

    private void invalidate(Cache cache) {
        if (cache.building == this) {
            cache.building = null;
        }
        valid = false;
        for (long pos : members) {
            cache.nodes.remove(pos);
        }
        for (long chunk : chunks) {
            Set<SteamNetwork> networks = cache.chunks.get(chunk);
            networks.remove(this);
            if (networks.isEmpty()) {
                cache.chunks.remove(chunk);
            }
        }
    }

    public static void changed(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !server.getServer().isSameThread()) {
            return;
        }
        PipePressure.forgetConnections(level, pos);
        Cache cache = LEVELS.get(server);
        if (cache == null || !cache.chunks.containsKey(ChunkPos.asLong(pos))) {
            return;
        }
        long key = pos.asLong();
        invalidateAt(cache, key);
        for (Direction side : SIDES) {
            invalidateAt(cache, BlockPos.offset(key, side));
        }
    }

    private static void invalidateAt(Cache cache, long pos) {
        Node node = cache.nodes.get(pos);
        if (node != null) {
            node.network.invalidate(cache);
        }
    }

    @SubscribeEvent
    public static void chunkLoaded(ChunkEvent.Load event) {
        chunkChanged(event);
    }

    @SubscribeEvent
    public static void chunkUnloaded(ChunkEvent.Unload event) {
        chunkChanged(event);
    }

    private static void chunkChanged(ChunkEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.getServer().isSameThread()) {
            Cache cache = LEVELS.get(level);
            if (cache != null) {
                PipePressure.forgetChunkConnections(level);
                Set<SteamNetwork> networks = cache.chunks.get(event.getChunk().getPos().toLong());
                if (networks != null) {
                    List.copyOf(networks).forEach(network -> network.invalidate(cache));
                }
            }
        }
    }

    @SubscribeEvent
    public static void beforeTick(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Cache cache = LEVELS.get(level);
            if (cache != null) {
                cache.remaining = DISCOVERY_PER_TICK;
                cache.advance(level);
            }
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LEVELS.remove(level);
        }
    }
}
