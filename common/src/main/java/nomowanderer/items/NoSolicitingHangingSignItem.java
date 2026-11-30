package nomowanderer.items;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import nomowanderer.Config;
import nomowanderer.util.HoverTextUtil;

import java.util.function.Consumer;

public class NoSolicitingHangingSignItem extends HangingSignItem {

    public NoSolicitingHangingSignItem(Block ceilingHangingBlock, Block wallHangingBlock, ResourceKey<Item> key) {
        super(ceilingHangingBlock, wallHangingBlock, new Properties().setId(key).stacksTo(16));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                TooltipDisplay tooltipDisplay,
                                Consumer<Component> toolTips, TooltipFlag flag) {
        if (Minecraft.getInstance().hasShiftDown()) {
            HoverTextUtil.addCommonText(toolTips, Config.SIGN_WATCH_RADIUS);
        } else {
            HoverTextUtil.addHoldShiftText(toolTips);
        }
        super.appendHoverText(stack, context, tooltipDisplay, toolTips, flag);
    }
}
