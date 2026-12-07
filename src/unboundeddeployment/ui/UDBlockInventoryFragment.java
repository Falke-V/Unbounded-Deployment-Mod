package unboundeddeployment.ui;

import arc.*;
import arc.func.*;
import arc.graphics.g2d.*;
import arc.input.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.*;
import arc.scene.actions.*;
import arc.scene.event.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.Stack;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import mindustry.core.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.ui.fragments.BlockInventoryFragment;

import java.util.*;

import static mindustry.Vars.*;

public class UDBlockInventoryFragment extends BlockInventoryFragment {
    private static final float holdWithdraw = 20f;
    private static final float holdShrink = 120f;

    private Table udTable = new Table();
    private Building udBuild;
    private float holdTime = 0f, emptyTime;
    private boolean holding, held;
    private float[] shrinkHoldTimes = new float[content.items().size];
    private float[] liquidShrinkTimes = new float[content.liquids().size];
    private Item lastItem;

    public UDBlockInventoryFragment() {
        Events.on(WorldLoadEvent.class, e -> hide());
    }

    @Override
    public void build(Group parent) {
        udTable.name = "inventory";
        udTable.setTransform(true);
        parent.setTransform(true);
        parent.addChild(udTable);
    }

    @Override
    public void showFor(Building t) {
        if (this.udBuild == t) {
            hide();
            return;
        }
        this.udBuild = t;
        Call.requestBlockSnapshot(t.pos());

        boolean hasItems = udBuild != null && udBuild.block.isAccessible() && udBuild.items != null && udBuild.items.total() > 0;
        boolean hasLiquids = udBuild != null && udBuild.block.isAccessible() && udBuild.block.hasLiquids && udBuild.liquids != null && udBuild.liquids.currentAmount() > 0.01f;

        if (!hasItems && !hasLiquids) {
            this.udBuild = null;
            return;
        }
        rebuildCustom(true);
    }

    @Override
    public void hide() {
        if (udTable == null) return;

        udTable.actions(Actions.scaleTo(0f, 1f, 0.06f, Interp.pow3Out), Actions.run(() -> {
            udTable.clearChildren();
            udTable.clearListeners();
            udTable.update(null);
        }), Actions.visible(false));
        udTable.touchable = Touchable.disabled;
        udBuild = null;
    }

    private void takeItem(int requested) {
        if (!udBuild.canWithdraw()) return;

        int amount = Math.min(requested, player.unit().maxAccepted(lastItem));
        if (amount > 0) {
            Call.requestItem(player, udBuild, lastItem, amount);
            holding = false;
            holdTime = 0f;
            held = true;

            if (net.client()) Events.fire(new WithdrawEvent(udBuild, player, lastItem, amount));
        }
    }

    private void rebuildCustom(boolean actions) {
        IntSet container = new IntSet();
        IntSet liquidContainer = new IntSet();

        Arrays.fill(shrinkHoldTimes, 0);
        Arrays.fill(liquidShrinkTimes, 0);
        holdTime = emptyTime = 0f;

        udTable.clearChildren();
        udTable.clearActions();
        udTable.background(Tex.inventory);
        udTable.touchable = Touchable.enabled;
        udTable.update(() -> {
            if (state.isMenu() || udBuild == null || !udBuild.isValid() || !udBuild.block.isAccessible() || emptyTime >= holdShrink) {
                hide();
            } else {
                boolean itemsEmpty = udBuild.items == null || udBuild.items.total() == 0;
                boolean liquidsEmpty = !udBuild.block.hasLiquids || udBuild.liquids == null || udBuild.liquids.currentAmount() <= 0.01f;

                if (itemsEmpty && liquidsEmpty) {
                    emptyTime += Time.delta;
                } else {
                    emptyTime = 0f;
                }

                if (holding && lastItem != null && (holdTime += Time.delta) >= holdWithdraw) {
                    holdTime = 0f;
                    takeItem(1);
                }

                updatePos();
                boolean dirty = false;

                if (udBuild.block.hasItems && udBuild.items != null) {
                    if (shrinkHoldTimes.length != content.items().size) shrinkHoldTimes = new float[content.items().size];

                    for (int i = 0; i < content.items().size; i++) {
                        boolean has = udBuild.items.has(content.item(i));
                        boolean had = container.contains(i);
                        if (has) {
                            shrinkHoldTimes[i] = 0f;
                            dirty |= !had;
                        } else if (had) {
                            shrinkHoldTimes[i] += Time.delta;
                            dirty |= shrinkHoldTimes[i] >= holdShrink;
                        }
                    }
                }

                if (udBuild.block.hasLiquids && udBuild.liquids != null) {
                    if (liquidShrinkTimes.length != content.liquids().size) liquidShrinkTimes = new float[content.liquids().size];

                    for (int i = 0; i < content.liquids().size; i++) {
                        boolean has = udBuild.liquids.get(content.liquid(i)) > 0.01f;
                        boolean had = liquidContainer.contains(i);
                        if (has) {
                            liquidShrinkTimes[i] = 0f;
                            dirty |= !had;
                        } else if (had) {
                            liquidShrinkTimes[i] += Time.delta;
                            dirty |= liquidShrinkTimes[i] >= holdShrink;
                        }
                    }
                }

                if (dirty) rebuildCustom(false);

                if (udTable.getChildren().isEmpty()) {
                    hide();
                }
            }
        });

        udTable.margin(4f);

        // Левая таблица: стандартные 3 столбца предметов
        Table itemsTable = new Table();
        itemsTable.defaults().size(8 * 5).pad(4f);
        int cols = 3;
        int itemCount = 0;

        if (udBuild.block.hasItems && udBuild.items != null) {
            for (int i = 0; i < content.items().size; i++) {
                Item item = content.item(i);
                if (!udBuild.items.has(item)) continue;

                container.add(i);

                Boolp canPick = () -> !player.dead() && player.unit().acceptsItem(item) && !state.isPaused() && player.within(udBuild, itemTransferRange);
                HandCursorListener l = new HandCursorListener();
                l.enabled = canPick;

                Element image = itemImage(item.uiIcon, () -> {
                    if (udBuild == null || !udBuild.isValid()) return "";
                    return round(udBuild.items.get(item));
                });
                image.addListener(l);

                Boolp validClick = () -> !(!canPick.get() || udBuild == null || !udBuild.isValid() || udBuild.items == null || !udBuild.items.has(item));

                image.addListener(new ClickListener() {
                    @Override
                    public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button) {
                        held = false;
                        if (validClick.get()) {
                            lastItem = item;
                            holding = true;
                        }
                        return super.touchDown(event, x, y, pointer, button);
                    }

                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        if (!validClick.get() || held) return;
                        takeItem(udBuild.items.get(lastItem = item));
                    }

                    @Override
                    public void touchUp(InputEvent event, float x, float y, int pointer, KeyCode button) {
                        super.touchUp(event, x, y, pointer, button);
                        holding = false;
                        lastItem = null;
                    }
                });
                itemsTable.add(image);

                if (itemCount++ % cols == cols - 1) itemsTable.row();
            }
        }

        // Правая таблица: 4-й столбец для жидкостей (вертикальный список)
        Table liquidsTable = new Table();
        liquidsTable.defaults().size(8 * 5).pad(4f);
        int liquidCount = 0;

        if (udBuild.block.hasLiquids && udBuild.liquids != null) {
            for (int i = 0; i < content.liquids().size; i++) {
                Liquid liquid = content.liquid(i);
                if (udBuild.liquids.get(liquid) <= 0.01f) continue;

                liquidContainer.add(i);

                Element image = itemImage(liquid.uiIcon, () -> {
                    if (udBuild == null || !udBuild.isValid() || udBuild.liquids == null) return "";
                    return round(udBuild.liquids.get(liquid));
                });
                liquidsTable.add(image).row();
                liquidCount++;
            }
        }

        // Собираем окно: слева 3 столбца предметов, справа 4-й столбец жидкостей
        if (itemCount > 0) {
            udTable.add(itemsTable).top().left();
        }
        if (liquidCount > 0) {
            udTable.add(liquidsTable).top().left();
        }
        if (itemCount == 0 && liquidCount == 0) {
            udTable.setSize(0f, 0f);
        }

        updatePos();
        udTable.visible = true;

        if (actions) {
            udTable.setScale(0f, 1f);
            udTable.actions(Actions.scaleTo(1f, 1f, 0.07f, Interp.pow3Out));
        } else {
            udTable.setScale(1f, 1f);
        }
    }

    private String round(float f) {
        f = (int) f;
    if (f >= 1000000) {
        return (int) (f / 1000000f) + "[gray]" + UI.millions;
    } else if (f >= 1000) {
        return (int) (f / 1000) + UI.thousands;
    } else {
        return (int) f + "";
    }
    }
    private void updatePos() {
        Vec2 v = Core.input.mouseScreen(udBuild.x + udBuild.block.size * tilesize / 2f, udBuild.y + udBuild.block.size * tilesize / 2f);
        udTable.pack();
        udTable.setPosition(v.x - Core.scene.marginLeft, v.y - Core.scene.marginBottom, udBuild.block.diagonalConfigInventory ? Align.bottomLeft : Align.topLeft);
    }
    private Element itemImage(TextureRegion region, Prov<CharSequence> text) {
        Stack stack = new Stack();
        Table t = new Table().left().bottom();
        t.label(text);
        stack.add(new Image(region));
        stack.add(t);
        return stack;
    }
}
