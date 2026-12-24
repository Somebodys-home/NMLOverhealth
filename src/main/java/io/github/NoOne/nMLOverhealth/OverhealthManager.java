package io.github.NoOne.nMLOverhealth;

import io.github.NoOne.nMLPlayerStats.StatConfigManager;
import io.github.NoOne.nMLPlayerStats.statSystem.PlayerStat;
import io.github.NoOne.nMLPlayerStats.statSystem.StatChangeEvent;
import io.github.NoOne.nMLPlayerStats.statSystem.Stats;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class OverhealthManager {
    private NMLOverhealth nmlOverhealth;
    private StatConfigManager statConfigManager;
    private Map<UUID, Integer> pauseOverhealth = new HashMap<>();

    public OverhealthManager(NMLOverhealth nmlOverhealth) {
        this.nmlOverhealth = nmlOverhealth;
        statConfigManager = nmlOverhealth.getStatConfigManager();
    }

    public void overhealthTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    Stats stats = statConfigManager.getStats(player.getUniqueId());
                    double maxOverhealth = stats.getStatValue(PlayerStat.MAX_OVERHEALTH);
                    double overhealth = stats.getStatValue(PlayerStat.OVERHEALTH);

                    // every online player that has max overhealth > 0 and that isnt already full on overhealth regens 2/45th of their overhealth every second
                    // this regen is paused whenever they take damage
                    if (maxOverhealth > 0 && overhealth < maxOverhealth && !pauseOverhealth.containsKey(player.getUniqueId())) {
                        Bukkit.getPluginManager().callEvent(new StatChangeEvent(player, PlayerStat.OVERHEALTH, maxOverhealth / 600.0));
                    }
                }

                pauseOverhealth.replaceAll((_, integer) -> integer - 1);
                pauseOverhealth.entrySet().removeIf(entry -> entry.getValue() == 0);
            }
        }.runTaskTimer(nmlOverhealth, 0, 1);
    }

    // adds the player to the pause overhealth map for 60 ticks (3s)
    public void pauseOverhealthRegen(Player player) {
        pauseOverhealth.put(player.getUniqueId(), 40);
    }
}