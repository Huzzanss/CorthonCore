package com.corthon.core.gui;

import com.corthon.core.CorthonCore;
import com.corthon.core.lang.Lang;
import com.corthon.core.managers.ConfigManager;
import com.corthon.core.managers.FeatureManager;
import com.corthon.core.model.HubItem;
import com.corthon.core.utils.ItemBuilder;
import com.corthon.core.utils.MessageUtil;
import com.corthon.core.utils.MapValues;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Hub menu (5 rows). Slots 0-35 hold world and server buttons. The bottom row holds navigation.
 */
public final class HubGui extends CorthonGui {

    private static final int SLOT_SERVER_WARPS = 38;
    private static final int SLOT_CLOSE = 40;
    private static final int SLOT_PLAYER_WARPS = 42;

    public HubGui(CorthonCore plugin) {
        super(plugin, 5, MessageUtil.color(Lang.get("gui.hub.title")));
        fillBorder();

        ConfigManager config = plugin.getConfigManager();
        boolean multiverse = config.getTeleportMode() == ConfigManager.TeleportMode.MULTIVERSE;
        boolean selectorDisabled = plugin.getFeatureManager().isDisabled(FeatureManager.Feature.SELECTOR);

        for (HubItem item : selectorDisabled ? List.<HubItem>of() : config.getHubItems()) {
            List<String> lore = new ArrayList<>(item.lore());
            if (multiverse) {
                World world = Bukkit.getWorld(item.world());
                lore.add(world == null
                        ? Lang.get("gui.hub.world-missing")
                        : Lang.get("gui.hub.online", "count", world.getPlayers().size()));
            }
            lore.add(Lang.get("gui.hub.click-travel"));

            ItemStack icon = new ItemBuilder(item.icon()).name(item.name()).lore(lore).build();
            setButton(item.slot(), icon, (viewer, click) -> onHubItemClick(viewer, item, multiverse));
        }

        setButton(SLOT_SERVER_WARPS,
                new ItemBuilder(Material.NETHER_STAR)
                        .name(Lang.get("gui.hub.warps-name"))
                        .lore(List.of(Lang.get("gui.hub.warps-lore")))
                        .build(),
                (viewer, click) -> new ServerWarpGui(plugin).open(viewer));

        setButton(SLOT_CLOSE, closeButton(), (viewer, click) -> viewer.closeInventory());

        setButton(SLOT_PLAYER_WARPS,
                new ItemBuilder(Material.ENDER_EYE)
                        .name(Lang.get("gui.hub.pwarps-name"))
                        .lore(List.of(Lang.get("gui.hub.pwarps-lore")))
                        .build(),
                (viewer, click) -> plugin.getPlayerWarpManager().openGuiAsync(viewer, 0));
    }

    private void onHubItemClick(Player player, HubItem item, boolean multiverse) {
        if (multiverse) {
            World world = Bukkit.getWorld(item.world());
            if (world == null) {
                MessageUtil.send(player, "gui.hub.world-unavailable");
                return;
            }
            player.closeInventory();
            plugin.getTeleportManager().teleport(player, world.getSpawnLocation(), item.name());
        } else {
            if (item.server().isBlank()) {
                MessageUtil.send(player, "gui.hub.server-unset");
                return;
            }
            player.closeInventory();
            plugin.getTeleportManager().connect(player, item.server(), item.name());
        }
    }
}
