
package pl.pykmcitems.plugin;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class UpiorneTrampy implements Listener {

    private final NamespacedKey trampyKey;
    private final ItemCooldownManager cooldownManager;

    private final Map<UUID, Boolean> jumpPressed = new HashMap<>();
    private final Map<UUID, Boolean> jumped = new HashMap<>();
    private final Map<UUID, Boolean> airborne = new HashMap<>();
    private final Map<UUID, Boolean> usedDoubleJump = new HashMap<>();

    private static final long COOLDOWN = 15_000L;
    private static final String COOLDOWN_ID = "trampy";
    private static final String DISPLAY_NAME = "&d&lUpiorne Trampy";

    public UpiorneTrampy(Main plugin, ItemCooldownManager cooldownManager) {
        this.trampyKey = new NamespacedKey(plugin, "upiorne_trampy");
        this.cooldownManager = cooldownManager;
    }

    public ItemStack createItem() {
        ItemStack item = new ItemStack(Material.NETHERITE_BOOTS);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName("§dUpiorne Trampy");
        meta.setLore(List.of(
                "",
                "§eGdy założone §7umożliwiają §adouble jump",
                "§7Cooldown: §e15s"
        ));

        meta.addEnchant(Enchantment.PROTECTION, 5, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);

        meta.setCustomModelData(3);

        meta.getPersistentDataContainer().set(
                trampyKey,
                PersistentDataType.BYTE,
                (byte) 1
        );

        item.setItemMeta(meta);
        return item;
    }

    private boolean hasTrampy(Player player) {
        ItemStack boots = player.getInventory().getBoots();

        if (boots == null || boots.getType() != Material.NETHERITE_BOOTS) {
            return false;
        }

        if (!boots.hasItemMeta()) {
            return false;
        }

        return boots.getItemMeta()
                .getPersistentDataContainer()
                .has(trampyKey, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onJump(PlayerJumpEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (hasTrampy(player)) {
            jumped.put(uuid, true);
        }
    }

    @EventHandler
    public void onPlayerInput(PlayerInputEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        boolean pressed = event.getInput().isJump();
        boolean wasPressed = jumpPressed.getOrDefault(uuid, false);

        jumpPressed.put(uuid, pressed);

        if (!pressed || wasPressed) {
            return;
        }

        if (!hasTrampy(player)) {
            return;
        }

        if (!jumped.getOrDefault(uuid, false)) {
            return;
        }

        if (usedDoubleJump.getOrDefault(uuid, false)) {
            return;
        }

        // Sprawdzenie cooldownu przez wspólny manager.
        if (cooldownManager.isOnCooldown(player, COOLDOWN_ID)) {
            return;
        }

        Vector direction = player.getLocation().getDirection();
        direction.setY(0);

        if (direction.lengthSquared() > 0) {
            direction.normalize();
        }

        direction.multiply(1.5);
        direction.setY(1.5);

        player.setVelocity(direction);

        // Zapis cooldownu i wyświetlenie go na scoreboardzie.
        cooldownManager.setCooldown(
                player,
                COOLDOWN_ID,
                DISPLAY_NAME,
                COOLDOWN
        );

        usedDoubleJump.put(uuid, true);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (!hasTrampy(player)) {
            jumped.remove(uuid);
            usedDoubleJump.remove(uuid);
            airborne.remove(uuid);
            return;
        }

        if (!player.isOnGround()) {
            airborne.put(uuid, true);
            return;
        }

        if (airborne.getOrDefault(uuid, false)) {
            airborne.put(uuid, false);
            jumped.remove(uuid);
            usedDoubleJump.remove(uuid);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();

        jumpPressed.remove(uuid);
        jumped.remove(uuid);
        airborne.remove(uuid);
        usedDoubleJump.remove(uuid);

        // Cooldown obsługuje ItemCooldownManager.
    }
}
