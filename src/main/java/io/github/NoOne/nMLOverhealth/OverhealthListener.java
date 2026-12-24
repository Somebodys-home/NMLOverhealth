package io.github.NoOne.nMLOverhealth;

import io.github.NoOne.nMLPlayerStats.StatConfigManager;
import io.github.NoOne.nMLPlayerStats.statSystem.PlayerStat;
import io.github.NoOne.nMLPlayerStats.statSystem.ResetStatsEvent;
import io.github.NoOne.nMLPlayerStats.statSystem.StatChangeEvent;
import io.github.NoOne.nMLPlayerStats.statSystem.Stats;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.scheduler.BukkitRunnable;

public class OverhealthListener implements Listener {
    private NMLOverhealth nmlOverhealth;
    private StatConfigManager statConfigManager;
    private OverhealthManager overhealthManager;

    public OverhealthListener(NMLOverhealth nmlOverhealth) {
        this.nmlOverhealth = nmlOverhealth;
        this.statConfigManager = nmlOverhealth.getStatConfigManager();
        this.overhealthManager = nmlOverhealth.getOverhealthManager();
    }

    @EventHandler (priority = EventPriority.HIGHEST)
    public void onStatChange(StatChangeEvent event) {
        Player player = event.getPlayer();
        Stats stats = statConfigManager.getStats(player.getUniqueId());
        double overhealth = stats.getStatValue(PlayerStat.OVERHEALTH);
        double maxOverhealth = stats.getStatValue(PlayerStat.MAX_OVERHEALTH);

        if (event.getStat() == PlayerStat.OVERHEALTH) { // to make sure change in overhealth doesn't make it go above max overhealth or below 0
            if (overhealth + event.getChange() > maxOverhealth) {
                event.setChange(maxOverhealth - overhealth);
            } else if (overhealth + event.getChange() < 0) {
                event.setChange(-overhealth);
            }
        } else if (event.getStat() == PlayerStat.MAX_OVERHEALTH) { // when changing the max overhealth, check if the current overhealth would exceed the cap
            if (overhealth > maxOverhealth + event.getChange()) {
                Bukkit.getPluginManager().callEvent(new StatChangeEvent(player, PlayerStat.OVERHEALTH, (maxOverhealth + event.getChange()) - overhealth));
            }
        }
    }

    @EventHandler (priority = EventPriority.MONITOR)
    public void updateOverhealthVisually(StatChangeEvent event) {
        Player player = event.getPlayer();
        Stats stats = statConfigManager.getStats(player.getUniqueId());
        PlayerStat stat = event.getStat();

        switch (stat) {
            case MAX_OVERHEALTH -> {
                double maxOverhealth = stats.getStatValue(PlayerStat.MAX_OVERHEALTH);

                player.getAttribute(Attribute.MAX_ABSORPTION).setBaseValue(maxOverhealth);

                // cap internal absorption amount to the max just in case internally it doesnt get updated
                if (player.getAbsorptionAmount() > maxOverhealth) {
                    player.setAbsorptionAmount(maxOverhealth);
                }
            }
            case OVERHEALTH -> {
                double visibleOverhealth = Math.round(stats.getStatValue(PlayerStat.OVERHEALTH));

                // Update the current visible overhealth
                if (visibleOverhealth >= 0 && Double.isFinite(visibleOverhealth)) {
                    player.setAbsorptionAmount(visibleOverhealth);
                }
            }
        }
    }

    @EventHandler (priority = EventPriority.MONITOR)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && !event.isCancelled()) {
            overhealthManager.pauseOverhealthRegen(player);

            // have to delay the code a tick to catch up with what the player's absorption actually is
            new BukkitRunnable() {
                @Override
                public void run() {
                    // don't call the event to update the stsat cuz the player alr got their absorption updated when taking damage
                    statConfigManager.getStats(player.getUniqueId()).setStat(PlayerStat.OVERHEALTH, player.getAbsorptionAmount());
                }
            }.runTaskLater(nmlOverhealth, 1);
        }
    }

    @EventHandler
    public void resetOverhealth(ResetStatsEvent event) {
        Player player = event.getPlayer();
        player.setAbsorptionAmount(0);
    }
}