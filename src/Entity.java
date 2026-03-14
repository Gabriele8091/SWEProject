import java.util.ArrayList;
import java.util.List;

abstract class Observable {
    private final List<Observer> observers = new ArrayList<>();

    public void addObserver(Observer observer) {
        if (observer != null) observers.add(observer);
    }

    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    protected void notifyObservers() {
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
    private static final int BASE_MOVE_DELAY = 500;
    private static final int MIN_MOVE_DELAY  = 150;
    private static final int ATTACK_COOLDOWN = 1000;

    private int x, y;
    private int health;
    private int maxHealth = -1;
    private int speed;
    private int mana;
    private int range;
    private int attackPower;
    private AttackSystem attackSystem;
    private MovementSystem movementSystem;


    private boolean isStunned = false;
    private int stunDuration = 2000;

    protected int dirX, dirY;
    private int lastDirX = 0, lastDirY = 1;

    private long lastMoveTime = 0;
    private int  moveDelay = BASE_MOVE_DELAY;
    private long lastAttackTime = 0;

    private float visualX, visualY;
    private float fromVisualX, fromVisualY;
    private long  moveStartTime = 0;

    private java.awt.image.BufferedImage currentSprite;
    private boolean isAttacking = false;
    private long    attackAnimStartTime = 0;

    @Override
    public void update() {
        if (isDead()) return;

        if (isStunned) {
            if (--stunDuration <= 0) {
                isStunned = false;
                stunDuration = 2000;
            }
            return;
        }

        long now = System.currentTimeMillis();

        if (!isAttacking) {
            if (now - lastMoveTime >= moveDelay && (dirX != 0 || dirY != 0)) {
                fromVisualX = visualX;
                fromVisualY = visualY;
                moveStartTime = now;
                movementSystem.moveEntity(this, x + dirX, y + dirY);
                lastMoveTime = now;
                dirX = 0;
                dirY = 0;
            }
        } else {
            dirX = 0;
            dirY = 0;
        }

        float targetX = x * 16f;
        float targetY = y * 16f;
        float t = Math.min(1f, (float)(now - moveStartTime) / moveDelay);
        visualX = fromVisualX + (targetX - fromVisualX) * t;
        visualY = fromVisualY + (targetY - fromVisualY) * t;
    }

    public int getX() { return x; }
    public void setX(int x) {
        this.x = x;
        if (visualX == 0 && x != 0) { visualX = x * 16f; fromVisualX = visualX; }
    }

    public int getY() { return y; }
    public void setY(int y) {
        this.y = y;
        if (visualY == 0 && y != 0) { visualY = y * 16f; fromVisualY = visualY; }
    }

    public float getVisualX() { return visualX; }
    public float getVisualY() { return visualY; }

    public int getHealth()  { return health; }
    public void setHealth(int health) {
        if (maxHealth < 0) maxHealth = health;
        this.health = health;
    }
    public int getMaxHealth() { return maxHealth > 0 ? maxHealth : health; }

    public void setSpeed(int speed) {
        this.speed = speed;
        if (speed > 0) moveDelay = Math.max(BASE_MOVE_DELAY / speed, MIN_MOVE_DELAY);
    }

    public int getMana()         { return mana; }
    public void setMana(int mana){ this.mana = mana; }

    public boolean isStunned()   { return isStunned; }
    public void removeStun()     { isStunned = false; }

    public int getRange()        { return range; }
    public void setRange(int r)  { this.range = r; }

    public boolean isDead()      { return health <= 0; }

    public abstract void attack();

    public boolean canAttack() {
        return System.currentTimeMillis() - lastAttackTime >= ATTACK_COOLDOWN;
    }

    protected void registerAttack() {
        lastAttackTime = System.currentTimeMillis();
    }

    public void takeDamage(int damage) {
        if (damage <= 0) return;
        health = Math.max(0, health - damage);
        if (isDead()) notifyObservers();
    }

    public void setAttackSystem(AttackSystem as)   { this.attackSystem = as; }
    public void setMovementSystem(MovementSystem ms){ this.movementSystem = ms; }
    public AttackSystem getAttackSystem()   { return attackSystem; }
    public MovementSystem getMovementSystem(){ return movementSystem; }

    public int getAttackPower()          { return attackPower; }
    public void setAttackPower(int ap)   { this.attackPower = ap; }

    public void setDirX(int dx) { dirX = dx; if (dx != 0) lastDirX = dx; }
    public void setDirY(int dy) { dirY = dy; if (dy != 0) lastDirY = dy; }
    public int getLastDirX()    { return lastDirX; }
    public int getLastDirY()    { return lastDirY; }

    public java.awt.image.BufferedImage getCurrentSprite()                       { return currentSprite; }
    public void setCurrentSprite(java.awt.image.BufferedImage img)               { currentSprite = img; }

    public void startAttackAnim() { isAttacking = true; attackAnimStartTime = System.currentTimeMillis(); }
    public void endAttackAnim()   { isAttacking = false; }
    public boolean isAttacking()  { return isAttacking; }
    public long getAttackAnimStartTime() { return attackAnimStartTime; }
}

interface Enemy {
    void setState(EnemyState state);
    EnemyState getState();
    void spawn(int x, int y);
}

abstract class AbstractEnemy extends Entity implements Enemy {
    private EnemyState state;

    protected AbstractEnemy(int x, int y, int speed, int health, int range,
                             AttackSystem attackSystem, MovementSystem movementSystem) {
        setMovementSystem(movementSystem);
        setSpeed(speed);
        setAttackSystem(attackSystem);
        setHealth(health);
        setMana(0);
        setRange(range);
        state = new PatrolState();
        spawn(x, y);
    }

    @Override public void setState(EnemyState state) { if (state != null) this.state = state; }
    @Override public EnemyState getState()           { return state; }
    @Override public void spawn(int x, int y)        { setX(x); setY(y); }

    @Override
    public void update() {
        if (!isAttacking()) {
            double dist  = getMovementSystem().getDistanceFromPlayer(this);
            double range = getRange();
            if      (dist <= range)     { if (!(state instanceof AttackState))  setState(new AttackState()); }
            else if (dist <= range * 3) { if (!(state instanceof ChaseState))   setState(new ChaseState()); }
            else                        { if (!(state instanceof PatrolState))  setState(new PatrolState()); }
            state.execute(this);
        }
        super.update();
    }
}

class Zombie extends AbstractEnemy {
    Zombie(int x, int y, AttackSystem as, MovementSystem ms) {
        super(x, y, 1, 100, 1, as, ms);
        setAttackPower(15);
    }
    @Override public void attack() { getAttackSystem().attack(this); registerAttack(); }
}

class Bat extends AbstractEnemy {
    Bat(int x, int y, AttackSystem as, MovementSystem ms) {
        super(x, y, 3, 50, 1, as, ms);
        setAttackPower(10);
    }
    @Override public void attack() { getAttackSystem().attack(this); registerAttack(); }
}

class Skeleton extends AbstractEnemy {
    Skeleton(int x, int y, AttackSystem as, MovementSystem ms) {
        super(x, y, 2, 80, 3, as, ms);
        setAttackPower(20);
    }
    @Override public void attack() { getAttackSystem().attack(this); registerAttack(); }
}

class Knight extends AbstractEnemy {
    Knight(int x, int y, AttackSystem as, MovementSystem ms) {
        super(x, y, 1, 150, 1, as, ms);
        setAttackPower(25);
    }
    @Override public void attack() { getAttackSystem().attack(this); registerAttack(); }
}

class Boss extends AbstractEnemy {
    WordlHooks worldHooks;
    Boss(int x, int y, AttackSystem as, MovementSystem ms) {
        super(x, y, 1, 500, 5, as, ms);

        setAttackPower(50);
    }
    void addWorldHooks(WordlHooks wh) { worldHooks = wh; }

    public void despawn() { worldHooks.addSingleItemChest(getX(),getY(),new SpecialItem()); }

    @Override public void attack() { getAttackSystem().attack(this); registerAttack(); }
}

class GameCharacter extends Entity {
    private static final int DEFAULT_SPEED      = 2;
    private static final int DEFAULT_HEALTH     = 100;
    private static final int DEFAULT_MANA       = 1000;
    private static final int DEFAULT_RANGE      = 2;
    private static final int DEFAULT_RESISTANCE = 100;

    private final InputHandler inputHandler;
    private final InteractionSystem interactionSystem;
    private final Inventory inventory = new Inventory();
    private int resistance = DEFAULT_RESISTANCE;
    private boolean canRun = true;
    private WordlHooks worldHooks;

    GameCharacter(int x, int y, InputHandler inputHandler,
                  MovementSystem movementSystem, AttackSystem attackSystem,
                  InteractionSystem interactionSystem,WordlHooks wh) {
        this.interactionSystem = interactionSystem;
        this.inputHandler = inputHandler;
        setMovementSystem(movementSystem);
        setAttackSystem(attackSystem);
        setX(x); setY(y);
        setSpeed(DEFAULT_SPEED);
        setHealth(DEFAULT_HEALTH);
        setMana(DEFAULT_MANA);
        setRange(DEFAULT_RANGE);
        setAttackPower(0);
        worldHooks = wh;
    }
    public void setWorldHooks(WordlHooks wh) { this.worldHooks = wh; }
    public void setVictory() { if (worldHooks != null) worldHooks.setGameState(State.WON); }

    public void reduceMana(int amount) {
        if (amount > 0) setMana(Math.max(0, getMana() - amount));
    }

    public Inventory getInventory() { return inventory; }
    public int getResistance()      { return resistance; }
    public void setResistance(int r){ resistance = r; }
    @Override public int getMaxHealth() { return DEFAULT_HEALTH; }
    public int getMaxMana()         { return DEFAULT_MANA; }

    @Override
    public void attack() {
        Item eq = inventory.getCurrentlyEquipped();
        if (eq instanceof Weapon w) { setRange(w.getRange()); getAttackSystem().attack(this); }
        else if (eq instanceof Spell s) { setRange(s.getRange()); getAttackSystem().attack(this); }
    }

    @Override
    public void update() {
        setDirX(0); setDirY(0);

        if (!isAttacking()) {
            if (inputHandler.isUp())    setDirY(-1);
            if (inputHandler.isDown())  setDirY(1);
            if (inputHandler.isLeft())  setDirX(-1);
            if (inputHandler.isRight()) setDirX(1);
        }

        if (inputHandler.isAttack() && canAttack()) { attack(); registerAttack(); }
        if (inputHandler.isSwap())     inventory.switchEquippedItem();
        if (inputHandler.isInteract()) interactionSystem.interactWithWorldObject(this);
        if (inputHandler.isUse() && (inventory.getCurrentlyEquipped() instanceof Potion ||inventory.getCurrentlyEquipped() instanceof SpecialItem))
            inventory.useEquippedItem(this);

        if (inputHandler.isRun()) {
            if (canRun) {
                setSpeed(DEFAULT_SPEED * 2);
                if (--resistance <= 0) { canRun = false; setSpeed(DEFAULT_SPEED); }
            }
        } else {
            setSpeed(DEFAULT_SPEED);
            if (resistance < DEFAULT_RESISTANCE && ++resistance >= DEFAULT_RESISTANCE) canRun = true;
        }

        super.update();
    }
}

class EnemyFactory {
    private EnemyFactory() {}

    public static Enemy createEnemy(String type, int x, int y,
                                    AttackSystem as, MovementSystem ms) {
        return switch (type) {
            case "Zombie"   -> new Zombie(x, y, as, ms);
            case "Bat"      -> new Bat(x, y, as, ms);
            case "Skeleton" -> new Skeleton(x, y, as, ms);
            case "Knight"   -> new Knight(x, y, as, ms);
            case "Boss"     -> new Boss(x, y, as, ms);
            default -> throw new IllegalArgumentException("Unknown enemy type: " + type);
        };
    }
}

class EntityManager implements Observer, updatable {
    private final List<Entity> entities = new ArrayList<>();
    private GameCharacter gameCharacter;
    private final CollisionManager collisionManager;
    private AttackSystem attackSystem;
    private MovementSystem movementSystem;
    private InteractionSystem interactionSystem;

    public void setWorldHooks(WordlHooks worldHooks) {
        this.worldHooks = worldHooks;
        if (gameCharacter != null) gameCharacter.setWorldHooks(worldHooks);
        for (Entity e : entities) if (e instanceof Boss b) b.addWorldHooks(worldHooks);
    }

    private WordlHooks worldHooks;

    public EntityManager(CollisionManager collisionManager, AttackSystem attackSystem,
                         MovementSystem movementSystem, InteractionSystem interactionSystem) {
        this.collisionManager  = collisionManager;
        this.attackSystem      = attackSystem;
        this.movementSystem    = movementSystem;
        this.interactionSystem = interactionSystem;
    }

    public void setAttackSystem(AttackSystem as)       { attackSystem = as; }
    public void setMovementSystem(MovementSystem ms)   { movementSystem = ms; }
    public void setInteractionSystem(InteractionSystem is){ interactionSystem = is; }

    public void clearEntities() {
        new ArrayList<>(entities).forEach(e -> e.removeObserver(this));
        entities.clear();
    }

    public void spawns(List<int[][]> enemySpawns, List<Enemy> enemyTemplates, List<String> enemyTypes) {
        if (gameCharacter == null)
            throw new IllegalStateException("GameCharacter must be added before spawning enemies");
        if (enemySpawns.isEmpty()) return;

        for (int i = 0; i < enemySpawns.size(); i++) {
            String type;
            if (enemyTypes != null && i < enemyTypes.size() && enemyTypes.get(i) != null) {
                type = enemyTypes.get(i);
            } else if (enemyTemplates != null && i < enemyTemplates.size() && enemyTemplates.get(i) != null) {
                type = getEnemyType(enemyTemplates.get(i));
            } else continue;

            for (int[] pt : enemySpawns.get(i)) {
                Entity e = (Entity) EnemyFactory.createEnemy(type, pt[0], pt[1], attackSystem, movementSystem);
                if(e instanceof Boss b) {
                    b.addWorldHooks(worldHooks);
                    entities.add(b);
                    b.addObserver(this);

                }
                entities.add(e);
                e.addObserver(this);

            }
        }
    }

    private String getEnemyType(Enemy e) {
        if (e instanceof Zombie)   return "Zombie";
        if (e instanceof Bat)      return "Bat";
        if (e instanceof Skeleton) return "Skeleton";
        if (e instanceof Knight)   return "Knight";
        if (e instanceof Boss)     return "Boss";
        throw new IllegalArgumentException("Unknown enemy type: " + e.getClass().getName());
    }

    public void addGameCharacter(int x, int y, InputHandler inputHandler) {
        if (gameCharacter != null) throw new IllegalStateException("GameCharacter already exists");
        GameCharacter gc = new GameCharacter(x, y, inputHandler, movementSystem, attackSystem, interactionSystem,worldHooks);
        gameCharacter = gc;
        entities.add(gc);
        gc.addObserver(this);
    }

    public void addGameCharacter(GameCharacter gc) {
        if (gameCharacter != null && gameCharacter != gc)
            throw new IllegalStateException("GameCharacter already exists");
        gameCharacter = gc;
        if (!entities.contains(gc)) { entities.add(gc); gc.addObserver(this); }
    }

    @Override
    public void update(Observable observable) {
        if (observable instanceof Entity e) handleEntityDeath(e);
    }

    private void handleEntityDeath(Entity entity) {
        if (entity == gameCharacter)          removeGameCharacter(gameCharacter);
        else if (entity instanceof Boss boss) removeBoss(boss);
        else if (entity instanceof Enemy)     removeEnemy(entity);
    }

    private void removeEnemy(Entity e)   { entities.remove(e); e.removeObserver(this); }
    private void removeBoss(Boss b)      { b.despawn(); removeEnemy(b); }
    private void removeGameCharacter(GameCharacter gc) {
        entities.remove(gc); gc.removeObserver(this); gameCharacter = null;
        worldHooks.setGameState(State.GAME_OVER);
    }

    public List<Entity> getEntities()       { return new ArrayList<>(entities); }
    public GameCharacter getGameCharacter() { return gameCharacter; }

    @Override
    public void update() {
        new ArrayList<>(entities).forEach(Entity::update);
        collisionManager.updateEntities(entities);
    }
}

abstract class EnemyState {
    public abstract void execute(AbstractEnemy enemy);
}

class ChaseState extends EnemyState {
    @Override
    public void execute(AbstractEnemy enemy) {
        enemy.setDirX(Integer.compare(enemy.getMovementSystem().getXfromPlayer(enemy), enemy.getX()));
        enemy.setDirY(Integer.compare(enemy.getMovementSystem().getYfromPlayer(enemy), enemy.getY()));
    }
}

class AttackState extends EnemyState {
    @Override
    public void execute(AbstractEnemy enemy) {
        enemy.setDirX(0);
        enemy.setDirY(0);
        if (enemy.canAttack()) enemy.attack();
    }
}

class PatrolState extends EnemyState {
    private static final long CHANGE_INTERVAL = 1200;
    private int curDirX = 0, curDirY = 1;
    private long lastChange = 0;

    @Override
    public void execute(AbstractEnemy enemy) {
        long now = System.currentTimeMillis();
        if (now - lastChange >= CHANGE_INTERVAL) {
            curDirX = (int)(Math.random() * 3) - 1;
            curDirY = (int)(Math.random() * 3) - 1;
            if (curDirX == 0 && curDirY == 0) curDirX = 1;
            lastChange = now;
        }
        enemy.setDirX(curDirX);
        enemy.setDirY(curDirY);
    }
}

