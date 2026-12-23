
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

    private final Map<UUID, Boolean> jumpPressed = new HashMap<>();
    private final Map<UUID, Boolean> jumped = new HashMap<>();
    private final Map<UUID, Boolean> airborne = new HashMap<>();
    private final Map<UUID, Boolean> usedDoubleJump = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    private static final long COOLDOWN = 15_000L;

    public UpiorneTrampy(Main plugin) {
        this.trampyKey = new NamespacedKey(plugin, "upiorne_trampy");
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

        // Reagujemy tylko na nowe naciśnięcie spacji.
        if (!pressed || wasPressed) {
            return;
        }

        if (!hasTrampy(player)) {
            return;
        }

        // Gracz musi wcześniej wykonać zwykły skok.
        if (!jumped.getOrDefault(uuid, false)) {
            return;
        }

        // Double jump tylko raz przed lądowaniem.
        if (usedDoubleJump.getOrDefault(uuid, false)) {
            return;
        }

        long now = System.currentTimeMillis();
        long cooldownEnd = cooldowns.getOrDefault(uuid, 0L);

        if (now < cooldownEnd) {
            return;
        }

        // Wybicie do przodu i w górę.
        Vector direction = player.getLocation().getDirection();
        direction.setY(0);

        if (direction.lengthSquared() > 0) {
            direction.normalize();
        }

        direction.multiply(1.5);
        direction.setY(1.5);

        player.setVelocity(direction);

        cooldowns.put(uuid, now + COOLDOWN);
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

        // Reset po wylądowaniu.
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

        // Cooldown nie jest zapisywany po wyjściu z serwera.
        cooldowns.remove(uuid);
    }
}
