package insane96mcp.experiencetweaks.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import insane96mcp.experiencetweaks.module.anvil.AnvilNameFormatting;
import insane96mcp.experiencetweaks.module.anvil.AnvilXpCost;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@OnlyIn(Dist.CLIENT)
@Mixin(value = AnvilScreen.class, priority = 1001)
public abstract class AnvilScreenMixin extends ItemCombinerScreen<AnvilMenu> {
    // Right above the end of the name text field, on the title's row
    @Unique
    private static final int FORMATTING_CODES_HELP_X = 164;
    @Unique
    private static final int FORMATTING_CODES_HELP_Y = 6;
    @Unique
    private static final String FORMATTING_CODES_HELP = "?";

    public AnvilScreenMixin(AnvilMenu menu, Inventory playerInventory, Component title, ResourceLocation menuResource) {
        super(menu, playerInventory, title, menuResource);
    }

    @ModifyExpressionValue(method = "renderLabels", at = @At(value = "CONSTANT", args = "intValue=40"))
    private int experiencetweaks$tooExpensiveCap(int cap) {
        return AnvilXpCost.getRepairCap();
    }

    @ModifyExpressionValue(method = "subInit", at = @At(value = "CONSTANT", args = "intValue=50"))
    private int experiencetweaks$maxNameLength(int maxLength) {
        return AnvilNameFormatting.getMaxNameLength(maxLength);
    }

    // Shows a formatted name with its formatting codes, so it can be edited, and compares the typed name with it
    @WrapOperation(method = {"slotChanged", "onNameChanged"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;"))
    private String experiencetweaks$formattedHoverName(Component hoverName, Operation<String> original) {
        return AnvilNameFormatting.isActive() ? AnvilNameFormatting.toFormattedString(hoverName) : original.call(hoverName);
    }

    @Inject(method = "renderFg", at = @At("TAIL"))
    private void experiencetweaks$renderFormattingCodesHelp(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!AnvilNameFormatting.isActive())
            return;
        guiGraphics.drawString(this.font, FORMATTING_CODES_HELP, this.leftPos + FORMATTING_CODES_HELP_X, this.topPos + FORMATTING_CODES_HELP_Y, 4210752, false);
        if (this.isHovering(FORMATTING_CODES_HELP_X - 1, FORMATTING_CODES_HELP_Y - 1, this.font.width(FORMATTING_CODES_HELP) + 2, this.font.lineHeight + 1, mouseX, mouseY))
            guiGraphics.renderComponentTooltip(this.font, AnvilNameFormatting.getFormattingCodesTooltip(), mouseX, mouseY);
    }
}
