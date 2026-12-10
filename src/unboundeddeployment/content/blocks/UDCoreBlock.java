package unboundeddeployment.content.blocks;

import arc.Events;
import arc.graphics.g2d.*;
import arc.struct.ObjectMap;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.game.EventType.WorldLoadEvent;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock;
import mindustry.world.modules.LiquidModule;
import unboundeddeployment.content.UDBlocks;

public class UDCoreBlock extends CoreBlock {
    public int schematicLimit = 32;

    // Общий пул жидкостей для каждой команды
    private static final ObjectMap<Team, LiquidModule> teamLiquids = new ObjectMap<>();
    private static boolean listenerRegistered = false;

    public static LiquidModule getTeamLiquids(Team team) {
        return teamLiquids.get(team, LiquidModule::new);
    }

    public static void clearTeamLiquids() {
        teamLiquids.clear();
    }

    public UDCoreBlock(String name) {
        super(name);
        this.hasColor = true;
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

        if (!listenerRegistered) {
            listenerRegistered = true;
            Events.on(WorldLoadEvent.class, e -> clearTeamLiquids());
        }
    }

    @Override
    public void setBars() {
        super.setBars();
        removeBar("liquid");
    }

    public class UDCoreBuild extends CoreBuild {

        @Override
        public Building create(mindustry.world.Block block, Team team) {
            super.create(block, team);
            if (hasLiquids) {
                this.liquids = getTeamLiquids(team);
            }
            return this;
        }

        @Override
        public void changeTeam(Team next) {
            super.changeTeam(next);
            if (hasLiquids) {
                this.liquids = getTeamLiquids(next);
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
            return hasLiquids && liquids != null && liquids.get(liquid) < getTotalLiquidCapacity();
        }

        @Override
        public void handleLiquid(Building source, Liquid liquid, float amount) {
            if (liquids != null) {
                liquids.add(liquid, amount);
            }
        }

        @Override
        public void write(Writes write) {
            // Записываем жидкости только один раз — для главного ядра команды
            boolean isMainCore = hasLiquids && liquids != null && team.core() == this;
            write.bool(isMainCore);
            if (isMainCore) {
                liquids.write(write);
            }
            // Временно обнуляем локальную ссылку, чтобы super.write() не дублировал запись
            LiquidModule prev = this.liquids;
            this.liquids = null;
            super.write(write);
            this.liquids = prev;
        }

        @Override
        public void read(Reads read, byte revision) {
            boolean hasSharedData = read.bool();
            if (hasSharedData) {
                LiquidModule shared = getTeamLiquids(team);
                shared.read(read);
            }
            LiquidModule prev = this.liquids;
            this.liquids = null;
            super.read(read, revision);
            if (hasLiquids) {
                this.liquids = getTeamLiquids(team);
            } else {
                this.liquids = prev;
            }
        }
    }
}
