package me.revon.spwan;

import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.scheduler.BukkitTask;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class Teleports implements Listener {
    private final RevonSpwan plugin;
    private final Map<UUID, BukkitTask> pending = new HashMap<>();

    Teleports(RevonSpwan plugin) { this.plugin = plugin; }

    void start(Player p) {
        if (pending.containsKey(p.getUniqueId())) { Text.send(p, "&cAlready teleporting."); return; }
        if (plugin.spawn.resolve() == null) { Text.send(p, "&cSpawn is not set or has no safe spot. Contact staff."); return; }
        int delay = plugin.getConfig().getInt("delay-seconds", 5);
        if (delay <= 0 || p.hasPermission("revonspwan.bypass")) { go(p); return; }
        int[] left = {delay};
        UUID id = p.getUniqueId();
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (!p.isOnline()) { stop(id); return; }
            if (left[0] <= 0) { stop(id); go(p); return; }
            tick(p, delay, left[0]--);
        }, 0L, 20L);
        pending.put(id, task);
    }

    private void stop(UUID id) {
        BukkitTask t = pending.remove(id);
        if (t != null) t.cancel();
    }

    private void tick(Player p, int delay, int remaining) {
        StringBuilder nums = new StringBuilder();
        for (int n = delay; n >= 1; n--) {
            nums.append(n > remaining ? "&8" : n == remaining ? "&e&l" : "&7").append(n).append(n > 1 ? " " : "");
        }
        p.showTitle(Title.title(Text.c(Text.sc("&6&lRevon Spwan")),
                Text.c(Text.sc("&7Teleport after ") + nums),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(1100), Duration.ZERO)));
        if (plugin.getConfig().getBoolean("show-credits", true))
            p.sendActionBar(Text.c(Text.sc("&6RevonMC &8/ &eHUMAN")));
        float pitch = (float) Math.min(2.0, plugin.getConfig().getDouble("pitch-start", 0.5)
                + plugin.getConfig().getDouble("pitch-step", 0.15) * (delay - remaining));
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, pitch);
    }

    private void go(Player p) {
        Location dest = plugin.spawn.resolve(); // re-checked at the last moment
        if (dest == null) { Text.send(p, "&cNo safe spawn available. Contact staff."); return; }
        p.teleportAsync(dest).thenAccept(ok -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!ok || !p.isOnline()) return;
            p.showTitle(Title.title(Text.c(Text.sc("&6&lRevon Spwan")), Text.c(Text.sc("&aTeleported")),
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(1200), Duration.ofMillis(300))));
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        }));
    }

    private void cancel(Player p, String reason) {
        BukkitTask t = pending.remove(p.getUniqueId());
        if (t == null) return;
        t.cancel();
        p.clearTitle();
        if (reason != null) Text.send(p, reason);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (pending.isEmpty() || !e.hasChangedBlock() || !plugin.getConfig().getBoolean("cancel-on-move", true)) return;
        cancel(e.getPlayer(), "&cTeleport cancelled, you moved.");
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (pending.isEmpty() || !(e.getEntity() instanceof Player p) || !plugin.getConfig().getBoolean("cancel-on-damage", true)) return;
        cancel(p, "&cTeleport cancelled, you took damage.");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { cancel(e.getPlayer(), null); }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        if (!plugin.getConfig().getBoolean("respawn-on-death", true)) return;
        if (plugin.getConfig().getBoolean("respect-bed", false) && (e.isBedSpawn() || e.isAnchorSpawn())) return;
        Location l = plugin.spawn.resolve();
        if (l != null) e.setRespawnLocation(l);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        String mode = plugin.getConfig().getString("teleport-on-join", "always");
        Player p = e.getPlayer();
        if (mode.equalsIgnoreCase("off") || (mode.equalsIgnoreCase("first") && p.hasPlayedBefore())) return;
        Location l = plugin.spawn.resolve();
        if (l != null) p.teleportAsync(l);
    }
}
