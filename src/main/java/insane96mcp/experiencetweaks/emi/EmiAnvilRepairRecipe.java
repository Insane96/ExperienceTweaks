package insane96mcp.experiencetweaks.emi;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import insane96mcp.experiencetweaks.module.anvil.anvilrepair.AnvilRepair;
import insane96mcp.insanelib.data.ObjTag;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EmiAnvilRepairRecipe extends BasicEmiRecipe {

	private static final int ROW_WIDTH = 125;
	private static final int ROW_HEIGHT = 18;
	private static final int LINE_HEIGHT = 10;

	private final List<Component> repairInfo;

	public EmiAnvilRepairRecipe(ResourceLocation id, ItemStack itemToRepair, AnvilRepair.RepairData repairData) {
		super(VanillaEmiRecipeCategories.ANVIL_REPAIRING, id, ROW_WIDTH, ROW_HEIGHT);
		ItemStack item = itemToRepair.copy();
		item.setDamageValue(itemToRepair.getMaxDamage() - 1);
		this.inputs.add(EmiStack.of(item));
		this.inputs.add(EmiIngredient.of(ingredientFromObjTag(repairData.repairMaterial()), 1));
		item = itemToRepair.copy();
		int maxDamage = item.getMaxDamage();
		// Same cap as AnvilHandler: the item can't be repaired past max_repair
		int maxPartialRepairDmg = Mth.ceil(maxDamage * (1f - repairData.maxRepair()));
		int damage = (maxDamage - 1) - (int) (maxDamage / repairData.amountRequired());
		item.setDamageValue(Math.max(maxPartialRepairDmg, damage));
		this.outputs.add(EmiStack.of(item));
		this.repairInfo = buildRepairInfo(repairData);
		// Widen the recipe if the info text doesn't fit, so it doesn't overlap EMI's buttons on the side
		for (Component line : this.repairInfo)
			this.width = Math.max(this.width, Minecraft.getInstance().font.width(line));
		this.height = ROW_HEIGHT + 3 + this.repairInfo.size() * LINE_HEIGHT;
	}

	/**
	 * Always visible info below the recipe: "+x% per material (max y%)" and "z to fully repair"
	 */
	private static List<Component> buildRepairInfo(AnvilRepair.RepairData repairData) {
		List<Component> info = new ArrayList<>();
		float amount = repairData.amountRequired();
		float maxRepair = repairData.maxRepair();
		MutableComponent perMaterial = Component.translatable("emi.experiencetweaks.anvil_repair.info.per_material", formatNumber(Math.min(100f, 100f / amount)));
		if (maxRepair < 1f)
			perMaterial.append(Component.translatable("emi.experiencetweaks.anvil_repair.info.max_repair", formatNumber(maxRepair * 100f)).withStyle(ChatFormatting.RED));
		info.add(perMaterial);
		if (maxRepair < 1f)
			info.add(Component.translatable("emi.experiencetweaks.anvil_repair.info.materials_to_max", Mth.ceil(amount * maxRepair)));
		else
			info.add(Component.translatable("emi.experiencetweaks.anvil_repair.info.materials_full", Mth.ceil(amount)));
		return info;
	}

	private static String formatNumber(float value) {
		// Round to one decimal first, so float imprecision (e.g. 100 / 1.3333334 = 74.99999) shows as "75" and not "75.0"
		float rounded = Math.round(value * 10f) / 10f;
		if (rounded == (int) rounded)
			return String.valueOf((int) rounded);
		return String.format(Locale.ROOT, "%.1f", rounded);
	}

	static Ingredient ingredientFromObjTag(ObjTag<Item> objTag) {
		Holder<Item> holder = objTag.asHolder();
		if (holder != null)
			return Ingredient.of(holder.value());
		String str = objTag.toSerializedString();
		return Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.parse(str.substring(1))));
	}

	@Override
	public void addWidgets(WidgetHolder widgets) {
		// Center the slots row if the recipe was widened by the info text
		int x = (this.width - ROW_WIDTH) / 2;
		widgets.addTexture(EmiTexture.PLUS, x + 27, 3);
		widgets.addTexture(EmiTexture.EMPTY_ARROW, x + 75, 1);
		widgets.addSlot(inputs.get(0), x, 0);
		widgets.addSlot(inputs.get(1), x + 49, 0);
		widgets.addSlot(outputs.getFirst(), x + 107, 0).recipeContext(this);
		int y = ROW_HEIGHT + 3;
		for (Component line : this.repairInfo) {
			widgets.addText(line, this.width / 2, y, -1, true).horizontalAlign(TextWidget.Alignment.CENTER);
			y += LINE_HEIGHT;
		}
	}
}
