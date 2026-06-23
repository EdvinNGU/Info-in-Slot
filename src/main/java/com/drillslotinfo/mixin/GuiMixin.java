package com.drillslotinfo.mixin;

import com.drillslotinfo.DrillItemParser;
import com.drillslotinfo.ParsedDrillData;
import com.drillslotinfo.client.DrillSlotInfoClient;
import com.drillslotinfo.config.DrillConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public class GuiMixin {

    @Inject(
        method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
        at = @At("TAIL")
    )
    private void afterItemDecorations(Font font, ItemStack stack, int x, int y, String countLabel, CallbackInfo ci) {
        if (!DrillConfig.enabled || !DrillConfig.showInHotbar) return;

        Minecraft mc = Minecraft.getInstance();
        // Only fire for the HUD hotbar (no screen open); inventory/container handled by screen mixins
        if (mc.screen != null || mc.player == null || stack.isEmpty()) return;

        // Try hotbar cache first (populated when player opens inventory/container)
        ParsedDrillData data = null;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getItem(i) == stack) {
                data = DrillItemParser.hotbarSlotCache[i];
                break;
            }
        }
        if (data == null) data = DrillItemParser.getData(stack);
        if (data == null) return;

        DrillSlotInfoClient.renderOverlay((GuiGraphicsExtractor)(Object)this, font, data, x, y);
    }
}
