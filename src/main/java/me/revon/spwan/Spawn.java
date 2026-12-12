package me.revon.spwan;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.EnumSet;
import java.util.Set;

final class Spawn {
    private static final Set<Material> BAD = EnumSet.of(Material.FIRE, Material.SOUL_FIRE, Material.LAVA,
            Material.CACTUS, Material.MAGMA_BLOCK, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE, Material.POWDER_SNOW, Material.COBWEB,
            Material.POINTED_DRIPSTONE);

    private final RevonSpwan plugin;
    private final File file;
    private String world;
    private double x, y, z;
    private float yaw, pitch;

    Spawn(RevonSpwan plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "spawn.yml");
        if (file.exists()) {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
            world = y.getString("world");
            this.x = y.getDouble("x"); this.y = y.getDouble("y"); this.z = y.getDouble("z");
            yaw = (float) y.getDouble("yaw"); pitch = (float) y.getDouble("pitch");
        }
    }

    boolean isSet() { return world != null; }

    void set(Location l) {
        world = l.getWorld().getName();
        x = l.getX(); y = l.getY(); z = l.getZ(); yaw = l.getYaw(); pitch = l.getPitch();
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("world", world); cfg.set("x", x); cfg.set("y", y); cfg.set("z", z);
        cfg.set("yaw", yaw); cfg.set("pitch", pitch);
        try {
            plugin.getDataFolder().mkdirs();
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save spawn.yml: " + e.getMessage());
        }
    }

    /** Returns a safe location for the saved spawn (searching nearby if it became unsafe), or null. */
    Location resolve() {
        if (!isSet()) return null;
        World w = Bukkit.getWorld(world);
        if (w == null) return null;
        Location base = new Location(w, x, y, z, yaw, pitch);
        if (check(base) == null) return base;
        for (int d = 1; d <= 12; d++) {
            for (int s : new int[]{d, -d}) {
                Location t = base.clone();
                t.setY(base.getBlockY() + s);
                if (check(t) == null) return t;
            }
        }
        if (w.getEnvironment() != World.Environment.NETHER) {
            Location t = base.clone();
            t.setY(w.getHighestBlockYAt(base) + 1);
            if (check(t) == null) return t;
        }
        return null;
    }

    /** null = safe, otherwise the reason it is not. */
    static String check(Location l) {
        World w = l.getWorld();
        if (w == null) return "world is not loaded";
        int by = l.getBlockY();
        int top = w.getEnvironment() == World.Environment.NETHER ? 126 : w.getMaxHeight() - 2;
        if (by <= w.getMinHeight()) return "too low, that is the void";
        if (by > top) return "too high, that is above the map";
        if (!w.getWorldBorder().isInside(l)) return "outside the world border";

        Block feet = l.getBlock();
        boolean partial = !feet.isPassable(); // standing on a slab, carpet, etc.
        if (partial && l.getY() - by <= 0) return "inside a block";
        Block ground = partial ? feet : feet.getRelative(BlockFace.DOWN);
        Block body = partial ? feet.getRelative(BlockFace.UP) : feet;
        Block head = body.getRelative(BlockFace.UP);
        for (Block b : new Block[]{body, head}) {
            if (!b.isPassable() || b.isLiquid() || BAD.contains(b.getType())) return "blocked or dangerous";
        }
        if (ground.isLiquid() || ground.isPassable() || BAD.contains(ground.getType()))
            return "no solid ground below (sky, void or liquid)";
        return null;
    }

    String describe() {
        return world + " " + Math.round(x) + " " + Math.round(y) + " " + Math.round(z);
    }
}
