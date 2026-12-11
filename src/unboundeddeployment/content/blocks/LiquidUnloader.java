package unboundeddeployment.content.blocks;

import arc.Core;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import arc.util.pooling.*;
import arc.util.pooling.Pool.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.*;
import mindustry.world.blocks.storage.CoreBlock.*;
import mindustry.world.blocks.storage.StorageBlock.*;
import mindustry.world.meta.*;

import java.util.*;

import static mindustry.Vars.*;

public class LiquidUnloader extends Block {
    public TextureRegion centerRegion;

    // Количество жидкости за тик (10f = 600 ед./сек, как импульсный трубопровод)
    public float speed = 10f;
    public boolean allowCoreUnload = true;

    static Liquid[] allLiquids;

    public LiquidUnloader(String name) {
        super(name);
        update = true;
        solid = true;
        health = 70;
        hasLiquids = true;
        outputsLiquid = true;
        configurable = true;
        saveConfig = true;
        liquidCapacity = 20f;
        noUpdateDisabled = true;
        clearOnDoubleTap = true;
        unloadable = false;
        group = BlockGroup.liquids;

        config(Liquid.class, (LiquidUnloaderBuild tile, Liquid liquid) -> tile.sortLiquid = liquid);
        configClear((LiquidUnloaderBuild tile) -> tile.sortLiquid = null);
    }

    @Override
    public void load() {
        super.load();
        centerRegion = Core.atlas.find(name + "-center");
    }

    @Override
    public void init() {
        super.init();
        allLiquids = content.liquids().toArray(Liquid.class);
    }

    @Override
    public void setStats() {
        super.setStats();
        stats.add(Stat.speed, speed * 60f, StatUnit.liquidSecond);
    }

    @Override
    public void drawPlanConfig(BuildPlan plan, Eachable<BuildPlan> list) {
        drawPlanConfigCenter(plan, plan.config, name + "-center");
    }

    @Override
    public void setBars() {
        super.setBars();
        removeBar("liquid");
    }

    public static class ContainerStat implements Poolable {
        Building building;
        float loadFactor;
        boolean canLoad;
        boolean canUnload;
        boolean notStorage;
        int lastUsed;

        @Override
        public void reset() {
            building = null;
        }
    }

    public class LiquidUnloaderBuild extends Building {
        public int rotations = 0;
        public Liquid sortLiquid = null;
        public ContainerStat dumpingFrom, dumpingTo;
        public final Seq<ContainerStat> possibleBlocks = new Seq<>(ContainerStat.class);

        protected final Comparator<ContainerStat> comparator = (x, y) -> {
            int unloadCore = Boolean.compare(!x.notStorage, !y.notStorage);
            if (unloadCore != 0) return unloadCore;
            int unloadPriority = Boolean.compare(x.canUnload && !x.canLoad, y.canUnload && !y.canLoad);
            if (unloadPriority != 0) return unloadPriority;
            int loadPriority = Boolean.compare(x.canUnload || !x.canLoad, y.canUnload || !y.canLoad);
            if (loadPriority != 0) return loadPriority;
            int loadFactor = Float.compare(x.loadFactor, y.loadFactor);
            if (loadFactor != 0) return loadFactor;
            return Integer.compare(y.lastUsed, x.lastUsed);
        };

        private float getMaxCapacity(Building b) {
            if (b instanceof UDCoreBlock.UDCoreBuild udCore) {
                return udCore.getTotalLiquidCapacity();
            }
            return b.block.liquidCapacity;
        }


        private boolean isPossibleLiquid(Liquid liquid) {
            boolean hasProvider = false,
            hasReceiver = false,
            isDistinct = false;

            var pbi = possibleBlocks.items;
            for (int i = 0, l = possibleBlocks.size; i < l; i++) {
                var pb = pbi[i];
                var other = pb.building;

                pb.canLoad = pb.notStorage && other.acceptLiquid(this, liquid) && other.liquids != null && other.liquids.get(liquid) < other.block.liquidCapacity - 0.01f;
                pb.canUnload = other.liquids != null && other.liquids.get(liquid) > 0.01f;

                isDistinct |= (hasProvider && pb.canLoad) || (hasReceiver && pb.canUnload);
                hasProvider |= pb.canUnload;
                hasReceiver |= pb.canLoad;
            }
            return isDistinct;
        }

        @Override
        public void onProximityUpdate() {
            super.onProximityUpdate();
            Pools.freeAll(possibleBlocks, true);
            possibleBlocks.clear();

            if (allLiquids.length != content.liquids().size) allLiquids = content.liquids().toArray(Liquid.class);

            for (int i = 0; i < proximity.size; i++) {
                var other = proximity.get(i);
                if (!other.interactable(team) || !other.block.hasLiquids || other.liquids == null) continue;
                if (other instanceof LiquidUnloaderBuild) continue;

                boolean canLoad = !(other instanceof CoreBuild || other instanceof StorageBuild);
                boolean canUnload = allowCoreUnload || canLoad || (other instanceof StorageBuild b && b.linkedCore == null);

                if (canLoad || canUnload) {
                    var pb = Pools.obtain(ContainerStat.class, ContainerStat::new);
                    pb.building = other;
                    pb.notStorage = canLoad;
                    possibleBlocks.add(pb);
                }
            }
        }

        @Override
        public void updateTile() {
            if (possibleBlocks.size < 2) return;
            Liquid liquid = null;

            if (sortLiquid != null) {
                if (isPossibleLiquid(sortLiquid)) liquid = sortLiquid;
            } else {
                for (int i = 0, l = allLiquids.length; i < l; i++) {
                    int id = (rotations + i + 1) % l;
                    var possibleLiquid = allLiquids[id];

                    if (isPossibleLiquid(possibleLiquid)) {
                        liquid = possibleLiquid;
                        break;
                    }
                }
            }

            if (liquid != null) {
                rotations = liquid.id;
                var pbi = possibleBlocks.items;
                int pbs = possibleBlocks.size;

                for (int i = 0; i < pbs; i++) {
                    var pb = pbi[i];
                    var other = pb.building;
                    float maxAccepted = other.block.liquidCapacity;
                    pb.loadFactor = maxAccepted <= 0 || other.liquids == null ? 0f : other.liquids.get(liquid) / maxAccepted;
                    pb.lastUsed = (pb.lastUsed + 1) % Integer.MAX_VALUE;
                }

                possibleBlocks.sort(comparator);
                unloadLiquid(liquid);
            }
        }

        public void unloadLiquid(Liquid liquid) {
            if (liquid == null) return;

            var pbi = possibleBlocks.items;
            int pbs = possibleBlocks.size;

            dumpingTo = null;
            dumpingFrom = null;

            for (int i = 0; i < pbs; i++) {
                var pb = pbi[i];
                if (pb.canLoad && pb.building.acceptLiquid(this, liquid)) {
                    dumpingTo = pb;
                    break;
                }
            }

            for (int i = pbs - 1; i >= 0; i--) {
                var pb = pbi[i];
                if (pb.canUnload && pb.building.liquids != null && pb.building.liquids.get(liquid) > 0.01f) {
                    dumpingFrom = pb;
                    break;
                }
            }

            if (dumpingFrom == null || dumpingTo == null) return;

            var from = dumpingFrom.building;
            var to = dumpingTo.building;

            float fromMax = from.block.liquidCapacity;
            float toMax = to.block.liquidCapacity;
            dumpingFrom.loadFactor = fromMax <= 0 ? 0f : from.liquids.get(liquid) / fromMax;
            dumpingTo.loadFactor = toMax <= 0 ? 0f : to.liquids.get(liquid) / toMax;

            if (dumpingFrom.loadFactor != dumpingTo.loadFactor || !dumpingFrom.canLoad) {
                float available = from.liquids.get(liquid);
                float space = toMax - to.liquids.get(liquid);
                float move = Math.min(Math.min(available, space), speed * edelta());

                if (move > 0.001f) {
                    from.liquids.remove(liquid, move);
                    to.handleLiquid(this, liquid, move);
                    dumpingTo.lastUsed = dumpingFrom.lastUsed = 0;
                }
            }
        }

        @Override
        public void draw() {
            super.draw();
            Draw.color(sortLiquid == null ? Color.clear : sortLiquid.color);
            Draw.rect(centerRegion, x, y);
            Draw.color();
        }

        @Override
        public void drawSelect() {
            super.drawSelect();
            drawItemSelection(sortLiquid);
        }

        @Override
        public void buildConfiguration(Table table) {
            ItemSelection.buildTable(LiquidUnloader.this, table, content.liquids(), () -> sortLiquid, this::configure, selectionRows, selectionColumns);
        }

        @Override
        public Liquid config() {
            return sortLiquid;
        }

        @Override
        public byte version() {
            return 1;
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.s(sortLiquid == null ? -1 : sortLiquid.id);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            short id = read.s();
            sortLiquid = id == -1 ? null : content.liquid(id);
        }
    }
}
