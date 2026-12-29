import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.plugin.java.JavaPlugin;

public class CreeperDia extends JavaPlugin {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        long ticks = Math.max(1, getConfig().getInt("segundos")) * 20L;
        getServer().getScheduler().runTaskTimer(this, this::intentar, ticks, ticks);
    }

    private void intentar() {
        for (Player p : getServer().getOnlinePlayers()) {
            World w = p.getWorld();
            if (w.getEnvironment() != World.Environment.NORMAL) continue;
            if (w.getDifficulty() == Difficulty.PEACEFUL) continue;
            if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) continue;
            if (w.getTime() >= 12300) continue; // solo de dia
            // Solo cuentan los creepers con cielo encima: los de las cuevas no
            long fuera = p.getLocation().getNearbyEntitiesByType(Creeper.class, 80).stream()
                    .filter(c -> c.getLocation().getBlock().getLightFromSky() > 0).count();
            if (fuera >= getConfig().getInt("maximo")) continue;

            for (int i = 0; i < 20; i++) {
                if (probar(w, p.getLocation())) break;
            }
        }
    }

    private boolean probar(World w, Location centro) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double angulo = r.nextDouble(Math.PI * 2);
        double dist = r.nextDouble(28, 64);
        int x = (int) Math.floor(centro.getX() + Math.cos(angulo) * dist);
        int z = (int) Math.floor(centro.getZ() + Math.sin(angulo) * dist);
        if (!w.isChunkLoaded(x >> 4, z >> 4)) return false;

        Block suelo = w.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING);
        // Solo bloques completos y opacos: nada de losas, hojas, botones ni cristal
        if (!suelo.getType().isOccluding()) return false;
        Block pies = suelo.getRelative(0, 1, 0);
        Block cabeza = suelo.getRelative(0, 2, 0);
        if (!pies.isPassable() || pies.isLiquid() || !cabeza.isPassable() || cabeza.isLiquid()) return false;
        if (Tag.BUTTONS.isTagged(pies.getType())) return false;

        Location sitio = pies.getLocation().add(0.5, 0, 0.5);
        if (!sitio.getNearbyPlayers(24).isEmpty()) return false;
        Entity creeper = w.spawnEntity(sitio, EntityType.CREEPER, SpawnReason.NATURAL);
        getLogger().info((creeper.isValid() ? "Creeper generado en " : "Bloqueado en ")
                + x + " " + sitio.getBlockY() + " " + z);
        return true;
    }
}
