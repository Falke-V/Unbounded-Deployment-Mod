package unboundeddeployment.ui;

import arc.scene.ui.layout.Table;
import arc.struct.ObjectSet;
import mindustry.Vars;
import mindustry.core.UI;
import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.ui.CoreItemsDisplay;
import mindustry.ui.Styles;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

import static mindustry.Vars.*;

public class UDCoreItemsDisplay extends CoreItemsDisplay {
    private final ObjectSet<Item> usedItems = new ObjectSet<>();
    private final ObjectSet<Liquid> usedLiquids = new ObjectSet<>();
    private CoreBuild core;

    public UDCoreItemsDisplay() {
        super();
        rebuild();
    }

    @Override
    public void resetUsed() {
        super.resetUsed();
        usedItems.clear();
        usedLiquids.clear();
        background(null);
    }

    void rebuild() {
        clear();
        if (usedItems.size > 0 || usedLiquids.size > 0) {
            background(Styles.black6);
            margin(4);
        }

        update(() -> {
            core = Vars.player.team().core();

            boolean itemsChanged = content.items().contains(item -> core != null && core.items.get(item) > 0 && usedItems.add(item));
            boolean liquidsChanged = false;

            if (core != null && core.block.hasLiquids && core.liquids != null) {
                liquidsChanged = content.liquids().contains(liq -> core.liquids.get(liq) > 0.01f && usedLiquids.add(liq));
            } else if (usedLiquids.size > 0) {
                usedLiquids.clear();
                liquidsChanged = true;
            }

            if (itemsChanged || liquidsChanged) {
                rebuild();
            }
        });

        int i = 0;

        // 1. Стандартный цикл предметов
        for (Item item : content.items()) {
            if (usedItems.contains(item)) {
                image(item.uiIcon).size(iconSmall).padRight(3).tooltip(t -> t.background(Styles.black6).margin(4f).add(item.localizedName).style(Styles.outlineLabel));
                label(() -> core == null ? "0" : UI.formatAmount(core.items.get(item))).padRight(3).minWidth(52f).left()
                    .tooltip(t -> t.background(Styles.black6).margin(4f).label(() -> core == null ? "0" : core.items.get(item) + "").style(Styles.outlineLabel));

                if (++i % 4 == 0) {
                    row();
                }
            }
        }

        // 2. Наш цикл жидкостей в конце списка
        for (Liquid liquid : content.liquids()) {
            if (usedLiquids.contains(liquid)) {
                image(liquid.uiIcon).size(iconSmall).padRight(3).tooltip(t -> t.background(Styles.black6).margin(4f).add(liquid.localizedName).style(Styles.outlineLabel));
                label(() -> (core == null || core.liquids == null) ? "0" : UI.formatAmount((long) core.liquids.get(liquid))).padRight(3).minWidth(52f).left()
                    .tooltip(t -> t.background(Styles.black6).margin(4f).label(() -> (core == null || core.liquids == null) ? "0" : (int) core.liquids.get(liquid) + "").style(Styles.outlineLabel));

                if (++i % 4 == 0) {
                    row();
                }
            }
        }
    }
}
