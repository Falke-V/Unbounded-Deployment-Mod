package unboundeddeployment.content.blocks;

import arc.Core;
import arc.graphics.g2d.*;
import mindustry.game.Team;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock;
import unboundeddeployment.content.UDBlocks;
import arc.scene.Element;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.core.UI;
import mindustry.ui.Styles;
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
        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return hasLiquids && liquids != null && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void handleLiquid(Building source, Liquid liquid, float amount) {
            if (liquids != null) {
                liquids.add(liquid, amount);
            }
        }

                @Override
        public void display(Table table) {
            super.display(table);
            if (!hasLiquids || liquids == null) return;

            // Находим таблицу с предметами внутри всплывающего окна
            Table itemsTable = null;
            for (Element child : table.getChildren()) {
                if (child instanceof Table) {
                    itemsTable = (Table) child;
                }
            }

            Table liquidsCol = new Table();
            for (Liquid liquid : Vars.content.liquids()) {
                liquidsCol.stack(
                    new Table(o -> {
                        o.left();
                        o.add(new arc.scene.ui.Image(liquid.uiIcon)).size(32f).scaling(arc.util.Scaling.fit);
                    }),
                    new Table(t -> {
                        t.left().bottom();
                        t.add(new arc.scene.ui.Label(() -> UI.formatAmount((long) liquids.get(liquid))))
                         .style(Styles.outlineLabel)
                         .fontScale(0.85f);
                        t.pack();
                    })
                ).padRight(3f).padBottom(3f).visible(() -> liquids.get(liquid) > 0.01f);
                liquidsCol.row();
            }

            if (itemsTable != null) {
                // Оборачиваем таблицу предметов и столбец жидкостей в один общий контейнер внутри ячейки
                arc.scene.ui.layout.Cell<?> cell = table.getCell(itemsTable);
                if (cell != null) {
                    Table wrapper = new Table();
                    wrapper.add(itemsTable).top().left();
                    wrapper.add(liquidsCol).top().left().padLeft(3f);
                    cell.setElement(wrapper);
                }
            } else {
                table.row();
                table.add(liquidsCol).left();
            }
        }

    }
}
