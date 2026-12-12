package me.revon.spwan;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class RevonSpwan extends JavaPlugin implements CommandExecutor {
    Spawn spawn;
    private Teleports teleports;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        spawn = new Spawn(this);
        teleports = new Teleports(this);
        getServer().getPluginManager().registerEvents(teleports, this);
        getCommand("setspwan").setExecutor(this);
        getCommand("spwan").setExecutor(this);
        getLogger().info("RevonSpwan by RevonMC / HUMAN enabled.");
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (cmd.getName().equals("spwan") && a.length > 0 && a[0].equalsIgnoreCase("reload")) {
            if (!s.hasPermission("revonspwan.admin")) Text.send(s, "&cNo permission.");
            else { reloadConfig(); Text.send(s, "&aConfig reloaded."); }
            return true;
        }
        if (!(s instanceof Player p)) { Text.send(s, "&cPlayers only."); return true; }
        if (cmd.getName().equals("spwan")) { teleports.start(p); return true; }

        Location l = p.getLocation();
        String problem = Spawn.check(l);
        if (problem != null) {
            Text.send(p, "&cCannot set spawn here: {0}. Stand on solid ground.", Text.sc(problem));
            return true;
        }
        spawn.set(l);
        Text.send(p, "&aSpawn set at &f{0}", spawn.describe());
        return true;
    }
}
