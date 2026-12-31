package pl.vanish;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Particle;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class VanishPlugin extends JavaPlugin implements Listener {

    private final Set<UUID> vanished = new HashSet<>();

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        for (UUID id : vanished) {
            Player p = getServer().getPlayer(id);
            if (p != null) p.removePotionEffect(PotionEffectType.INVISIBILITY);
        }
    }

    private void invisible(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY,
                PotionEffect.INFINITE_DURATION, 0, false, false));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        boolean hide = !vanished.remove(p.getUniqueId());
        if (hide) vanished.add(p.getUniqueId());

        for (Player other : getServer().getOnlinePlayers()) {
            if (other.equals(p) || other.hasPermission("vanish.see")) continue;
            if (hide) other.hidePlayer(this, p);
            else other.showPlayer(this, p);
        }
        if (hide) invisible(p);
        else p.removePotionEffect(PotionEffectType.INVISIBILITY);
        // czasteczki lawy przy znikaniu i pojawianiu
        p.getWorld().spawnParticle(Particle.LAVA, p.getLocation().add(0, 1, 0), 60, 0.4, 0.8, 0.4);
        p.sendMessage(Component.text(hide ? "Vanish włączony" : "Vanish wyłączony",
                hide ? NamedTextColor.GREEN : NamedTextColor.RED));
        return true;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!p.hasPermission("vanish.see")) {
            for (UUID id : vanished) {
                Player hidden = getServer().getPlayer(id);
                if (hidden != null) p.hidePlayer(this, hidden);
            }
        }
        if (vanished.contains(p.getUniqueId())) {
            e.joinMessage(null);
            invisible(p);
            for (Player other : getServer().getOnlinePlayers()) {
                if (!other.equals(p) && !other.hasPermission("vanish.see")) other.hidePlayer(this, p);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent e) {
        if (!vanished.contains(e.getPlayer().getUniqueId())) return;
        e.quitMessage(null);
        e.getPlayer().removePotionEffect(PotionEffectType.INVISIBILITY);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent e) {
        if (e.getTarget() != null && vanished.contains(e.getTarget().getUniqueId())) e.setCancelled(true);
    }
}
