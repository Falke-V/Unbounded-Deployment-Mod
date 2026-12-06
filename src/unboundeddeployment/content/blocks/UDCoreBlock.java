package unboundeddeployment.content.blocks;

import arc.Core;
import arc.graphics.g2d.*;
import mindustry.game.Team;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock;
import unboundeddeployment.content.UDBlocks;
import arc.graphics.Color;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.ui.Bar;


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

    @Override
    public void setBars() {
        super.setBars();
        if (hasLiquids) {
            addBar("liquid", (UDCoreBuild entity) -> new Bar(
                () -> entity.liquids.currentAmount() > 0.01f ? entity.liquids.current().localizedName : Core.bundle.get("bar.liquid"),
                () -> entity.liquids.current().barColor(),
                () -> entity.liquids.currentAmount() / liquidCapacity
            ));
        }
    }


    public class UDCoreBuild extends CoreBuild {
        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return hasLiquids && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void display(Table table) {
            super.display(table);
            if (hasLiquids && liquids != null) {
                table.row();
                table.table(l -> {
                    l.left();
                    for (Liquid liquid : Vars.content.liquids()) {
                        if (liquids.get(liquid) > 0.01f) {
                            l.image(liquid.uiIcon).size(16f).padRight(4f);
                            l.label(() -> (int) liquids.get(liquid) + "").color(Color.lightGray).padRight(8f);
                        }
                    }
                }).left().padTop(4f);
            }
        }
    }
}
