package me.duckmc;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SitDuck extends JavaPlugin implements Listener {

    private final Map<UUID, ArmorStand> sitting =
            new ConcurrentHashMap<>();

    private NamespacedKey sitKey;

    @Override
    public void onEnable() {
        sitKey = new NamespacedKey(this, "sitduck");

        Bukkit.getPluginManager().registerEvents(this, this);

        getLogger().info("SitDuck ativado!");
    }

    @Override
    public void onDisable() {
        for (ArmorStand stand : sitting.values()) {
            if (stand != null && stand.isValid()) {
                stand.remove();
            }
        }

        sitting.clear();
    }

    @Override
    public boolean onCommand(
            org.bukkit.command.CommandSender sender,
            org.bukkit.command.Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Apenas jogadores podem usar este comando.");
            return true;
        }

        if (sitting.containsKey(player.getUniqueId())) {
            levantar(player);
        } else {
            sentar(player);
        }

        return true;
    }

    private void sentar(Player player) {

        if (!player.isOnGround()
                || player.isInsideVehicle()
                || player.isFlying()
                || player.isInWater()
                || player.isInLava()
                || player.getVelocity().getY() > 0.05) {

            player.sendMessage("§cVocê precisa estar no chão para sentar!");
            return;
        }

        Location location = player.getLocation();

        Material ground = location.clone()
                .subtract(0, 0.1, 0)
                .getBlock()
                .getType();

        if (ground.isAir() || !ground.isSolid()) {
            player.sendMessage("§cVocê não pode sentar no ar!");
            return;
        }

        for (Entity entity : player.getNearbyEntities(0.8, 0.8, 0.8)) {

            if (entity instanceof ArmorStand stand
                    && stand.getPersistentDataContainer()
                    .has(sitKey, PersistentDataType.BYTE)) {

                player.sendMessage("§cNão pode sentar em outra pessoa!");
                return;
            }
        }

        ArmorStand stand = player.getWorld().spawn(
                location,
                ArmorStand.class,
                armorStand -> {
                    armorStand.setInvisible(true);
                    armorStand.setGravity(false);
                    armorStand.setMarker(true);
                    armorStand.setSmall(true);
                    armorStand.setBasePlate(false);
                    armorStand.setArms(false);
                    armorStand.setInvulnerable(true);
                    armorStand.setSilent(true);

                    armorStand.getPersistentDataContainer().set(
                            sitKey,
                            PersistentDataType.BYTE,
                            (byte) 1
                    );
                }
        );

        if (!stand.addPassenger(player)) {
            stand.remove();
            player.sendMessage("§cNão foi possível sentar!");
            return;
        }

        sitting.put(player.getUniqueId(), stand);

        player.sendMessage("§aVocê sentou! Use /sit para levantar.");
    }

    private void levantar(Player player) {

        ArmorStand stand = sitting.remove(player.getUniqueId());

        if (stand != null && stand.isValid()) {
            stand.removePassenger(player);
            stand.remove();
        }

        player.sendMessage("§eVocê levantou!");
    }

    @EventHandler
    public void onVehicleExit(VehicleExitEvent event) {

        if (!(event.getExited() instanceof Player player)) return;
        if (!(event.getVehicle() instanceof ArmorStand stand)) return;

        if (!stand.getPersistentDataContainer()
                .has(sitKey, PersistentDataType.BYTE)) return;

        sitting.remove(player.getUniqueId());

        Bukkit.getScheduler().runTask(this, () -> {
            if (stand.isValid()) {
                stand.remove();
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        ArmorStand stand = sitting.remove(player.getUniqueId());

        if (stand != null && stand.isValid()) {
            stand.remove();
        }
    }
}
