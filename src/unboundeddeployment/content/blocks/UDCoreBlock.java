package unboundeddeployment.content.blocks;

import arc.graphics.g2d.TextureRegion;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock;
import mindustry.world.modules.LiquidModule;
import unboundeddeployment.content.UDBlocks;

public class UDCoreBlock extends CoreBlock {
    public int schematicLimit = 32;
    private static final LiquidModule emptyLiquids = new LiquidModule();

    public UDCoreBlock(String name) {
        super(name);
        this.hasColor = true;
    }

    /** Находит первое жидкостное ядро команды (независимо от наличия обычных ядер или coreCentrum). */
    public static UDCoreBuild findMainLiquidCore(Team team) {
        if (team == null) return null;
        for (CoreBuild core : team.cores()) {
            if (core instanceof UDCoreBuild ud && ud.block.hasLiquids) {
                return ud;
            }
        }
        return null;
    }

    @Override
    public boolean canPlaceOn(Tile tile, Team team, int rotation) {
        if (tile.build != null) {
            if (tile.build.block == mindustry.content.Blocks.coreNucleus || tile.build.block == UDBlocks.coreCentrum) {
                return true;
            }
        }
        return super.canPlaceOn(tile, team, rotation);
    }

    @Override
    protected TextureRegion[] icons() {
        if (teamRegion != null && teamRegion.found() && teamRegions != null && teamRegions.length > 0) {
            return new TextureRegion[]{ region, teamRegions[Team.sharded.id] };
        }
        return new TextureRegion[]{ region };
    }

    @Override
    public void init() {
        boolean keepLiquids = hasLiquids;
        float cap = liquidCapacity;
        super.init();
        if (keepLiquids) {
            hasLiquids = true;
            liquidCapacity = cap;
        }
    }

    @Override
    public void setBars() {
        super.setBars();
        removeBar("liquid");
    }

    public class UDCoreBuild extends CoreBuild {
        private LiquidModule ownedLiquids;

        private LiquidModule resolveMainLiquids() {
            if (!hasLiquids) return null;
            UDCoreBuild mainUD = findMainLiquidCore(team);
            if (mainUD != null && mainUD != this) {
                if (mainUD.ownedLiquids == null) {
                    mainUD.ownedLiquids = new LiquidModule();
                }
                return mainUD.ownedLiquids;
            }
            if (ownedLiquids == null) {
                ownedLiquids = new LiquidModule();
            }
            return ownedLiquids;
        }

        public void syncLiquidsReference() {
            if (!hasLiquids) return;
            LiquidModule target = resolveMainLiquids();
            if (target != null && this.liquids != target) {
                this.liquids = target;
            }
        }

        @Override
        public Building create(Block block, Team team) {
            super.create(block, team);
            if (hasLiquids) {
                ownedLiquids = new LiquidModule();
                this.liquids = ownedLiquids;
            }
            return this;
        }

        @Override
        public void placed() {
            super.placed();
            syncLiquidsReference();
        }

        @Override
        public void updateTile() {
            syncLiquidsReference();
            super.updateTile();
        }

        @Override
        public void onRemoved() {
            UDCoreBuild nextUD = null;
            for (CoreBuild core : team.cores()) {
                if (core != this && core instanceof UDCoreBuild ud && ud.block.hasLiquids) {
                    nextUD = ud;
                    break;
                }
            }
            if (nextUD != null && this.liquids != null) {
                nextUD.ownedLiquids = this.liquids;
                nextUD.liquids = this.liquids;
            }

            super.onRemoved();

            if (nextUD != null && nextUD.liquids != null) {
                float newCap = nextUD.getTotalLiquidCapacity();
                nextUD.liquids.each((liq, amt) -> {
                    if (amt > newCap) {
                        nextUD.liquids.set(liq, newCap);
                    }
                });
            }
        }

        public float getTotalLiquidCapacity() {
            float total = 0f;
            for (CoreBuild core : team.cores()) {
                if (core.block.hasLiquids) {
                    total += core.block.liquidCapacity;
                }
            }
            return total;
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            syncLiquidsReference();
            return hasLiquids && liquids != null && liquids.get(liquid) < getTotalLiquidCapacity();
        }

        @Override
        public void handleLiquid(Building source, Liquid liquid, float amount) {
            syncLiquidsReference();
            if (liquids != null) {
                liquids.add(liquid, amount);
            }
        }

        @Override
        public void write(Writes write) {
            syncLiquidsReference();
            UDCoreBuild mainUD = findMainLiquidCore(team);
            if (hasLiquids && mainUD != null && mainUD != this) {
                LiquidModule prev = this.liquids;
                emptyLiquids.clear();
                this.liquids = emptyLiquids;
                super.write(write);
                this.liquids = prev;
            } else {
                super.write(write);
            }
        }

        @Override
        public void read(Reads read, byte revision) {
            if (hasLiquids) {
                if (ownedLiquids == null) ownedLiquids = new LiquidModule();
                this.liquids = ownedLiquids;
            }
            super.read(read, revision);
            syncLiquidsReference();
        }
    }
}
