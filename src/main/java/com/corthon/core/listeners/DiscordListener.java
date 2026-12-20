package com.corthon.core.listeners;

import com.corthon.core.CorthonCore;
import com.corthon.core.discord.DiscordNotifier;
import com.corthon.core.discord.DiscordNotifier.Channel;
import com.corthon.core.lang.Lang;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import io.papermc.paper.advancement.AdvancementDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Locale;

/**
 * Posts player join, quit, death, and advancement events to Discord.
 */
public final class DiscordListener implements Listener {

    private final CorthonCore plugin;

    public DiscordListener(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        String player = DiscordNotifier.markdown(event.getPlayer().getName());
        plugin.getDiscordNotifier().event(DiscordNotifier.JOIN, Channel.PLAYER_ACTIVITY,
                Lang.get("discord.player-joined", "player", player));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        String player = DiscordNotifier.markdown(event.getPlayer().getName());
        plugin.getDiscordNotifier().event(DiscordNotifier.QUIT, Channel.PLAYER_ACTIVITY,
                Lang.get("discord.player-left", "player", player));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Component message = event.deathMessage();
        String text = message != null
                ? DiscordNotifier.markdown(plain(message))
                : Lang.get("discord.player-died", "player", DiscordNotifier.markdown(event.getEntity().getName()));
        plugin.getDiscordNotifier().event(DiscordNotifier.DEATH, Channel.PLAYER_ACTIVITY, text);
    }

    @EventHandler
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        AdvancementDisplay display = event.getAdvancement().getDisplay();
        if (display == null) {
            // Recipes and other hidden advancements have no display, so they are skipped
            return;
        }
        String player = DiscordNotifier.markdown(event.getPlayer().getName());
        String advancement = DiscordNotifier.markdown(plain(display.title()));
        plugin.getDiscordNotifier().event(DiscordNotifier.ADVANCEMENT, Channel.ACHIEVEMENTS,
                Lang.get("discord.advancement", "player", player, "advancement", advancement));
    }

    /** Turns a component into plain English text, translating vanilla keys first. */
    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText()
                .serialize(GlobalTranslator.render(component, Locale.US));
    }
}
