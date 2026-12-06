package unboundeddeployment.content.blocks;

import arc.Core;
import arc.graphics.g2d.*;
import mindustry.game.Team;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock;
import unboundeddeployment.content.UDBlocks;
import mindustry.gen.Building;
import mindustry.type.Liquid;

// class for cores with custom deployment schematic size limit
public class UDCoreBlock extends CoreBlock {
    public int schematicLimit = 32;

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

    


        public class UDCoreBuild extends CoreBuild {
        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return hasLiquids && liquids.get(liquid) < liquidCapacity;
        }
    }
}
