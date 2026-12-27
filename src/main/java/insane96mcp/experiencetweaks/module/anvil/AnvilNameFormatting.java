package insane96mcp.experiencetweaks.module.anvil;

import insane96mcp.experiencetweaks.module.ETModules;
import insane96mcp.insanelib.core.feature.Feature;
import insane96mcp.insanelib.core.feature.LoadFeature;
import insane96mcp.insanelib.core.feature.config.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.StringUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

@LoadFeature(module = ETModules.ANVIL, description = "Lets players use formatting codes when renaming items in an anvil: `&` followed by a code (e.g. `&c` for red, `&l` for bold), listed in the tooltip of the `?` in the anvil screen. The max name length is doubled to make room for the codes.")
public class AnvilNameFormatting extends Feature {

	public static final char PREFIX = '&';

	@Config(description = "Renamed items' names are always in italic, like vanilla, so it's clear they've been renamed. If disabled, names are in italic only when using the italic formatting code.")
	public static Boolean forceItalic = true;

	/**
	 * Also used client side by the anvil screen, as the SERVER config is synced to clients
	 */
	public static boolean isActive() {
		return Feature.isEnabled(AnvilNameFormatting.class);
	}

	public static int getMaxNameLength(int vanillaMaxLength) {
		return isActive() ? vanillaMaxLength * 2 : vanillaMaxLength;
	}

	/**
	 * Turns the name typed in the anvil into the item's custom name, applying the formatting codes.
	 * As in vanilla, a color code (and the reset code) clears the formatting codes before it.
	 */
	public static MutableComponent createName(String name) {
		if (!isActive())
			return Component.literal(name);

		Style baseStyle = forceItalic ? Style.EMPTY : Style.EMPTY.withItalic(false);
		List<MutableComponent> parts = new ArrayList<>();
		StringBuilder text = new StringBuilder();
		Style style = baseStyle;
		for (int i = 0; i < name.length(); i++) {
			char c = name.charAt(i);
			ChatFormatting formatting = c == PREFIX && i + 1 < name.length() ? ChatFormatting.getByCode(name.charAt(i + 1)) : null;
			if (formatting == null) {
				text.append(c);
				continue;
			}
			if (!text.isEmpty()) {
				parts.add(Component.literal(text.toString()).withStyle(style));
				text.setLength(0);
			}
			if (formatting == ChatFormatting.RESET)
				style = baseStyle;
			else if (formatting.isColor())
				style = baseStyle.withColor(formatting);
			else
				style = style.applyFormat(formatting);
			// Skip the code
			i++;
		}
		if (!text.isEmpty())
			parts.add(Component.literal(text.toString()).withStyle(style));

		if (parts.size() == 1)
			return parts.getFirst();
		MutableComponent result = Component.empty();
		parts.forEach(result::append);
		return result;
	}

	/**
	 * Inverse of {@link #createName(String)}: rebuilds the name with the formatting codes from the component's style, so a formatted name can be edited in the anvil.
	 * Styles that have no formatting code (e.g. hex colors) are lost.
	 */
	public static String toFormattedString(Component name) {
		if (!isActive())
			return name.getString();

		FormattedStringBuilder builder = new FormattedStringBuilder();
		name.visit((style, text) -> {
			builder.append(style, text);
			return Optional.empty();
		}, Style.EMPTY);
		return builder.result.toString();
	}

	/**
	 * Whether the name typed in the anvil is blank once the formatting codes are applied, meaning the custom name has to be removed
	 */
	public static boolean isBlankName(String name) {
		return StringUtil.isBlank(isActive() ? createName(name).getString() : name);
	}

	/**
	 * Whether the name typed in the anvil is the item's current name, meaning the item isn't being renamed
	 */
	public static boolean isSameName(String name, Component currentName) {
		return name.equals(toFormattedString(currentName));
	}

	public static List<Component> getFormattingCodesTooltip() {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("experiencetweaks.anvil.formatting_codes"));
		for (ChatFormatting formatting : ChatFormatting.values()) {
			MutableComponent formattingName = Component.translatable("experiencetweaks.anvil.formatting_codes." + formatting.getName());
			// Black text is invisible on the tooltip background and obfuscated text is unreadable
			if (formatting != ChatFormatting.BLACK && formatting != ChatFormatting.OBFUSCATED)
				formattingName.withStyle(formatting);
			lines.add(Component.literal("" + PREFIX + formatting.getChar() + " ").append(formattingName));
		}
		lines.add(Component.translatable("experiencetweaks.anvil.formatting_codes.color_resets").withStyle(ChatFormatting.GRAY));
		return lines;
	}

	@Nullable
	private static ChatFormatting getLegacyColor(@Nullable TextColor color) {
		if (color == null)
			return null;
		for (ChatFormatting formatting : ChatFormatting.values()) {
			if (formatting.isColor() && formatting.getColor() == color.getValue())
				return formatting;
		}
		return null;
	}

	private static EnumSet<ChatFormatting> getFormats(Style style) {
		EnumSet<ChatFormatting> formats = EnumSet.noneOf(ChatFormatting.class);
		if (style.isObfuscated())
			formats.add(ChatFormatting.OBFUSCATED);
		if (style.isBold())
			formats.add(ChatFormatting.BOLD);
		if (style.isStrikethrough())
			formats.add(ChatFormatting.STRIKETHROUGH);
		if (style.isUnderlined())
			formats.add(ChatFormatting.UNDERLINE);
		if (style.isItalic())
			formats.add(ChatFormatting.ITALIC);
		return formats;
	}

	private static class FormattedStringBuilder {
		private final StringBuilder result = new StringBuilder();
		// Color and formats applied by the codes written so far
		@Nullable
		private ChatFormatting color = null;
		private final EnumSet<ChatFormatting> formats = EnumSet.noneOf(ChatFormatting.class);

		private void append(Style style, String text) {
			if (text.isEmpty())
				return;
			ChatFormatting targetColor = getLegacyColor(style.getColor());
			EnumSet<ChatFormatting> targetFormats = getFormats(style);
			// Formats can only be added, so a different color or a removed format needs a color or reset code, which clears the formats
			if (targetColor != this.color || !targetFormats.containsAll(this.formats)) {
				this.result.append(PREFIX).append((targetColor != null ? targetColor : ChatFormatting.RESET).getChar());
				this.color = targetColor;
				this.formats.clear();
			}
			for (ChatFormatting format : targetFormats) {
				if (this.formats.add(format))
					this.result.append(PREFIX).append(format.getChar());
			}
			this.result.append(text);
		}
	}
}
