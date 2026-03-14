import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

interface Interactive {
    void interact(GameCharacter player);
}

interface Item extends Interactive {
    void use(GameCharacter player);
}

final class SpecialItem implements Item {
    @Override public void interact(GameCharacter player) { if (player != null) player.getInventory().addItem(this); }
    @Override public void use(GameCharacter player)      { player.setVictory(); }
}

abstract class Potion implements Item {
    private final int restoreAmount;

    protected Potion(int restoreAmount) {
        if (restoreAmount < 0) throw new IllegalArgumentException("Restore amount cannot be negative");
        this.restoreAmount = restoreAmount;
    }

    public int getRestoreAmount() { return restoreAmount; }

    protected abstract void restore(GameCharacter player);

    @Override public final void use(GameCharacter player) { if (player != null) restore(player); }
}

final class HealthPotion extends Potion {
    HealthPotion() { super(50); }

    @Override public void interact(GameCharacter player) { if (player != null) player.getInventory().addItem(this); }

    @Override
    protected void restore(GameCharacter player) {
        player.setHealth(Math.min(player.getHealth() + getRestoreAmount(), player.getMaxHealth()));
    }
}

final class ManaPotion extends Potion {
    ManaPotion() { super(30); }

    @Override public void interact(GameCharacter player) { if (player != null) player.getInventory().addItem(this); }

    @Override
    protected void restore(GameCharacter player) {
        player.setMana(Math.min(player.getMana() + getRestoreAmount(), player.getMaxMana()));
    }
}

abstract class Projectile implements Item {
    private int X, Y;
    public int getX()       { return X; }
    public void setX(int x) { X = x; }
    public int getY()       { return Y; }
    public void setY(int y) { Y = y; }
    Entity caster;
    public Entity getCaster() { return caster; }
    public void setCaster(Entity caster) { this.caster = caster; }

    protected final int damage, range, speed;
    public int getDamage() { return damage; }
    public int getRange()  { return range; }
    public int getSpeed()  { return speed; }

    float visualX, visualY;
    float dirX, dirY;
    float flightSpeed, maxDist, traveledDist;

    public float getVisualX() { return visualX; }
    public float getVisualY() { return visualY; }

    private BufferedImage sprite;
    public BufferedImage getSprite()                { return sprite; }
    public void setSprite(BufferedImage s)          { sprite = s; }

    Projectile(int damage, int range, int speed) {
        if (damage < 0 || range < 0 || speed < 0)
            throw new IllegalArgumentException("Projectile parameters cannot be negative");
        this.damage = damage;
        this.range  = range;
        this.speed  = speed;
    }

    void updateFlight() {
        visualX      += dirX * flightSpeed;
        visualY      += dirY * flightSpeed;
        traveledDist += flightSpeed;
    }

    boolean isExpired() { return traveledDist >= maxDist; }

    @Override public void use(GameCharacter player) {}
}

class Arrow extends Projectile {
    Arrow(int damage, int range, int speed) { super(damage, range, speed); }

    @Override
    public void interact(GameCharacter player) {
        if (player == null) return;
        for (Item item : player.getInventory().getItems()) {
            if (item instanceof Bow bow) { bow.increaseAmmo(1); return; }
        }
    }

    @Override public void use(GameCharacter player) {}
}

abstract class Spell extends Projectile {
    private final int manaCost;

    protected Spell(int manaCost, int damage, int range, int speed) {
        super(damage, range, speed);
        if (manaCost < 0) throw new IllegalArgumentException("Spell parameters cannot be negative");
        this.manaCost = manaCost;
    }

    @Override public void interact(GameCharacter player) { if (player != null) player.getInventory().addItem(this); }
    @Override public void use(GameCharacter player) {}

    public final int getManaCost() { return manaCost; }

    protected final boolean canCast(GameCharacter player)    { return player != null && player.getMana() >= manaCost; }
    protected final void consumeMana(GameCharacter player)   { if (player != null) player.reduceMana(manaCost); }
}

final class Fireball extends Spell {
    Fireball() { super(20, 35, 5, 1); }
    @Override public void use(GameCharacter player) {}
}

final class StormStrike extends Spell {
    StormStrike() { super(35, 60, 4, 2); }
    @Override public void use(GameCharacter player) {}
}

abstract class Weapon implements Item {
    private final int damage, range, speed;

    protected Weapon(int damage, int range, int speed) {
        if (damage < 0 || range < 0 || speed < 0)
            throw new IllegalArgumentException("Weapon parameters cannot be negative");
        this.damage = damage; this.range = range; this.speed = speed;
    }

    public final int getDamage() { return damage; }
    public final int getRange()  { return range; }
    public final int getSpeed()  { return speed; }
}

final class Sword extends Weapon {
    Sword() { super(30, 2, 5); }
    @Override public void interact(GameCharacter player) { if (player != null) player.getInventory().addItem(this); }
    @Override public void use(GameCharacter player) {}
}

final class Bow extends Weapon {
    private static final int DEFAULT_AMMO = 20;
    private int ammoCapacity = DEFAULT_AMMO;

    Bow() { super(10000, 8, 2); }

    public int  getAmmoCapacity()         { return ammoCapacity; }
    public void increaseAmmo(int amount)  { if (amount > 0) ammoCapacity += amount; }
    public void decreaseAmmo(int amount)  { if (amount > 0 && ammoCapacity >= amount) ammoCapacity -= amount; }
    public boolean hasAmmo()              { return ammoCapacity > 0; }
    public Arrow createArrow()            { return new Arrow(getDamage(), getRange(), getSpeed()); }

    @Override public void interact(GameCharacter player) { if (player != null) player.getInventory().addItem(this); }
    @Override public void use(GameCharacter player)      { if (player != null && hasAmmo()) decreaseAmmo(1); }
}

final class ItemFactory {
    private ItemFactory() {}

    public static Item createItem(String type) {
        return switch (type) {
            case "HealthPotion" -> new HealthPotion();
            case "ManaPotion"   -> new ManaPotion();
            case "SpecialItem"  -> new SpecialItem();
            case "Fireball"     -> new Fireball();
            case "StormStrike"  -> new StormStrike();
            case "Sword"        -> new Sword();
            case "Bow"          -> new Bow();
            default -> throw new IllegalArgumentException("Unknown item type: " + type);
        };
    }
}

final class Inventory {
    private static final int MAX_SIZE = 4;
    private final List<Item> items = new ArrayList<>();
    private boolean isFull = false;
    private Item currentlyEquipped = null;

    public void addItem(Item item) {
        if (item == null || isFull) return;
        items.add(item);
        if (items.size() >= MAX_SIZE) isFull = true;
        if (currentlyEquipped == null) currentlyEquipped = item;
    }

    public void removeItem(Item item) {
        if (item == null) return;
        items.remove(item);
        isFull = false;
        if (currentlyEquipped == item)
            currentlyEquipped = items.isEmpty() ? null : items.get(0);
    }

    public void switchEquippedItem() {
        if (items.isEmpty()) return;
        currentlyEquipped = items.get((items.indexOf(currentlyEquipped) + 1) % items.size());
    }

    public void useEquippedItem(GameCharacter player) {
        if (currentlyEquipped == null || player == null) return;
        currentlyEquipped.use(player);
        if (currentlyEquipped instanceof Potion) removeItem(currentlyEquipped);
    }

    public Item getCurrentlyEquipped() { return currentlyEquipped; }
    public boolean isFull()            { return isFull; }
    public List<Item> getItems()       { return new ArrayList<>(items); }
}
