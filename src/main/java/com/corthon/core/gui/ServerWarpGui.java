package com.corthon.core.gui;

import com.corthon.core.CorthonCore;
import com.corthon.core.lang.Lang;
import com.corthon.core.model.ServerWarp;
import com.corthon.core.utils.ItemBuilder;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Server Warps menu (5 rows). Warps come from config.yml.
 */
public final class ServerWarpGui extends CorthonGui {

    private static final int SLOT_BACK = 38;
    private static final int SLOT_CLOSE = 40;

    public ServerWarpGui(CorthonCore plugin) {
        super(plugin, 5, MessageUtil.color(Lang.get("gui.warps.title")));
        fillBorder();

        for (ServerWarp warp : plugin.getConfigManager().getServerWarps()) {
            List<String> lore = new ArrayList<>(warp.lore());
            lore.add(warp.toLocation() == null
                    ? Lang.get("gui.warp.world-missing")
                    : Lang.get("gui.warp.click-teleport"));

            ItemStack icon = new ItemBuilder(warp.icon()).name(warp.name()).lore(lore).build();
            setButton(warp.slot(), icon,
                    (viewer, click) -> teleportToLocation(viewer, warp.toLocation(), warp.name()));
        }

        setButton(SLOT_BACK, backButton(), (viewer, click) -> new HubGui(plugin).open(viewer));
        setButton(SLOT_CLOSE, closeButton(), (viewer, click) -> viewer.closeInventory());
    }
}
