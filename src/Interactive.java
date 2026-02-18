import java.util.ArrayList;
import java.util.List;

/**
 * Interface for interactive objects in the game.
 */
interface Interactive {
    void interact(GameCharacter player);
}

/**
 * Base class for all items in the game.
 */
abstract class Item implements Interactive {
    /**
     * Use the item on the player.
     * @param player The player using the item
     * @return true if the item was successfully used, false otherwise
     */
    public abstract boolean use(GameCharacter player);
}

/**
 * A special item that triggers game victory when used.
 */
final class SpecialItem extends Item {
    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    public boolean use(final GameCharacter player) {
        if (player != null) {
            onGameWon();
            return true;
        }
        return false;
    }

    private void onGameWon() {
        // Victory logic here
    }
}

/**
 * Base class for all potions.
 */
abstract class Potion extends Item {
    private int restoreAmount;

    protected Potion(final int restoreAmount) {
        if (restoreAmount < 0) {
            throw new IllegalArgumentException("Restore amount cannot be negative");
        }
        this.restoreAmount = restoreAmount;
    }

    public int getRestoreAmount() {
        return restoreAmount;
    }

    protected void setRestoreAmount(final int amount) {
        if (amount > 0) {
            this.restoreAmount = amount;
        }
    }

    /**
     * Restore player's stats (health or mana).
     * @param player The player to restore
     */
    protected abstract void restore(GameCharacter player);

    @Override
    public final boolean use(final GameCharacter player) {
        if (player != null) {
            restore(player);
            return true;
        }
        return false;
    }
}

/**
 * Health potion that restores player health.
 */
final class HealthPotion extends Potion {
    private static final int RESTORE_AMOUNT = 50;

    HealthPotion() {
        super(RESTORE_AMOUNT);
    }

    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    protected void restore(final GameCharacter player) {
        final int currentHealth = player.getHealth();
        final int maxHealth = player.getMaxHealth();

        if (currentHealth < maxHealth) {
            final int newHealth = Math.min(currentHealth + getRestoreAmount(), maxHealth);
            player.setHealth(newHealth);
        }
    }
}

/**
 * Mana potion that restores player mana.
 */
final class ManaPotion extends Potion {
    private static final int RESTORE_AMOUNT = 30;

    ManaPotion() {
        super(RESTORE_AMOUNT);
    }

    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    protected void restore(final GameCharacter player) {
        final int currentMana = player.getMana();
        final int maxMana = player.getMaxMana();

        if (currentMana < maxMana) {
            final int newMana = Math.min(currentMana + getRestoreAmount(), maxMana);
            player.setMana(newMana);
        }
    }
}

/**
 * Base class for all spells.
 */
abstract class Spell extends Item {
    private final int damage;
    private final int manaCost;
    private final int range;
    private final int speed;

    protected Spell(final int damage, final int manaCost, final int range, final int speed) {
        if (damage < 0 || manaCost < 0 || range < 0 || speed < 0) {
            throw new IllegalArgumentException("Spell parameters cannot be negative");
        }
        this.damage = damage;
        this.manaCost = manaCost;
        this.range = range;
        this.speed = speed;
    }

    public final int getDamage() {
        return damage;
    }

    public final int getManaCost() {
        return manaCost;
    }

    public final int getRange() {
        return range;
    }

    public final int getSpeed() {
        return speed;
    }

    /**
     * Check if player has enough mana to cast the spell.
     * @param player The player casting the spell
     * @return true if player has enough mana
     */
    protected final boolean canCast(final GameCharacter player) {
        return player != null && player.getMana() >= manaCost;
    }

    /**
     * Consume mana when casting the spell.
     * @param player The player casting the spell
     */
    protected final void consumeMana(final GameCharacter player) {
        if (player != null) {
            player.reduceMana(manaCost);
        }
    }
}

/**
 * Fireball spell.
 */
final class Fireball extends Spell {
    private static final int DAMAGE = 40;
    private static final int MANA_COST = 20;
    private static final int RANGE = 5;
    private static final int SPEED = 3;

    public Fireball() {
        super(DAMAGE, MANA_COST, RANGE, SPEED);
    }

    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    public boolean use(final GameCharacter player) {
        if (canCast(player)) {
            consumeMana(player);
            // Cast fireball logic
            return true;
        }
        return false;
    }
}

/**
 * Storm Strike spell.
 */
final class StormStrike extends Spell {
    private static final int DAMAGE = 60;
    private static final int MANA_COST = 35;
    private static final int RANGE = 4;
    private static final int SPEED = 2;

    public StormStrike() {
        super(DAMAGE, MANA_COST, RANGE, SPEED);
    }

    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    public boolean use(final GameCharacter player) {
        if (canCast(player)) {
            consumeMana(player);
            // Cast storm strike logic
            return true;
        }
        return false;
    }
}

/**
 * Base class for all weapons.
 */
abstract class Weapon extends Item {
    private final int damage;
    private final int range;
    private final int speed;

    protected Weapon(final int damage, final int range, final int speed) {
        if (damage < 0 || range < 0 || speed < 0) {
            throw new IllegalArgumentException("Weapon parameters cannot be negative");
        }
        this.damage = damage;
        this.range = range;
        this.speed = speed;
    }

    public final int getDamage() {
        return damage;
    }

    public final int getRange() {
        return range;
    }

    public final int getSpeed() {
        return speed;
    }
}

/**
 * Sword weapon.
 */
final class Sword extends Weapon {
    private static final int DAMAGE = 30;
    private static final int RANGE = 2;
    private static final int SPEED = 5;

    public Sword() {
        super(DAMAGE, RANGE, SPEED);
    }

    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    public boolean use(final GameCharacter player) {
        return true;
    }
}

/**
 * Bow weapon with ammunition system.
 */
final class Bow extends Weapon {
    private static final int DAMAGE = 25;
    private static final int RANGE = 4;
    private static final int SPEED = 4;
    private static final int DEFAULT_AMMO = 20;

    private int ammoCapacity;

    public Bow() {
        super(DAMAGE, RANGE, SPEED);
        this.ammoCapacity = DEFAULT_AMMO;
    }

    public int getAmmoCapacity() {
        return ammoCapacity;
    }

    public void increaseAmmo(final int amount) {
        if (amount > 0) {
            this.ammoCapacity += amount;
        }
    }

    public void decreaseAmmo(final int amount) {
        if (amount > 0 && this.ammoCapacity >= amount) {
            this.ammoCapacity -= amount;
        }
    }

    public boolean hasAmmo() {
        return ammoCapacity > 0;
    }

    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    public boolean use(final GameCharacter player) {
        if (player != null && hasAmmo()) {
            decreaseAmmo(1);
            // Bow attack logic
            return true;
        }
        return false;
    }
}

/**
 * Factory Pattern for Item creation.
 */
final class ItemFactory {
    private ItemFactory() {
        // Private constructor to prevent instantiation
    }

    public static Item createItem(final String type) {
        return switch (type) {
            case "HealthPotion" -> new HealthPotion();
            case "ManaPotion" -> new ManaPotion();
            case "SpecialItem" -> new SpecialItem();
            case "Fireball" -> new Fireball();
            case "StormStrike" -> new StormStrike();
            case "Sword" -> new Sword();
            case "Bow" -> new Bow();
            default -> throw new IllegalArgumentException("Unknown item type: " + type);
        };
    }
}

/**
 * Player inventory system.
 */
final class Inventory {
    private static final int MAX_SIZE = 4;

    private final List<Item> items;
    private boolean isFull;
    private Item currentlyEquipped;

    public Inventory() {
        this.items = new ArrayList<>();
        this.isFull = false;
        this.currentlyEquipped = null;
    }

    public void addItem(final Item item) {
        System.out.println("[DEBUG] Inventory.addItem() chiamato - Item: " + (item != null ? item.getClass().getSimpleName() : "null") + ", isFull: " + isFull);
        if (item != null && !isFull) {
            items.add(item);
            System.out.println("[DEBUG] Inventory: Item aggiunto! Totale items: " + items.size());
            if (items.size() >= MAX_SIZE) {
                isFull = true;
                System.out.println("[DEBUG] Inventory: Inventario ora pieno");
            }
            // Auto-equip first item
            if (currentlyEquipped == null) {
                currentlyEquipped = item;
                System.out.println("[DEBUG] Inventory: Item equipaggiato automaticamente: " + item.getClass().getSimpleName());
            }
        } else {
            System.out.println("[DEBUG] Inventory: Item NON aggiunto - Item null: " + (item == null) + ", isFull: " + isFull);
        }
    }

    public void removeItem(final Item item) {
        if (item != null) {
            items.remove(item);
            isFull = false;

            // If removed item was equipped, equip next available
            if (currentlyEquipped == item) {
                currentlyEquipped = items.isEmpty() ? null : items.get(0);
            }
        }
    }

    public void switchEquippedItem() {
        if (!items.isEmpty()) {
            final int currentIndex = items.indexOf(currentlyEquipped);
            final int nextIndex = (currentIndex + 1) % items.size();
            currentlyEquipped = items.get(nextIndex);
        }
    }

    public void useEquippedItem(final GameCharacter player) {
        if (currentlyEquipped != null && player != null) {
            currentlyEquipped.use(player);

            // Remove consumable items after use
            if (currentlyEquipped instanceof Potion) {
                removeItem(currentlyEquipped);
            }
        }
    }

    public Item getCurrentlyEquipped() {
        return currentlyEquipped;
    }

    public boolean isFull() {
        return isFull;
    }

    public List<Item> getItems() {
        return new ArrayList<>(items); // Defensive copy
    }
}
