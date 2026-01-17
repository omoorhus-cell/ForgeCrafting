package org.tekkabyte.forgeCrafting.cmd;

import org.tekkabyte.forgeCrafting.station.CraftStation;
import org.tekkabyte.forgeCrafting.station.StationManager;
import org.tekkabyte.forgeCrafting.station.Requirement;
import org.tekkabyte.forgeCrafting.util.Keys;
import org.tekkabyte.forgeCrafting.util.Msg;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.*;

public class StationsCommand implements CommandExecutor {

    private final Plugin plugin;
    private final StationManager stations;

    public StationsCommand(Plugin plugin, StationManager stations) {
        this.plugin = plugin;
        this.stations = stations;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("craftstations.admin")) {
            Msg.send(plugin, sender, "noPermission");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(Msg.color("§7/stations wand <id>"));
            sender.sendMessage(Msg.color("§7/stations create <id>"));
            sender.sendMessage(Msg.color("§7/stations delete <id>"));
            sender.sendMessage(Msg.color("§7/stations setoutput <id> (hold item)"));
            sender.sendMessage(Msg.color("§7/stations addreq <id> <amount> (hold item)"));
            sender.sendMessage(Msg.color("§7/stations clearreq <id>"));
            sender.sendMessage(Msg.color("§7/stations list"));
            sender.sendMessage(Msg.color("§7/stations reload"));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "wand" -> {
                if (!(sender instanceof Player p)) return true;

                if (args.length < 2) {
                    sender.sendMessage(Msg.color("§cUsage: /stations wand <id>"));
                    return true;
                }

                String id = args[1];
                CraftStation st = stations.get(id);
                if (st == null) {
                    Msg.send(plugin, sender, "notFound", Map.of("id", id, "prefix", plugin.getConfig().getString("messages.prefix","")));
                    return true;
                }

                p.getInventory().addItem(makeWandFor(st.getId()));
                sender.sendMessage(Msg.color("§aGiven station wand for §b" + st.getId() + "§a."));
                return true;
            }

            case "create" -> {
                if (args.length < 2) return true;
                String id = args[1];
                if (stations.get(id) != null) {
                    sender.sendMessage(Msg.color("§cThat station already exists."));
                    return true;
                }
                stations.create(id);
                Msg.send(plugin, sender, "created", Map.of("id", id, "prefix", plugin.getConfig().getString("messages.prefix","")));
                return true;
            }

            case "delete" -> {
                if (args.length < 2) return true;
                String id = args[1];
                if (!stations.delete(id)) {
                    Msg.send(plugin, sender, "notFound", Map.of("id", id, "prefix", plugin.getConfig().getString("messages.prefix","")));
                    return true;
                }
                Msg.send(plugin, sender, "deleted", Map.of("id", id, "prefix", plugin.getConfig().getString("messages.prefix","")));
                return true;
            }

            case "setoutput" -> {
                if (!(sender instanceof Player p)) return true;
                if (args.length < 2) return true;
                String id = args[1];
                CraftStation st = stations.get(id);
                if (st == null) {
                    Msg.send(plugin, sender, "notFound", Map.of("id", id, "prefix", plugin.getConfig().getString("messages.prefix","")));
                    return true;
                }

                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand == null || hand.getType() == Material.AIR) {
                    Msg.send(plugin, sender, "needHoldItem");
                    return true;
                }

                st.setOutput(hand.clone());
                stations.saveStation(st);
                stations.respawn(st);

                Msg.send(plugin, sender, "outputSet", Map.of("id", st.getId(), "prefix", plugin.getConfig().getString("messages.prefix","")));
                return true;
            }

            case "addreq" -> {
                if (!(sender instanceof Player p)) return true;
                if (args.length < 3) return true;

                String id = args[1];
                int amt;
                try { amt = Integer.parseInt(args[2]); }
                catch (NumberFormatException ex) { sender.sendMessage(Msg.color("§cAmount must be a number.")); return true; }
                if (amt <= 0) { sender.sendMessage(Msg.color("§cAmount must be > 0.")); return true; }

                CraftStation st = stations.get(id);
                if (st == null) {
                    Msg.send(plugin, sender, "notFound", Map.of("id", id, "prefix", plugin.getConfig().getString("messages.prefix","")));
                    return true;
                }

                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand == null || hand.getType() == Material.AIR) {
                    Msg.send(plugin, sender, "needHoldItem");
                    return true;
                }

                st.getRequirements().add(new Requirement(hand.clone(), amt));
                stations.saveStation(st);
                stations.respawn(st);

                String name = displayName(hand);
                Msg.send(plugin, sender, "reqAdded", Map.of(
                        "id", st.getId(),
                        "amount", String.valueOf(amt),
                        "item", name,
                        "prefix", plugin.getConfig().getString("messages.prefix","")
                ));
                return true;
            }

            case "clearreq" -> {
                if (args.length < 2) return true;
                String id = args[1];
                CraftStation st = stations.get(id);
                if (st == null) {
                    Msg.send(plugin, sender, "notFound", Map.of("id", id, "prefix", plugin.getConfig().getString("messages.prefix","")));
                    return true;
                }
                st.getRequirements().clear();
                stations.saveStation(st);
                stations.respawn(st);
                sender.sendMessage(Msg.color("§aCleared requirements for §b" + st.getId()));
                return true;
            }

            case "list" -> {
                sender.sendMessage(Msg.color("§7Stations: §f" + String.join(", ", stations.all().stream().map(CraftStation::getId).toList())));
                return true;
            }

            case "reload" -> {
                plugin.reloadConfig();
                stations.despawnAllHolograms();
                stations.loadAll();
                stations.spawnAllHolograms();
                sender.sendMessage(Msg.color("§aReloaded ForgeCrafting."));
                return true;
            }
        }

        return true;
    }

    private ItemStack makeWandFor(String stationId) {
        ItemStack it = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = it.getItemMeta();

        meta.setDisplayName("§x§5§3§C§F§F§F§lCraft Wand §7(§f" + stationId + "§7)");
        meta.setLore(List.of(
                "§7Right-click a block to bind station:",
                "§f" + stationId,
                "§7(Updates hologram instantly)"
        ));

        meta.getPersistentDataContainer().set(Keys.WAND, PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer().set(Keys.WAND_STATION_ID, PersistentDataType.STRING, stationId.toLowerCase(Locale.ROOT));

        it.setItemMeta(meta);
        return it;
    }

    private String displayName(ItemStack it) {
        if (it == null) return "Unknown";
        if (it.hasItemMeta() && it.getItemMeta().hasDisplayName()) return it.getItemMeta().getDisplayName();
        return niceMaterial(it.getType().name());
    }

    private String niceMaterial(String enumName) {
        String name = enumName.toLowerCase(Locale.ROOT).replace('_', ' ');
        String[] parts = name.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}