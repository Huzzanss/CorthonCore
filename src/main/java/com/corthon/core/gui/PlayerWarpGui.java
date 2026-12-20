package com.corthon.core.gui;

import com.corthon.core.CorthonCore;
import com.corthon.core.lang.Lang;
import com.corthon.core.managers.PlayerWarpManager;
import com.corthon.core.model.PlayerWarp;
import com.corthon.core.utils.ItemBuilder;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * Player Warps menu (6 rows). Slots 0-44 hold warps. The bottom row holds navigation:
 * 45 Prev | 47 Back | 49 Close | 51 Info | 53 Next.
 */
public final class PlayerWarpGui extends CorthonGui {

    private static final int SLOT_PREV = 45;
    private static final int SLOT_BACK = 47;
    private static final int SLOT_CLOSE = 49;
    private static final int SLOT_INFO = 51;
    private static final int SLOT_NEXT = 53;

    public PlayerWarpGui(CorthonCore plugin, int page, int totalPages, int totalWarps, List<PlayerWarp> warps) {
        super(plugin, 6, MessageUtil.color(Lang.get("gui.pwarps.title",
                "page", page + 1, "pages", totalPages)));
        fillRow(5);

        for (int i = 0; i < warps.size() && i < PlayerWarpManager.PAGE_SIZE; i++) {
            PlayerWarp warp = warps.get(i);
            ItemStack icon = new ItemBuilder(Material.PLAYER_HEAD)
                    .skull(Bukkit.getOfflinePlayer(warp.ownerUuid()))
                    .name("&d" + warp.displayName())
                    .lore(List.of(
                            Lang.get("gui.pwarp.owner", "owner", warp.ownerName()),
                            Lang.get("gui.pwarp.world", "world", warp.world()),
                            Lang.get("gui.pwarp.coords",
                                    "x", coord(warp.x()), "y", coord(warp.y()), "z", coord(warp.z())),
                            Lang.get("gui.pwarp.click-teleport")))
                    .build();
            setButton(i, icon, (viewer, click) ->
                    teleportToLocation(viewer, warp.toLocation(), warp.displayName()));
        }

        if (page > 0) {
            setButton(SLOT_PREV,
                    new ItemBuilder(Material.ARROW).name(Lang.get("gui.prev-page")).build(),
                    (viewer, click) -> plugin.getPlayerWarpManager().openGuiAsync(viewer, page - 1));
        } else {
            setItem(SLOT_PREV, disabled(Lang.get("gui.no-prev")));
        }

        setButton(SLOT_BACK, backButton(), (viewer, click) -> new HubGui(plugin).open(viewer));
        setButton(SLOT_CLOSE, closeButton(), (viewer, click) -> viewer.closeInventory());

        setItem(SLOT_INFO, new ItemBuilder(Material.BOOK)
                .name(Lang.get("gui.info"))
                .lore(List.of(
                        Lang.get("gui.info-total", "total", totalWarps),
                        Lang.get("gui.info-page", "page", page + 1, "pages", totalPages)))
                .build());

        if (page < totalPages - 1) {
            setButton(SLOT_NEXT,
                    new ItemBuilder(Material.ARROW).name(Lang.get("gui.next-page")).build(),
                    (viewer, click) -> plugin.getPlayerWarpManager().openGuiAsync(viewer, page + 1));
        } else {
            setItem(SLOT_NEXT, disabled(Lang.get("gui.no-next")));
        }
    }

    private static String coord(double value) {
        return String.format(Locale.ROOT, "%.0f", value);
    }

    private static ItemStack disabled(String name) {
        return new ItemBuilder(Material.GRAY_DYE).name(name).build();
    }
}
