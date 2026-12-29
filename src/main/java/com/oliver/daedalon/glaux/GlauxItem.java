package com.oliver.daedalon.glaux;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

import java.util.List;

public final class GlauxItem extends BlockItem {
    public GlauxItem(GlauxBlock block,Properties properties){super(block,properties);}
    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag type){
        super.appendHoverText(stack, context, display, tooltip, type);
        tooltip.accept(Component.translatable("tooltip.daedalon.glaux.description").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.daedalon.glaux.speak").withStyle(ChatFormatting.DARK_GRAY));
    }
}
