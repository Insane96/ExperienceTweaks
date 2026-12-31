package insane96mcp.experiencetweaks.module.anvil.anvilrepair;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import insane96mcp.insanelib.data.ObjTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/**
 * Generic, datapack-driven crafting-grid repair recipe: repairs any item matching {@code itemToRepair}
 * using {@code repairMaterial} (both can be a single item or a tag, e.g. {@code #experiencetweaks:...}),
 * consuming up to {@code amountRequired} materials for a full repair from 0 durability. {@code maxRepair}
 * (0-1, default 1) caps how much of the max durability the recipe can repair the item to. Used by the
 * Amethyst Repair data pack, but not tied to it — any datapack can add its own recipe json.
 */
public class CraftingRepairRecipe extends CustomRecipe {
    private final ObjTag<Item> itemToRepair;
    private final ObjTag<Item> repairMaterial;
    private final float amountRequired;
    private final float maxRepair;

    public CraftingRepairRecipe(CraftingBookCategory category, ObjTag<Item> itemToRepair, ObjTag<Item> repairMaterial, float amountRequired, float maxRepair) {
        super(category);
        this.itemToRepair = itemToRepair;
        this.repairMaterial = repairMaterial;
        this.amountRequired = amountRequired;
        this.maxRepair = maxRepair;
    }

    public ObjTag<Item> getItemToRepair() {
        return this.itemToRepair;
    }

    public ObjTag<Item> getRepairMaterial() {
        return this.repairMaterial;
    }

    public float getAmountRequired() {
        return this.amountRequired;
    }

    public float getMaxRepair() {
        return this.maxRepair;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack repairableItem = null;
        int materialSlots = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty())
                continue;

            if (this.repairMaterial.matches(stack.getItem())) {
                materialSlots++;
            } else if (stack.isDamageableItem() && stack.getDamageValue() > this.getMaxRepairDamage(stack) && this.itemToRepair.matches(stack.getItem())) {
                //Don't go further if there's more than 1 repairable item
                if (repairableItem != null)
                    return false;
                repairableItem = stack;
            } else {
                return false;
            }
        }

        return repairableItem != null && materialSlots > 0;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack repairableItem = null;
        int materialSlots = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty())
                continue;

            if (this.repairMaterial.matches(stack.getItem()))
                materialSlots++;
            else if (stack.isDamageableItem())
                repairableItem = stack;
        }
        if (repairableItem == null || materialSlots == 0)
            return ItemStack.EMPTY;

        // Copy every component of the item being repaired (enchantments, custom name, other mods' data, ...) and
        // only ever touch its damage below, so nothing about the item is lost through the repair.
        ItemStack resultStack = repairableItem.copy();

        double repairPerMaterial = this.getRepairPerMaterial(resultStack);
        int materialsUsed = this.getMaterialsUsed(resultStack, materialSlots);
        int newDamage = (int) Math.max(this.getMaxRepairDamage(resultStack), resultStack.getDamageValue() - Math.round(materialsUsed * repairPerMaterial));
        resultStack.setDamageValue(newDamage);

        return resultStack;
    }

    /**
     * Gives back the materials that aren't needed to repair the item up to the max repair, since by default every slot is consumed.
     */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remainingItems = super.getRemainingItems(input);
        ItemStack repairableItem = null;
        int materialSlots = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty())
                continue;

            if (this.repairMaterial.matches(stack.getItem()))
                materialSlots++;
            else if (stack.isDamageableItem())
                repairableItem = stack;
        }
        if (repairableItem == null)
            return remainingItems;

        int materialsToConsume = this.getMaterialsUsed(repairableItem, materialSlots);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty() || !this.repairMaterial.matches(stack.getItem()))
                continue;

            if (materialsToConsume > 0)
                materialsToConsume--;
            else
                remainingItems.set(i, stack.copyWithCount(1));
        }
        return remainingItems;
    }

    private double getRepairPerMaterial(ItemStack stack) {
        return stack.getMaxDamage() / (double) this.amountRequired;
    }

    /**
     * The lowest damage the recipe can repair the item to, based on {@link #maxRepair}. Rounded up like the anvil
     * repairs' max repair (see AnvilHandler), so a max repair below 1 never fully repairs the item.
     */
    private int getMaxRepairDamage(ItemStack stack) {
        return Mth.ceil(stack.getMaxDamage() * (1f - this.maxRepair));
    }

    private int getMaterialsUsed(ItemStack stack, int materialSlots) {
        int damageToRepair = Math.max(0, stack.getDamageValue() - this.getMaxRepairDamage(stack));
        return (int) Math.min(materialSlots, Math.ceil(damageToRepair / this.getRepairPerMaterial(stack)));
    }

    /**
     * Used to determine if this recipe can fit in a grid of the given width/height
     */
    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AnvilBetterRepair.CRAFTING_REPAIR_RECIPE_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<CraftingRepairRecipe> {
        private static final Codec<ObjTag<Item>> OBJ_TAG_CODEC = Codec.STRING.comapFlatMap(
                s -> DataResult.success(ObjTag.of(s, Registries.ITEM)),
                ObjTag::toSerializedString
        );
        private static final StreamCodec<RegistryFriendlyByteBuf, ObjTag<Item>> OBJ_TAG_STREAM_CODEC =
                ByteBufCodecs.STRING_UTF8.<ObjTag<Item>>map(s -> ObjTag.of(s, Registries.ITEM), ObjTag::toSerializedString).cast();

        private static final MapCodec<CraftingRepairRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                        CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(CraftingRecipe::category),
                        OBJ_TAG_CODEC.fieldOf("item_to_repair").forGetter(CraftingRepairRecipe::getItemToRepair),
                        OBJ_TAG_CODEC.fieldOf("repair_material").forGetter(CraftingRepairRecipe::getRepairMaterial),
                        ExtraCodecs.POSITIVE_FLOAT.fieldOf("amount").forGetter(CraftingRepairRecipe::getAmountRequired),
                        Codec.floatRange(0f, 1f).optionalFieldOf("max_repair", 1f).forGetter(CraftingRepairRecipe::getMaxRepair)
                ).apply(instance, CraftingRepairRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, CraftingRepairRecipe> STREAM_CODEC = StreamCodec.composite(
                CraftingBookCategory.STREAM_CODEC, CraftingRecipe::category,
                OBJ_TAG_STREAM_CODEC, CraftingRepairRecipe::getItemToRepair,
                OBJ_TAG_STREAM_CODEC, CraftingRepairRecipe::getRepairMaterial,
                ByteBufCodecs.FLOAT, CraftingRepairRecipe::getAmountRequired,
                ByteBufCodecs.FLOAT, CraftingRepairRecipe::getMaxRepair,
                CraftingRepairRecipe::new
        );

        @Override
        public MapCodec<CraftingRepairRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CraftingRepairRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
