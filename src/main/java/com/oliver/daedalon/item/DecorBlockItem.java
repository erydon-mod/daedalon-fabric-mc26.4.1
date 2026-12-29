package com.oliver.daedalon.item;

import com.oliver.daedalon.block.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.ChatFormatting;

import java.util.List;

/** Share placement hints across materials without parsing IDs or translating during registration. */
public class DecorBlockItem extends BlockItem {
    private final Hints hints;

    public DecorBlockItem(Block block, Properties properties) {
        super(block, properties);
        hints = hintsFor(block);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag type) {
        super.appendHoverText(stack, context, display, tooltip, type);
        if (getBlock() instanceof LanternBlock lantern) lantern.appendHoverText(stack, context, tooltip, type);
        if (getBlock() instanceof PlinthBlock plinth) plinth.appendHoverText(stack, context, display, tooltip, type);
        if (getBlock() instanceof FountainBasinBlock fountain) fountain.appendHoverText(stack, context, display, tooltip, type);
        if (context == Item.TooltipContext.EMPTY && type.isCreative()) return;
        for (String key : hints.keys) {
            tooltip.accept(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Keep placement hints out of Creative search while retaining the block's own tooltip lines. */
    public boolean isPlacementHint(Component line) {
        if (!(line.getContents() instanceof TranslatableContents translation)) return false;
        for (String key : hints.keys) {
            if (key.equals(translation.getKey())) return true;
        }
        return false;
    }

    private static Hints hintsFor(Block block) {
        if (block instanceof StatueBlock) return Hints.SCULPTURE;
        if (block instanceof UrnBlock || block instanceof PlinthBlock) return Hints.OFFSET;
        if (block instanceof SizedDecorBlock) return Hints.OBELISK;
        if (block instanceof CorbelBlock) return Hints.CORBEL;
        if (block instanceof CapitalBlock) return Hints.CAPITAL;
        if (block instanceof EntasisColumnBlock) return Hints.ENTASIS;
        if (block instanceof FinialBlock) return Hints.FINIAL;
        if (block instanceof LouterionBasinBlock basin) {
            return basin.style() == FixedDecorBlock.Style.PEGE_FOUNTAIN ? Hints.PEGE : Hints.LOUTERION;
        }
        if (block instanceof FacingDecorBlock) return Hints.KRENE;
        if (block instanceof FountainBasinBlock) return Hints.FOUNTAIN;
        if (block instanceof MonopterosBlock) return Hints.DOME;
        if (block instanceof AnthophorosBlock) return Hints.PLANTER;
        if (block instanceof BenchBlock) return Hints.BENCH;
        if (block instanceof PanelBlock) return Hints.PANEL;
        if (block instanceof FriezeBlock frieze)
            return frieze.style().sections() > 1 ? Hints.REPEATING_FRIEZE : Hints.FRIEZE;
        // LanternBlock already supplies its own complete controls.
        return Hints.NONE;
    }

    private enum Hints {
        NONE,
        SCULPTURE("decor.offset", "decor.diagonal"),
        OFFSET("decor.offset"),
        OBELISK("obelisk.height", "decor.offset"),
        CORBEL("corbel"),
        CAPITAL("capital.place", "capital.resize"),
        ENTASIS("entasis"),
        FINIAL("finial", "decor.size"),
        LOUTERION("basin.bucket", "decor.size"),
        PEGE("pege", "decor.size"),
        KRENE("krene"),
        FOUNTAIN("basin.bucket", "fountain.build", "fountain.remove"),
        DOME("dome"),
        PLANTER("planter.fill", "planter.empty", "planter.width"),
        BENCH("bench"),
        PANEL("panel", "decor.size"),
        FRIEZE("frieze.join", "frieze.corner"),
        REPEATING_FRIEZE("frieze.join", "frieze.corner", "frieze.pattern");

        final String[] keys;

        Hints(String... keys) {
            this.keys = keys;
            for (int i = 0; i < keys.length; i++) keys[i] = "tooltip.daedalon." + keys[i];
        }
    }
}
