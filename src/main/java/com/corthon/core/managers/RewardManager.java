package com.corthon.core.managers;

import com.corthon.core.CorthonCore;
import com.corthon.core.model.Reward;
import com.corthon.core.utils.ItemBuilder;
import com.corthon.core.utils.MapValues;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Parses reward entries from config and gives them to players.
 *
 * Entry formats:
 *   { type: item, material: DIAMOND, amount: 2, name: "&bGift", lore: ["&7Line"] }
 *   { type: command, command: "lp user %player% parent add vip" }
 *   { type: effect, effect: speed, seconds: 60, amplifier: 0 }
 */
public final class RewardManager {

    private final CorthonCore plugin;

    public RewardManager(CorthonCore plugin) {
        this.plugin = plugin;
    }

    public List<Reward> parseAll(List<Map<?, ?>> entries) {
        List<Reward> rewards = new ArrayList<>();
        for (Map<?, ?> entry : entries) {
            parse(entry).ifPresent(rewards::add);
        }
        return rewards;
    }

    public Optional<Reward> parse(Map<?, ?> entry) {
        String type = MapValues.str(entry, "type", "").toLowerCase(Locale.ROOT);
        return switch (type) {
            case "item" -> parseItem(entry);
            case "command" -> parseCommand(entry);
            case "effect" -> parseEffect(entry);
            default -> {
                warn("Unknown reward type '" + type + "'");
                yield Optional.empty();
            }
        };
    }

    private Optional<Reward> parseItem(Map<?, ?> entry) {
        Material material = Material.matchMaterial(MapValues.str(entry, "material", ""));
        if (material == null || !material.isItem()) {
            warn("Invalid material in item reward");
            return Optional.empty();
        }
        int amount = Math.max(1, MapValues.intValue(entry, "amount", 1));
        String name = MapValues.str(entry, "name", "");
        List<String> lore = MapValues.strList(entry, "lore");
        return Optional.of(new Reward.ItemReward(material, amount, name, lore));
    }

    private Optional<Reward> parseCommand(Map<?, ?> entry) {
        String command = MapValues.str(entry, "command", "").trim();
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        if (command.isEmpty()) {
            warn("Empty command in command reward");
            return Optional.empty();
        }
        return Optional.of(new Reward.CommandReward(command));
    }

    private Optional<Reward> parseEffect(Map<?, ?> entry) {
        String name = MapValues.str(entry, "effect", "").toLowerCase(Locale.ROOT);
        PotionEffectType type = null;
        try {
            type = PotionEffectType.getByKey(NamespacedKey.minecraft(name));
        } catch (IllegalArgumentException ignored) {
            // invalid key, handled below
        }
        if (type == null) {
            warn("Unknown potion effect '" + name + "'");
            return Optional.empty();
        }
        int seconds = Math.max(1, MapValues.intValue(entry, "seconds", 30));
        int amplifier = Math.max(0, MapValues.intValue(entry, "amplifier", 0));
        return Optional.of(new Reward.EffectReward(type, seconds, amplifier));
    }

    /** Gives every reward to the player. Items that do not fit drop at the player's feet. */
    public void give(Player player, List<Reward> rewards) {
        for (Reward reward : rewards) {
            switch (reward) {
                case Reward.ItemReward item -> giveItem(player, item);
                case Reward.CommandReward command ->
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                                command.command().replace("%player%", player.getName()));
                case Reward.EffectReward effect ->
                        player.addPotionEffect(new PotionEffect(effect.type(), effect.seconds() * 20, effect.amplifier()));
            }
        }
    }

    private void giveItem(Player player, Reward.ItemReward item) {
        int remaining = item.amount();
        int maxStack = item.material().getMaxStackSize();
        while (remaining > 0) {
            int stackSize = Math.min(remaining, maxStack);
            ItemBuilder builder = new ItemBuilder(item.material());
            if (!item.name().isBlank()) {
                builder.name(item.name());
            }
            builder.lore(item.lore());
            ItemStack stack = builder.build();
            stack.setAmount(stackSize);

            for (ItemStack leftover : player.getInventory().addItem(stack).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
            remaining -= stackSize;
        }
    }

    private void warn(String message) {
        plugin.getLogger().warning("Reward config: " + message);
    }
}
