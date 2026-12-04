package com.ccorp2002.smoothsailing.utils.claims;

import org.leralix.tan.data.territory.permission.ChunkPermissionType;
import org.leralix.tan.utils.gameplay.TerritoryUtil;
import org.leralix.tan.TownsAndNations;
import org.jetbrains.annotations.NotNull;
import org.leralix.tan.data.player.PlayerData;
import org.leralix.tan.data.player.ITanPlayer;
import org.leralix.tan.gui.scope.BrowseScope;
import org.leralix.tan.storage.stored.NationDataStorage;
import org.leralix.tan.storage.stored.RegionDataStorage;
import org.leralix.tan.storage.stored.TownDataStorage;
import org.leralix.tan.storage.stored.PlayerDataStorage;
import org.leralix.tan.api.internal.managers.ClaimManager;
import org.leralix.tan.listeners.ChunkListener;
import org.leralix.tan.data.territory.TerritoryData;
import org.leralix.tan.data.territory.TownData;
import org.leralix.tan.data.territory.RegionData;
import org.leralix.tan.data.territory.NationData;

import com.ccorp2002.smoothsailing.*;
import com.ccorp2002.smoothsailing.utils.*;
import com.ccorp2002.smoothsailing.nmsutils.*;
import com.ccorp2002.smoothsailing.detection.*;
import com.ccorp2002.smoothsailing.detection.*;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class TANInterface implements IClaimInterface {

    private final TownsAndNations PLUGIN;
    private final PlayerDataStorage PLAYERS;
    public static TANInterface INTERFACE;


    public TANInterface() {
        SmoothSailingPlugin.INSTANCE.getLogger().info("==================================================");
        SmoothSailingPlugin.INSTANCE.getLogger().info("Towns & Nations was found for Compatibility & Protections!");
        PLUGIN = TownsAndNations.getPlugin();
        PLAYERS = PLUGIN.getPlayerDataStorage();
        INTERFACE = this;
        SmoothSailingPlugin.INSTANCE.getLogger().info("==================================================");
    }

    @Override
    public String getConfigID() {
        return "tan";
    }

    public ITanPlayer getResident(OfflinePlayer player) {
        if (PLAYERS == null) return null;
        if (player == null) return null;
        return getResident(player.getUniqueId());
    }

    public ITanPlayer getResident(UUID uuid) {
        if (PLAYERS == null) return null;
        if (uuid == null) return null;
        try {
            return PLAYERS.get(uuid);
        } catch (Throwable thr) {}
        return null;
    }

    public boolean canBreakAt(Player player, Location loc) {
        boolean DESTROY = isWilderness(loc);
        if (player == null) DESTROY = false;
        if (loc == null) DESTROY = true;
        if (PLAYERS == null) DESTROY = true;
        else {
            DESTROY = ChunkListener.canPlayerDoAction(loc,player,ChunkPermissionType.BREAK_BLOCK);
        }
        if (DEBUG) SmoothSailingPlugin.INSTANCE.getLogger().warning(player.getName()+" CAN DESTROY/PILOT BLOCKS IN TOWN @ "+loc.toBlockLocation().toVector().toString()+"?: "+DESTROY);
        return DESTROY;
    }

    public boolean canBuildAt(Player player, Location loc) {
        boolean BUILD = isWilderness(loc);
        if (player == null) BUILD = false;
        if (loc == null) BUILD = true;
        if (PLAYERS == null) BUILD = true;
        else {
            BUILD = ChunkListener.canPlayerDoAction(loc,player,ChunkPermissionType.PLACE_BLOCK);
        }
        if (DEBUG) SmoothSailingPlugin.INSTANCE.getLogger().warning(player.getName()+" CAN BUILD BLOCKS IN TOWN @ "+loc.toBlockLocation().toVector().toString()+"?: "+BUILD);
        return BUILD;
    }

    public boolean canEnterAt(Player player, Location loc) {
        boolean CAN_ENTER = isWilderness(loc);
        if (player == null) CAN_ENTER = false;
        if (loc == null) CAN_ENTER = true;
        if (PLAYERS == null) CAN_ENTER = true;
        else {
            CAN_ENTER = ChunkListener.canPlayerDoAction(loc,player,ChunkPermissionType.INTERACT_DOOR);
        }
        if (DEBUG) SmoothSailingPlugin.INSTANCE.getLogger().warning(player.getName()+" CAN MOVE VEHICLE IN TOWN @ "+loc.toBlockLocation().toVector().toString()+"?: "+CAN_ENTER);
        return CAN_ENTER;
    }

    public boolean isWilderness(Location loc) {
        if (loc == null) return true;
        if (PLAYERS == null) return true;
        return TerritoryUtil.getTerritoryByLocation(loc) == null;
    }
}