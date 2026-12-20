package com.corthon.core.managers;

import com.corthon.core.CorthonCore;
import com.corthon.core.discord.DiscordNotifier;
import com.corthon.core.lang.Lang;
import com.corthon.core.utils.MessageUtil;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Arrays;

/**
 * Title announcements. Shows a full-screen title to every online player, prints it in chat,
 * and posts it to the Discord announcements channel.
 */
public final class AnnouncementManager {

    private final CorthonCore plugin;

    public AnnouncementManager(CorthonCore plugin) {
        this.plugin = plugin;
    }

    /**
     * Reads "title | subtitle" from args, starting at the given index. The subtitle is optional.
     */
    public void handle(CommandSender sender, String[] args, int start) {
        String input = String.join(" ", Arrays.copyOfRange(args, start, args.length)).trim();
        int bar = input.indexOf('|');
        String title = (bar < 0 ? input : input.substring(0, bar)).trim();
        String subtitle = bar < 0 ? "" : input.substring(bar + 1).trim();

        if (title.isEmpty()) {
            MessageUtil.send(sender, "announcement.usage");
            return;
        }
        broadcast(sender, title, subtitle);
    }

    public void broadcast(CommandSender sender, String title, String subtitle) {
        int fadeIn = plugin.getConfig().getInt("announcement.fade-in", 10);
        int stay = plugin.getConfig().getInt("announcement.stay", 70);
        int fadeOut = plugin.getConfig().getInt("announcement.fade-out", 20);

        Title screen = Title.title(
                MessageUtil.color(title),
                MessageUtil.color(subtitle),
                Title.Times.times(
                        Duration.ofMillis(Math.max(0, fadeIn) * 50L),
                        Duration.ofMillis(Math.max(0, stay) * 50L),
                        Duration.ofMillis(Math.max(0, fadeOut) * 50L)));

        Sound sound = resolveSound();
        String text = subtitle.isEmpty() ? title : title + " - " + subtitle;
        String chatLine = Lang.get("announcement.chat", "text", text);

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(screen);
            if (sound != null) {
                player.playSound(sound);
            }
            MessageUtil.sendText(player, chatLine);
        }

        DiscordNotifier discord = plugin.getDiscordNotifier();
        String discordText = subtitle.isEmpty()
                ? Lang.get("discord.announcement-title", "title", DiscordNotifier.markdown(title))
                : Lang.get("discord.announcement",
                        "title", DiscordNotifier.markdown(title),
                        "subtitle", DiscordNotifier.markdown(subtitle));
        discord.send(DiscordNotifier.Channel.ANNOUNCEMENTS, discordText);

        plugin.getLogger().info("Announcement by " + sender.getName() + ": " + text);
        MessageUtil.send(sender, discord.isReady(DiscordNotifier.Channel.ANNOUNCEMENTS)
                ? "announcement.sent"
                : "announcement.sent-no-discord");
    }

    private Sound resolveSound() {
        String name = plugin.getConfig().getString("announcement.sound", "").trim();
        if (name.isEmpty()) {
            return null;
        }
        try {
            return Sound.sound(Key.key(name), Sound.Source.MASTER, 1.0f, 1.0f);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Invalid announcement.sound '" + name + "', no sound will play.");
            return null;
        }
    }
}
