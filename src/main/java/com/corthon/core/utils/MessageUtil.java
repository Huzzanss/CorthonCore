package com.corthon.core.utils;

import com.corthon.core.lang.Lang;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;

/**
 * Colored text and message helpers. Messages come from lang.yml via {@link Lang}.
 */
public final class MessageUtil {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private MessageUtil() {
    }

    /** Converts text with & color codes into a Component. */
    public static Component color(String text) {
        return LEGACY.deserialize(text == null ? "" : text);
    }

    /** Same as color(), but without the default italic style used on item names and lore. */
    public static Component item(String text) {
        return color(text).decoration(TextDecoration.ITALIC, false);
    }

    /** Sends a translated message with the plugin prefix. */
    public static void send(CommandSender sender, String key, Object... placeholders) {
        sender.sendMessage(color(Lang.get("prefix") + Lang.get(key, placeholders)));
    }

    /** Sends a translated message without the prefix. */
    public static void sendPlain(CommandSender sender, String key, Object... placeholders) {
        sender.sendMessage(color(Lang.get(key, placeholders)));
    }

    /** Sends text that is already translated, without the prefix. */
    public static void sendText(CommandSender sender, String text) {
        sender.sendMessage(color(text));
    }
}
