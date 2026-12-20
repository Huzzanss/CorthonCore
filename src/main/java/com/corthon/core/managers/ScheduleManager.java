package com.corthon.core.managers;

import com.corthon.core.CorthonCore;
import com.corthon.core.discord.DiscordNotifier;
import com.corthon.core.lang.Lang;
import com.corthon.core.utils.MessageUtil;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Scheduled messages: rotating tips, and a restart countdown that announces in-game and on Discord.
 * The plugin never stops the server itself. Restarting is left to the admin or a start script.
 */
public final class ScheduleManager {

    private static final long TICKS_PER_MINUTE = 1200L;
    /** Minutes before the restart at which an announcement is sent. 0 means "now". */
    private static final int[] WARNING_MINUTES = {10, 5, 4, 3, 2, 1, 0};

    private final CorthonCore plugin;
    private final List<BukkitTask> restartTasks = new ArrayList<>();
    private BukkitTask tipTask;
    private int tipIndex;

    public ScheduleManager(CorthonCore plugin) {
        this.plugin = plugin;
    }

    /** Starts the tip rotation from config. Call on start and on reload. */
    public void startTips() {
        if (tipTask != null) {
            tipTask.cancel();
            tipTask = null;
        }
        List<String> tips = plugin.getConfig().getStringList("scheduled.tips");
        int interval = plugin.getConfig().getInt("scheduled.tip-interval-minutes", 5);
        if (tips.isEmpty() || interval <= 0) {
            return;
        }
        long period = interval * TICKS_PER_MINUTE;
        tipIndex = 0;
        tipTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> showNextTip(tips), period, period);
    }

    private void showNextTip(List<String> tips) {
        String tip = tips.get(tipIndex % tips.size());
        tipIndex++;
        String line = Lang.get("schedule.tip", "text", tip);
        for (Player player : Bukkit.getOnlinePlayers()) {
            MessageUtil.sendText(player, line);
        }
    }

    /** Starts a restart countdown. Replaces any countdown that is already running. */
    public void scheduleRestart(int minutes) {
        cancelRestart();
        for (int warning : WARNING_MINUTES) {
            if (warning > minutes) {
                continue;
            }
            long delay = (minutes - warning) * TICKS_PER_MINUTE;
            restartTasks.add(Bukkit.getScheduler().runTaskLater(plugin, () -> announceRestart(warning), delay));
        }
    }

    /** @return true if a countdown was running and has been cancelled. */
    public boolean cancelRestart() {
        boolean wasRunning = !restartTasks.isEmpty();
        for (BukkitTask task : restartTasks) {
            task.cancel();
        }
        restartTasks.clear();
        return wasRunning;
    }

    private void announceRestart(int minutes) {
        boolean now = minutes == 0;
        String subtitle = now
                ? Lang.get("restart.now-subtitle")
                : Lang.get("restart.subtitle", "minutes", minutes);
        Title screen = Title.title(
                MessageUtil.color(Lang.get(now ? "restart.now-title" : "restart.title")),
                MessageUtil.color(subtitle),
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofMillis(500)));
        String chat = Lang.get("restart.chat", "text", subtitle);

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(screen);
            MessageUtil.sendText(player, chat);
        }

        DiscordNotifier discord = plugin.getDiscordNotifier();
        discord.send(DiscordNotifier.Channel.ANNOUNCEMENTS, now
                ? Lang.get("discord.restart-now")
                : Lang.get("discord.restart-in", "minutes", minutes));
    }

    public void cancelAll() {
        cancelRestart();
        if (tipTask != null) {
            tipTask.cancel();
            tipTask = null;
        }
    }
}
