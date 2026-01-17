package org.tekkabyte.forgeCrafting.util;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Map;

public final class Msg {
    private Msg() {}

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public static String fmt(String s, Map<String, String> ph) {
        String out = s;
        for (var e : ph.entrySet()) out = out.replace("{" + e.getKey() + "}", e.getValue());
        return out;
    }

    public static void send(Plugin plugin, CommandSender sender, String key, Map<String, String> ph) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String raw = plugin.getConfig().getString("messages." + key, key);
        raw = raw.replace("{prefix}", prefix);
        sender.sendMessage(color(fmt(raw, ph)));
    }

    public static void send(Plugin plugin, CommandSender sender, String key) {
        send(plugin, sender, key, Map.of());
    }

    public static void tell(Player p, String msg) {
        p.sendMessage(color(msg));
    }
}