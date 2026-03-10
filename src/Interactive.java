import java.awt.image.BufferedImage;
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
interface Item extends Interactive {
    /**
     * Use the item on the player.
     *
     * @param player The player using the item
     */
    public abstract void use(GameCharacter player);
}

/**
 * A special item that triggers game victory when used.
 */
final class SpecialItem implements Item {
    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    public void use(final GameCharacter player) {
        if (player != null) {
            onGameWon();
        }
    }

    private void onGameWon() {
        // Victory logic here
    }
}

/**
 * Base class for all potions.
 */
abstract class Potion implements Item {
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
    public final void use(final GameCharacter player) {
        if (player != null) {
            restore(player);
        }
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
abstract class Projectile implements Item {

    // ── Posizione logica (tile) ──────────────────────────────────────────────
    private int X, Y;

    public int getX()      { return X; }
    public void setX(int x){ this.X = x; }
    public int getY()      { return Y; }
    public void setY(int y){ this.Y = y; }

    // ── Dati statici (immutabili dopo la creazione) ───────────────────────────
    protected final int damage;
    protected final int range;
    protected final int speed;
    protected float degree = 0;

    public int   getDamage() { return damage; }
    public int   getRange()  { return range;  }
    public int   getSpeed()  { return speed;  }
    public float getDegree() { return degree; }
    public void  setDegree(float d) { this.degree = d; }

    // ── Stato di volo (scritto da ProjectileSystem) ───────────────────────────
    float visualX, visualY;       // posizione corrente in pixel
    float dirX,    dirY;          // direzione normalizzata
    float flightSpeed;            // pixel per frame (calcolato da ProjectileSystem)
    float maxDist;                // distanza massima in pixel
    float traveledDist;           // distanza percorsa finora

    public float getVisualX() { return visualX; }
    public float getVisualY() { return visualY; }
    public void  setVisualX(float v) { this.visualX = v; }
    public void  setVisualY(float v) { this.visualY = v; }


    // ── Sprite (opzionale, usato da sottoclassi) ──────────────────────────────
    private BufferedImage sprite;
    public BufferedImage getSprite()               { return sprite; }
    public void          setSprite(BufferedImage s){ this.sprite = s; }

    Projectile(final int damage, final int range, final int speed) {
        if (damage < 0 || range < 0 || speed < 0)
            throw new IllegalArgumentException("Projectile parameters cannot be negative");
        this.damage = damage;
        this.range  = range;
        this.speed  = speed;
    }

    /** Avanza posizione. Chiamato da ProjectileSystem ogni frame. */
    void updateFlight() {
        visualX      += dirX * flightSpeed;
        visualY      += dirY * flightSpeed;
        traveledDist += flightSpeed;
    }

    /** Vero quando il proiettile ha percorso la distanza massima. */
    boolean isExpired() { return traveledDist >= maxDist; }

    @Override
    public void use(GameCharacter player) {
        // Il lancio è gestito esclusivamente da AttackSystem → ProjectileSystem.spawnProjectile()
    }
}
class Arrow extends Projectile {

    public Arrow(int damage, int range, int speed) {
        super(damage, range, speed);
    }

    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            for(final Item item : player.getInventory().getItems()) {
                if (item instanceof Bow bow) {
                    bow.increaseAmmo(1);
                    return; // Ritorna subito dopo aver aumentato l'ammo
                }
            }
             // Se non troviamo un arco, aggiungiamo la freccia all'inventario (opzionale)
        }
    }

    @Override
    public void use(final GameCharacter player) {
        // no-op: il lancio è gestito da AttackSystem → ProjectileSystem.spawnProjectile()
    }
}
abstract class Spell extends Projectile{
    private final int manaCost;
    protected Spell(final int manaCost,final int damage, final int range, final int speed) {
        super(damage, range, speed);
        if ( manaCost < 0 ) {
            throw new IllegalArgumentException("Spell parameters cannot be negative");
        }


        this.manaCost = manaCost;
    }
    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }
    @Override
    public void use(final GameCharacter player) {
        // no-op: gestito da AttackSystem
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
    private static final int DAMAGE = 35;
    private static final int MANA_COST = 20;
    private static final int RANGE = 5;
    private static final int SPEED = 1;

    public Fireball() {
        super(MANA_COST, DAMAGE, RANGE, SPEED);
    }

    /**
     * Il lancio vero avviene in AttackSystem.attackFromPlayer() → projectileSystem.spawnSpell().
     * Questo metodo rimane no-op per evitare doppio consumo di mana.
     */
    @Override
    public void use(final GameCharacter player) {
        // no-op: il lancio e il consumo mana sono gestiti da AttackSystem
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
        super(MANA_COST, DAMAGE, RANGE, SPEED);
    }

    /**
     * Il lancio vero avviene in AttackSystem.attackFromPlayer() → projectileSystem.spawnSpell().
     * Questo metodo rimane no-op per evitare doppio consumo di mana.
     */
    @Override
    public void use(final GameCharacter player) {
        // no-op: il lancio e il consumo mana sono gestiti da AttackSystem
    }
}

/**
 * Base class for all weapons.
 */
abstract class Weapon implements Item {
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
    public void use(final GameCharacter player) {
    }
}

/**
 * Bow weapon with ammunition system.
 */
final class Bow extends Weapon {
    private static final int DAMAGE = 10;
    private static final int RANGE = 8;
    private static final int SPEED = 2;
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

    /** Crea una freccia che eredita damage, range e speed da questo arco. */
    public Arrow createArrow() {
        return new Arrow(getDamage(), getRange(), getSpeed());
    }

    @Override
    public void interact(final GameCharacter player) {
        if (player != null) {
            player.getInventory().addItem(this);
        }
    }

    @Override
    public void use(final GameCharacter player) {
        if (player != null && hasAmmo()) {
            decreaseAmmo(1);
            // Bow attack logic
        }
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
