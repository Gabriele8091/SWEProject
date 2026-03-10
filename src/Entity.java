
import java.util.ArrayList;
import java.util.List;

abstract class Observable {
    private final List<Observer> observers = new ArrayList<>();

    public void addObserver(Observer observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    protected void notifyObservers() {
        // Itera su una copia per evitare ConcurrentModificationException
        for (Observer observer : new ArrayList<>(observers)) {
            observer.update(this);
        }
    }
}

interface Observer {
    void update(Observable observable);
}

interface updatable {
    void update();
}


abstract class Entity extends Observable implements updatable {
    private static final int BASE_MOVE_DELAY = 500; // Delay tra movimenti in ms (più alto = più lento)
    private static final int MIN_MOVE_DELAY = 150;   // Minimo per fluidità
    private static final int ATTACK_COOLDOWN = 1000; // 1 secondo tra attacchi

    private int x, y;
    private int health;
    private int maxHealth = -1; // -1 significa non ancora inizializzato
    private int speed;
    private int mana;
    private boolean isStunned= false;
    private  int stunDuration= 2000; // in milliseconds
    private int range;
    private AttackSystem attackSystem;
    private MovementSystem movementSystem;
    private int attackPower;

    protected int dirX, dirY;
    // Ultima direzione non-zero usata da AnimationSystem (idle/attacco)
    private int lastDirX = 0, lastDirY = 1; // default DOWN

    private  long lastMoveTime=0;
    private  int moveDelay = BASE_MOVE_DELAY; // in milliseconds
    private long lastAttackTime = 0; // Per cooldown attacchi

    // Posizione visiva interpolata (pixel, non tile)
    // Separata dalla posizione logica: scorre liscia tra un tile e l'altro
    private float visualX;   // pixel X corrente (usato da GamePanel)
    private float visualY;   // pixel Y corrente
    private float fromVisualX; // pixel X di partenza dell'interpolazione
    private float fromVisualY; // pixel Y di partenza
    private long  moveStartTime = 0; // quando è iniziato il movimento corrente

    @Override
    public void update( ) {
        if (isStunned()){
            if (--stunDuration <= 0){
                removeStun();
                stunDuration = 2000;
            }
            return;
        }

        long currentTime = System.currentTimeMillis();

        // Durante l'animazione d'attacco blocca il movimento logico
        // ma aggiorna comunque l'interpolazione visiva
        if (!isAttacking()) {
            if (System.currentTimeMillis() - lastMoveTime >= moveDelay) {
                if (dirX != 0 || dirY != 0) {
                    fromVisualX = visualX;
                    fromVisualY = visualY;
                    moveStartTime = currentTime;

                    getMovementSystem().moveEntity(this, getX() + dirX, getY() + dirY);
                    lastMoveTime = currentTime;
                    setDirX(0);
                    setDirY(0);
                }
            }
        } else {
            // Mentre si attacca azzera la direzione senza sovrascrivere lastDirX/Y
            dirX = 0;
            dirY = 0;
        }

        // Interpolazione visiva: scorre da fromVisual → target ogni frame
        if (moveDelay > 0) {
            float targetX = getX() * 16f;
            float targetY = getY() * 16f;
            long elapsed = currentTime - moveStartTime;
            float t = Math.min(1f, (float) elapsed / moveDelay); // 0.0 → 1.0
            visualX = fromVisualX + (targetX - fromVisualX) * t;
            visualY = fromVisualY + (targetY - fromVisualY) * t;
        }
    }

    // Getters and Setters
    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
        // Inizializza la posizione visiva alla posizione logica (prima volta o teletrasporto)
        if (visualX == 0 && x != 0) { visualX = x * 16f; fromVisualX = visualX; }
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
        if (visualY == 0 && y != 0) { visualY = y * 16f; fromVisualY = visualY; }
    }

    /** Posizione X visiva in pixel (interpolata, usare in GamePanel invece di getX()*TILE_SIZE). */
    public float getVisualX() { return visualX; }
    /** Posizione Y visiva in pixel (interpolata, usare in GamePanel invece di getY()*TILE_SIZE). */
    public float getVisualY() { return visualY; }

    public int getHealth() {
        return health;
    }

    public void setHealth(int health) {
        // Se maxHealth non è ancora stato impostato, usa il valore iniziale come massimo
        if (this.maxHealth < 0) {
            this.maxHealth = health;
        }
        this.health = health;
    }

    public int getMaxHealth() {
        return maxHealth > 0 ? maxHealth : health;
    }

    public int getSpeed() {
        return speed;
    }

    public void setSpeed(final int speed) {
        this.speed = speed;
        if (speed > 0) {
            // Calcola delay: velocità maggiore = delay minore (movimento più veloce)
            // Formula: BASE_MOVE_DELAY / speed, con minimo di MIN_MOVE_DELAY
            this.moveDelay = Math.max(BASE_MOVE_DELAY / speed, MIN_MOVE_DELAY);
            System.out.println("[DEBUG] setSpeed(" + speed + ") -> moveDelay = " + this.moveDelay + "ms");
        }
    }

    public int getMana() {
        return mana;
    }

    public void setMana(int mana) {
        this.mana = mana;
    }

    public boolean isStunned() {
        return isStunned;
    }

    public int getRange() {
        return range;
    }

    public void setRange(int range) {
        this.range = range;
    }

    public boolean isDead() {
        return health <= 0;
    }

    public abstract void attack();

    /**
     * Verifica se l'entità può attaccare (cooldown rispettato)
     */
    public boolean canAttack() {
        final long currentTime = System.currentTimeMillis();
        return (currentTime - lastAttackTime) >= ATTACK_COOLDOWN;
    }

    /**
     * Registra che è stato effettuato un attacco
     */
    protected void registerAttack() {
        lastAttackTime = System.currentTimeMillis();
    }

    public void takeDamage(int damage) {
        if (damage < 0) {
            return;
        }

        System.out.println("[DEBUG] " + this.getClass().getSimpleName() + " takeDamage - HP prima: " + health +
                          ", Danno: " + damage);
        health -= damage;
        if (health < 0) {
            health = 0;
        }
        System.out.println("[DEBUG] " + this.getClass().getSimpleName() + " takeDamage - HP dopo: " + health +
                          ", Morto: " + isDead());

        if (isDead()) {
            System.out.println("[DEBUG] " + this.getClass().getSimpleName() + " è MORTO! Notificando observers...");
            notifyObservers();
        }
    }

    public void applyStun(int duration) {
        isStunned = true;
        stunDuration = duration;
    }

    public void removeStun() {
        isStunned = false;
    }
    public void setAttackSystem(AttackSystem attackSystem){
        this.attackSystem=attackSystem;
    }
    public void setMovementSystem(MovementSystem movementSystem){
        this.movementSystem=movementSystem;
    }

    public MovementSystem getMovementSystem(){
        return movementSystem;
    }
    public AttackSystem getAttackSystem(){
        return attackSystem;
    }
    public int getAttackPower() {
        return attackPower;
    }
    public void setAttackPower(int attackPower) {
        this.attackPower = attackPower;
    }
    public void setDirX(int dirX) {
        this.dirX = dirX;
        if (dirX != 0) this.lastDirX = dirX;
    }
    public void setDirY(int dirY) {
        this.dirY = dirY;
        if (dirY != 0) this.lastDirY = dirY;
    }
    public int getLastDirX() { return lastDirX; }
    public int getLastDirY() { return lastDirY; }

    /** Frame corrente del PNG, scritto da AnimationSystem ogni frame e letto da GamePanel. */
    private java.awt.image.BufferedImage currentSprite;

    public java.awt.image.BufferedImage getCurrentSprite() { return currentSprite; }
    public void setCurrentSprite(java.awt.image.BufferedImage img) { this.currentSprite = img; }
    // --- Stato attacco per AnimationSystem ---
    private boolean isAttacking = false;
    private long    attackAnimStartTime = 0;

    /** Chiamato da AttackSystem: avvia l'animazione d'attacco. */
    public void startAttackAnim() {
        isAttacking = true;
        attackAnimStartTime = System.currentTimeMillis();
    }
    /** Chiamato da AnimationSystem quando il ciclo d'attacco è terminato. */
    public void endAttackAnim() {
        isAttacking = false;
    }
    public boolean isAttacking()             { return isAttacking; }
    public long    getAttackAnimStartTime()  { return attackAnimStartTime; }
}

interface Enemy {
    void setState(EnemyState state);

    EnemyState getState();

    void spawn(int x, int y);



}

// Abstract base class for all enemies to reduce code duplication
abstract class AbstractEnemy extends Entity implements Enemy {
    private EnemyState state;
    protected AbstractEnemy(int x, int y, int speed, int health, int range, AttackSystem attackSystem, MovementSystem movementSystem) {
        setMovementSystem(movementSystem);
        setSpeed(speed);
        setAttackSystem(attackSystem);
        setHealth(health);
        setMana(0);
        setRange(range);
        this.state = new PatrolState();
        spawn(x,y);
    }
    @Override
    public void setDirX(int dirX) {
        super.setDirX(dirX);
    }
    @Override
    public void setDirY(int dirY) {
        super.setDirY(dirY);
    }

    @Override
    public void setState(EnemyState state) {
        if (state != null) {
            this.state = state;
        }
    }
    @Override
    public int getAttackPower() {
        return super.getAttackPower();
    }

    @Override
    public EnemyState getState() {
        return state;
    }
    @Override
    public void update() {
        // Durante l'animazione d'attacco non cambiare stato né processare movimento
        if (!isAttacking()) {
            final double distanceToTarget = getMovementSystem().getDistanceFromPlayer(this);
            final double attackRange = getRange();
            final double chaseRange = attackRange * 3;

            if (distanceToTarget <= attackRange) {
                if (!(state instanceof AttackState)) setState(new AttackState());
            } else if (distanceToTarget <= chaseRange) {
                if (!(state instanceof ChaseState))  setState(new ChaseState());
            } else {
                if (!(state instanceof PatrolState)) setState(new PatrolState());
            }

            getState().execute(this);
        }
        super.update();
    }


    @Override
    public void spawn(int x, int y) {
        setX(x);
        setY(y);
    }

}

class Zombie extends AbstractEnemy {
    private static final int ZOMBIE_SPEED = 1;  // Ridotta ()
    private static final int ZOMBIE_HEALTH = 100;
    private static final int ZOMBIE_RANGE = 1;
    private static final int ZOMBIE_DAMAGE = 15;

    Zombie(int x, int y, AttackSystem attackSystem, MovementSystem movementSystem) {
        super(x, y, ZOMBIE_SPEED, ZOMBIE_HEALTH, ZOMBIE_RANGE, attackSystem, movementSystem);
        setAttackPower(ZOMBIE_DAMAGE);
    }

    @Override
    public void attack() {
        getAttackSystem().attack(this);
        registerAttack(); // Registra per cooldown
    }
}

class Bat extends AbstractEnemy {
    private static final int BAT_SPEED = 3;  // Ridotta (era 3)
    private static final int BAT_HEALTH = 50;
    private static final int BAT_RANGE = 1;
    private static final int BAT_DAMAGE = 10;

    Bat(int x, int y,AttackSystem attackSystem, MovementSystem movementSystem) {
        super(x, y, BAT_SPEED, BAT_HEALTH, BAT_RANGE, attackSystem, movementSystem);
        setAttackPower(BAT_DAMAGE);
    }

    @Override
    public void attack() {
        getAttackSystem().attack(this);
        registerAttack(); // Registra per cooldown
    }
}


class Skeleton extends AbstractEnemy {
    private static final int SKELETON_SPEED = 2;  // Ridotta (era 2)
    private static final int SKELETON_HEALTH = 80;
    private static final int SKELETON_RANGE = 3;
    private static final int SKELETON_DAMAGE = 20;

    Skeleton(int x, int y, AttackSystem attackSystem, MovementSystem movementSystem) {
        super(x, y, SKELETON_SPEED, SKELETON_HEALTH, SKELETON_RANGE, attackSystem, movementSystem);
        setAttackPower(SKELETON_DAMAGE);
    }

    @Override
    public void attack() {
        getAttackSystem().attack(this);
        registerAttack(); // Registra per cooldown
    }
}

class Knight extends AbstractEnemy {
    private static final int KNIGHT_SPEED = 1;  // Ridotta (era 2)
    private static final int KNIGHT_HEALTH = 150;
    private static final int KNIGHT_RANGE = 1;
    private static final int KNIGHT_DAMAGE = 25;

    Knight(int x, int y, AttackSystem attackSystem, MovementSystem movementSystem) {
        super(x, y, KNIGHT_SPEED, KNIGHT_HEALTH, KNIGHT_RANGE, attackSystem, movementSystem);
        setAttackPower(KNIGHT_DAMAGE);
    }

    @Override
    public void attack() {
        getAttackSystem().attack(this);
        registerAttack(); // Registra per cooldown
    }
}

class Boss extends AbstractEnemy {
    private static final int BOSS_SPEED = 1;
    private static final int BOSS_HEALTH = 500;
    private static final int BOSS_RANGE = 5;
    private static final int BOSS_DAMAGE = 50;

    Boss(int x, int y, AttackSystem attackSystem, MovementSystem movementSystem) {
        super(x, y, BOSS_SPEED, BOSS_HEALTH, BOSS_RANGE, attackSystem, movementSystem);
        setAttackPower(BOSS_DAMAGE);
    }

    @Override
    public void spawn(int x,int y) {
        super.spawn(x,y);
        // Boss-specific spawn logic
    }

    private void dropLoot() {
        // Boss loot drop logic
    }

    public void despawn() {
        dropLoot();
    }

    @Override
    public void attack() {
        getAttackSystem().attack(this);
        registerAttack(); // Registra per cooldown
    }
}

class GameCharacter extends Entity{
    private static final int DEFAULT_SPEED = 2;  // Leggermente più veloce
    private static final int DEFAULT_HEALTH = 1000;  // Alta per debug
    private static final int DEFAULT_MANA = 1000;
    private static final int DEFAULT_RANGE = 2;

    private final InputHandler inputHandler;

    private final InteractionSystem interactionSystem;

    private Inventory inventory;

    private static final int DEFAULT_RESISTANCE = 15;
    private int resistance;
    private boolean canRun;


    GameCharacter(int x, int y, InputHandler inputHandler,MovementSystem movementSystem, AttackSystem attackSystem, InteractionSystem interactionSystem) {
        this.interactionSystem = interactionSystem;
        this.inputHandler = inputHandler;
        setX(x);
        setAttackSystem(attackSystem);
        setMovementSystem(movementSystem);
        setY(y);
        setSpeed(DEFAULT_SPEED);
        setHealth(DEFAULT_HEALTH);
        setMana(DEFAULT_MANA);
        setRange(DEFAULT_RANGE);
        setAttackPower(0);
        this.resistance = DEFAULT_RESISTANCE;
        this.inventory = new Inventory();
        canRun=true;

    }

    public void reduceMana(int amount) {
        if (amount < 0) {
            return;
        }

        int newMana = getMana() - amount;
        setMana(Math.max(newMana, 0));
    }

    public Inventory getInventory() {
        return inventory;
    }

    public int getResistance() {
        return resistance;
    }

    public void setResistance(int resistance) {
        this.resistance = resistance;
    }
    public int getMaxHealth(){
       return DEFAULT_HEALTH;
    }
    public int getMaxMana(){
       return DEFAULT_MANA;
    }

    @Override
    public void attack() {
       if(getInventory().getCurrentlyEquipped() instanceof Weapon) {
           int range = ((Weapon) getInventory().getCurrentlyEquipped()).getRange();
           setRange(range);
           getAttackSystem().attack(this);
       }
       if(getInventory().getCurrentlyEquipped() instanceof Spell) {
           int range = ((Spell) getInventory().getCurrentlyEquipped()).getRange();
           setRange(range);
           getAttackSystem().attack(this);
       }
    }

    @Override
    public void update() {
        // Reset direction at the start of each frame
        setDirX(0);
        setDirY(0);

        // Non processare input di movimento durante l'attacco
        if (!isAttacking()) {
            if (inputHandler.isUp())    setDirY(-1);
            if (inputHandler.isDown())  setDirY(1);
            if (inputHandler.isLeft())  setDirX(-1);
            if (inputHandler.isRight()) setDirX(1);
        }

        // Gestione attacco (continuo con cooldown)
        if (inputHandler.isAttack() && canAttack()) {
            attack();
            registerAttack();
        }

        // Gestione swap arma (one-shot gestito da InputHandler)
        if (inputHandler.isSwap()) {
            inventory.switchEquippedItem();
        }

        // Gestione interazione (one-shot gestito da InputHandler)
        if (inputHandler.isInteract()) {
            interact();
        }

        // Gestione uso item (one-shot gestito da InputHandler)
        if (inputHandler.isUse()) {
            final Item currentItem = inventory.getCurrentlyEquipped();
            if (currentItem instanceof Potion) {
                inventory.useEquippedItem(this);
            }
        }

        // Gestione corsa
        if (inputHandler.isRun()) {
            if (canRun) {
                setSpeed(DEFAULT_SPEED * 2);
                setResistance(this.resistance - 1);
                if (getResistance() <= 0) {
                    canRun = false;
                    setSpeed(DEFAULT_SPEED);
                }
            }
        } else {
            setSpeed(DEFAULT_SPEED);
            if (getResistance() < DEFAULT_RESISTANCE) {
                setResistance(this.resistance + 1);
                if (getResistance() >= DEFAULT_RESISTANCE) {
                    canRun = true;
                }
            }
        }

        // Applica movimento con cooldown
        super.update();
    }

    private void interact() {
        System.out.println("[DEBUG] GameCharacter.interact() chiamato - Player pos: (" + getX() + ", " + getY() + ")");
        interactionSystem.interactWithWorldObject(this);
    }

}

// Factory Pattern for Enemy creation
class EnemyFactory {

    private EnemyFactory() {
        // Private constructor to prevent instantiation
    }

    /**
     * Creates an enemy of the specified type.
     * @param type The type of enemy to create
     * @param x X coordinate
     * @param y Y coordinate
     * @param attackSystem The attack system for the enemy
     * @param movementSystem The movement system for the enemy
     * @return The created enemy
     */
    public static Enemy createEnemy(String type, int x, int y, AttackSystem attackSystem, MovementSystem movementSystem) {
        return switch (type) {
            case "Zombie" -> new Zombie(x, y, attackSystem, movementSystem);
            case "Bat" -> new Bat(x, y, attackSystem, movementSystem);
            case "Skeleton" -> new Skeleton(x, y, attackSystem, movementSystem);
            case "Knight" -> new Knight(x, y, attackSystem, movementSystem);
            case "Boss" -> new Boss(x, y, attackSystem, movementSystem);
            default -> throw new IllegalArgumentException("Unknown enemy type: " + type);
        };
    }
}

class EntityManager implements Observer, updatable {
    private final List<Entity> entities;
    private GameCharacter gameCharacter;
    private final CollisionManager collisionManager;
    private AttackSystem attackSystem;
    private MovementSystem movementSystem;
    private InteractionSystem interactionSystem;

    public EntityManager(final CollisionManager collisionManager, final AttackSystem attackSystem,
                        final MovementSystem movementSystem, final InteractionSystem interactionSystem) {
        this.interactionSystem = interactionSystem;
        this.attackSystem = attackSystem;
        this.movementSystem = movementSystem;
        this.entities = new ArrayList<>();
        this.collisionManager = collisionManager;
    }

    // Setter per inizializzazione in due fasi (risolvere dipendenza circolare)
    public void setAttackSystem(final AttackSystem attackSystem) {
        this.attackSystem = attackSystem;
    }

    public void setMovementSystem(final MovementSystem movementSystem) {
        this.movementSystem = movementSystem;
    }

    public void setInteractionSystem(final InteractionSystem interactionSystem) {
        this.interactionSystem = interactionSystem;
    }
    public void clearEntities() {
        for (Entity entity : new ArrayList<>(entities)) {
            entity.removeObserver(this);
        }
        entities.clear();
    }
    public void spawns(List<int[][]> enemySpawns, List<Enemy> enemyTemplates, List<String> enemyTypes) {
        if (gameCharacter == null) {
            throw new IllegalStateException("GameCharacter must be added before spawning enemies");
        }

        // Usa enemyTypes se fornito, altrimenti usa templates
        int size = (enemyTypes != null && !enemyTypes.isEmpty()) ? enemyTypes.size() : enemySpawns.size();

        if (enemySpawns.isEmpty()) {
            System.out.println("[DEBUG] EntityManager.spawns() - Nessun spawn point, skip");
            return;
        }

        for (int i = 0; i < enemySpawns.size(); i++) {
            int[][] spawnPoints = enemySpawns.get(i);

            // Determina il tipo di nemico
            String enemyType;
            if (enemyTypes != null && i < enemyTypes.size() && enemyTypes.get(i) != null) {
                enemyType = enemyTypes.get(i);
            } else if (enemyTemplates != null && i < enemyTemplates.size() && enemyTemplates.get(i) != null) {
                enemyType = getEnemyType(enemyTemplates.get(i));
            } else {
                System.out.println("[WARN] Skipping spawn index " + i + " - no type specified");
                continue;
            }

            for (int[] point : spawnPoints) {
                int x = point[0];
                int y = point[1];

                // Create a new enemy instance for each spawn point
                Enemy enemy = EnemyFactory.createEnemy(enemyType, x, y, attackSystem, movementSystem);
                Entity entity = (Entity) enemy;
                entities.add(entity);
                entity.addObserver(this);

                System.out.println("[DEBUG] EntityManager.spawns() - Spawnato " + enemyType + " in pos(" + x + "," + y + ")");
            }
        }
        System.out.println("[DEBUG] EntityManager.spawns() COMPLETATO - Totale entità: " + entities.size());
    }

    private String getEnemyType(Enemy enemy) {
        if (enemy instanceof Zombie) return "Zombie";
        if (enemy instanceof Bat) return "Bat";
        if (enemy instanceof Skeleton) return "Skeleton";
        if (enemy instanceof Knight) return "Knight";
        if (enemy instanceof Boss) return "Boss";
        throw new IllegalArgumentException("Unknown enemy type: " + enemy.getClass().getName());
    }

    public void addGameCharacter(int x, int y, InputHandler inputHandler) {
        if (gameCharacter != null) {
            throw new IllegalStateException("GameCharacter already exists");
        }

        GameCharacter character = new GameCharacter(x, y, inputHandler, movementSystem, attackSystem, interactionSystem);
        this.gameCharacter = character;
        entities.add(character);
        character.addObserver(this);
    }

    public void addGameCharacter(GameCharacter existingCharacter) {
        if (gameCharacter != null && gameCharacter != existingCharacter) {
            throw new IllegalStateException("GameCharacter already exists");
        }

        this.gameCharacter = existingCharacter;
        if (!entities.contains(existingCharacter)) {
            entities.add(existingCharacter);
            existingCharacter.addObserver(this);
        }
    }

    @Override
    public void update(Observable observable) {
        if (observable instanceof Entity entity) {
            handleEntityDeath(entity);
        }
    }

    private void handleEntityDeath(Entity entity) {
        // Case 1: GameCharacter died - trigger game over
        if (entity == gameCharacter) {
            removeGameCharacter(gameCharacter);
        }
        // Case 2: Boss died - special handling (drops loot, victory condition, etc.)
        else if (entity instanceof Boss boss) {
            removeBoss(boss);
        }
        // Case 3: Regular enemy died - standard removal
        else if (entity instanceof Enemy) {
            removeEnemy(entity);
        }
    }

    private void removeEnemy(Entity enemy) {
        entities.remove(enemy);
        enemy.removeObserver(this);
        // Additional logic for regular enemy death can be added here
    }

    private void removeBoss(Boss boss) {
        boss.despawn(); // Calls dropLoot internally
        entities.remove(boss);
        boss.removeObserver(this);
        // Boss-specific logic: victory condition, special rewards, etc.
        onBossDefeated();
    }

    private void removeGameCharacter(GameCharacter character) {
        entities.remove(character);
        character.removeObserver(this);
        gameCharacter = null;
        onGameOver();
    }

    private void onBossDefeated() {
        // Victory condition logic
    }

    private void onGameOver() {
        // Game over logic
        System.exit(0);
    }

    public List<Entity> getEntities() {
        return new ArrayList<>(entities); // Return defensive copy
    }

    public GameCharacter getGameCharacter() {
        return gameCharacter;
    }

    @Override
    public void update( ) {
        for( Entity entity : new ArrayList<>(entities)) {
            entity.update();
        }
        collisionManager.updateEntities(entities);
    }


}

abstract class EnemyState {
    public abstract void execute(AbstractEnemy enemy);
}

class ChaseState extends EnemyState {
    @Override
    public void execute(AbstractEnemy enemy) {
        int targetX = enemy.getMovementSystem().getXfromPlayer(enemy);
        int targetY = enemy.getMovementSystem().getYfromPlayer(enemy);

        // Calculate direction (-1, 0, or 1) towards player
        int dirX = Integer.compare(targetX, enemy.getX());
        int dirY = Integer.compare(targetY, enemy.getY());

        enemy.setDirX(dirX);
        enemy.setDirY(dirY);
    }
}

class AttackState extends EnemyState {
    @Override
    public void execute(AbstractEnemy enemy) {
        // Stop movement during attack
        enemy.setDirX(0);
        enemy.setDirY(0);
        // Execute attack only if cooldown is ready
        if (enemy.canAttack()) {
            enemy.attack();
        }
    }
}

class PatrolState extends EnemyState {
    // Mantiene la stessa direzione per questo intervallo prima di cambiarla
    private static final long PATROL_CHANGE_INTERVAL = 1200; // ms

    private int currentDirX = 0;
    private int currentDirY = 1; // parte verso il basso
    private long lastChangeTime = 0;

    @Override
    public void execute(AbstractEnemy enemy) {
        long now = System.currentTimeMillis();

        // Cambia direzione solo se è passato abbastanza tempo
        if (now - lastChangeTime >= PATROL_CHANGE_INTERVAL) {
            currentDirX = (int) (Math.random() * 3) - 1; // -1, 0, 1
            currentDirY = (int) (Math.random() * 3) - 1;

            // Evita direzione (0,0) — l'entità rimarrebbe ferma per tutto l'intervallo
            if (currentDirX == 0 && currentDirY == 0) {
                currentDirX = 1;
            }

            lastChangeTime = now;
        }

        enemy.setDirX(currentDirX);
        enemy.setDirY(currentDirY);
    }
}



