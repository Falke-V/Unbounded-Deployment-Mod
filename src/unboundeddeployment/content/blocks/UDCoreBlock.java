package unboundeddeployment.content.blocks;

import arc.graphics.g2d.TextureRegion;
import arc.struct.ObjectMap;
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

    private static final ObjectMap<Team, LiquidModule> teamLiquids = new ObjectMap<>();
    private static final LiquidModule emptyLiquids = new LiquidModule();
    private static final LiquidModule tempReadLiquids = new LiquidModule();

    public UDCoreBlock(String name) {
        super(name);
        this.hasColor = true;
    }

    /** Возвращает единый командный модуль жидкостей. */
    public static LiquidModule getTeamLiquids(Team team) {
        if (team == null) return null;
        return teamLiquids.get(team, LiquidModule::new);
    }

    /** Очищает кэш командных жидкостей при смене/выгрузке мира. */
    public static void clearTeamLiquids() {
        teamLiquids.clear();
    }

    /** Находит первое жидкостное ядро команды. */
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

        public void syncLiquidsReference() {
            if (!hasLiquids || team == null) return;
            LiquidModule shared = getTeamLiquids(team);
            if (shared != null && this.liquids != shared) {
                this.liquids = shared;
            }
        }

        @Override
        public Building create(Block block, Team team) {
            super.create(block, team);
            syncLiquidsReference();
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
            Team oldTeam = this.team;
            super.onRemoved();

            if (!hasLiquids || oldTeam == null) return;

            LiquidModule shared = getTeamLiquids(oldTeam);
            if (shared == null) return;

            float newCap = 0f;
            for (CoreBuild core : oldTeam.cores()) {
                if (core != this && core.block.hasLiquids) {
                    newCap += core.block.liquidCapacity;
                }
            }

            if (newCap <= 0f) {
                shared.clear();
            } else {
                final float capLimit = newCap;
                shared.each((liq, amt) -> {
                    if (amt > capLimit) {
                        shared.set(liq, capLimit);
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
            // Пишем жидкости только в одно ядро команды, в остальные — пустой модуль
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
                tempReadLiquids.clear();
                this.liquids = tempReadLiquids;
                super.read(read, revision);

                LiquidModule shared = getTeamLiquids(team);
                // Копируем данные только если в этом ядре были сохранены жидкости (защита от перезаписи пустым ядром)
                if (shared != null && tempReadLiquids.currentAmount() > 0.0001f) {
                    shared.clear();
                    tempReadLiquids.each(shared::set);
                }
                this.liquids = shared;
            } else {
                super.read(read, revision);
            }
        }
    }
}
