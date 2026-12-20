package com.corthon.core.model;

import org.bukkit.Material;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/**
 * A reward that can be given to a player. Reward types are item, command, and effect.
 */
public sealed interface Reward permits Reward.ItemReward, Reward.CommandReward, Reward.EffectReward {

    /** Gives an item. The name and lore can be empty. */
    record ItemReward(Material material, int amount, String name, List<String> lore) implements Reward {
    }

    /** Runs a console command. %player% is replaced with the player's name. */
    record CommandReward(String command) implements Reward {
    }

    /** Gives a potion effect for a number of seconds. */
    record EffectReward(PotionEffectType type, int seconds, int amplifier) implements Reward {
    }
}
