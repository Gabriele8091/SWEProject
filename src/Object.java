import java.util.ArrayList;
import java.util.List;
/**
 * Base class for all world objects in the game.
 */
abstract class WorldObject {
    private int x;
    private int y;

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }
}

/**
 * A chest that contains an item.
 */
class Chest extends WorldObject implements Interactive {
    private Item item;

    public Chest(Item item) {
        this.item = item;
    }

    public Item getItem() {
        return item;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    @Override
    public void interact(GameCharacter player) {
        System.out.println("[DEBUG] Chest.interact() chiamato - Player: " + player + ", Item: " + (item != null ? item.getClass().getSimpleName() : "null"));
        if (player != null && item != null) {
            System.out.println("[DEBUG] Chest: Aggiungendo " + item.getClass().getSimpleName() + " all'inventario");
            item.interact(player);
            System.out.println("[DEBUG] Chest: Item aggiunto, svuotando chest");
            item = null; // Chest is now empty
            System.out.println("[DEBUG] Chest: Chest ora vuota");
        } else {
            System.out.println("[DEBUG] Chest: Interazione fallita - Player null: " + (player == null) + ", Item null: " + (item == null));
        }
    }
}

/**
 * A door that can be opened or closed.
 */
class Door extends WorldObject implements Interactive {
    private TriggerZone triggerZone;

    public Door(int x, int y) {
        setPosition(x, y);
        this.triggerZone = new TriggerZone(x, y);
    }

    @Override
    public void interact(GameCharacter player) {
        System.out.println("[DEBUG] Door.interact: chiamata con player in (" + player.getX() + ", " + player.getY() + ")");
        System.out.println("[DEBUG] Door.interact: Door pos=(" + getX() + ", " + getY() + "), triggerZone = " + triggerZone);
        if (player != null && triggerZone != null) {
            System.out.println("[DEBUG] Door.interact: chiamando triggerZone.interact()");
            triggerZone.interact(player);
        } else {
            System.out.println("[DEBUG] Door.interact: player o triggerZone è null!");
        }
    }

    public void addTriggerZone(TriggerZone triggerZone) {
        this.triggerZone = triggerZone;
    }

    public TriggerZone getTriggerZone() {
        return triggerZone;
    }
}

/**
 * Stairs that allow transition to another area.
 */
class Stairs extends WorldObject implements Interactive {
    private TriggerZone triggerZone;
    public Stairs(int x, int y) {
        setPosition(x, y);

        this.triggerZone = new TriggerZone(x, y);
    }

    @Override
    public void interact(GameCharacter player) {
        if (player != null && triggerZone != null) {
            triggerZone.interact(player);
        }
    }
    public void addTriggerZone(TriggerZone triggerZone) {
        this.triggerZone = triggerZone;
    }

    public TriggerZone getTriggerZone() {
        return triggerZone;
    }
}

/**
 * Decorative objects that don't have interactive functionality.
 */
class Decoration extends WorldObject {
    private final String decorationType;

    public Decoration(String decorationType) {
        this.decorationType = decorationType;
    }

    public String getDecorationType() {
        return decorationType;
    }
}

/**
 * Represents a game map with spawn points and trigger zones.
 */
class Map {
    private final int width;
    private final int height;
    private final List<int[][]> enemySpawns;
    private final List<Enemy> enemies;
    private final List<String> enemyTypes;
    private final List<int[][]> objectSpawns;
    private final List<TriggerZone> triggerZones;
    private final int gameCharacterStartX;
    private final int gameCharacterStartY;
    private final worldObjectManager worldObjectManager;
    private final List<WorldObject> worldObjects;
    private List<int[]> solidTilePositions; // Posizioni dei tile solidi dal layer 2
    private TiledMapRenderer mapRenderer; // Renderer per questa mappa

    public Map(int width, int height, List<Enemy> enemies, List<int[][]> enemySpawns,
               List<int[][]> objectSpawns, List<TriggerZone> triggerZones,
               int playerStartX, int playerStartY, List<WorldObject> worldObjects) {
        this(width, height, enemies, enemySpawns, objectSpawns, triggerZones,
             playerStartX, playerStartY, worldObjects, null);
    }

    public Map(int width, int height, List<Enemy> enemies, List<int[][]> enemySpawns,
               List<int[][]> objectSpawns, List<TriggerZone> triggerZones,
               int playerStartX, int playerStartY, List<WorldObject> worldObjects,
               List<String> enemyTypes) {
        this.width = width;
        this.height = height;
        this.gameCharacterStartX = playerStartX;
        this.gameCharacterStartY = playerStartY;
        this.worldObjectManager = new worldObjectManager();
        this.solidTilePositions = new ArrayList<>();
        this.mapRenderer = null;
        this.enemyTypes = enemyTypes != null ? new ArrayList<>(enemyTypes) : new ArrayList<>();

        // Initialize world objects
        this.worldObjects = new ArrayList<>();
        if (worldObjects != null) {
            for (int i = 0; i < worldObjects.size(); i++) {
                WorldObject obj = worldObjects.get(i);
                // Set position from spawn points if available
                if (objectSpawns != null && i < objectSpawns.size()) {
                    int[][] positions = objectSpawns.get(i);
                    if (positions != null && positions.length > 0 && positions[0].length >= 2) {
                        obj.setPosition(positions[0][0], positions[0][1]);
                    }
                }
                // Add object regardless of spawn points (position already set from Tiled)
                this.worldObjectManager.addWorldObject(obj);
                this.worldObjects.add(obj);
            }
        }

        this.enemies = new ArrayList<>();
        if (enemies != null) {
            this.enemies.addAll(enemies);
        }
        this.enemySpawns = enemySpawns != null ? new ArrayList<>(enemySpawns) : new ArrayList<>();
        this.objectSpawns = objectSpawns != null ? new ArrayList<>(objectSpawns) : new ArrayList<>();
        this.triggerZones = triggerZones != null ? new ArrayList<>(triggerZones) : new ArrayList<>();
    }

    /**
     * Sets the solid tile positions for collision detection.
     * @param positions List of [x, y] tile positions that are solid
     */
    public void setSolidTilePositions(List<int[]> positions) {
        this.solidTilePositions = positions != null ? new ArrayList<>(positions) : new ArrayList<>();
    }

    /**
     * Gets the solid tile positions for collision detection.
     */
    public List<int[]> getSolidTilePositions() {
        return solidTilePositions;
    }

    /**
     * Sets the renderer for this map.
     */
    public void setMapRenderer(TiledMapRenderer renderer) {
        this.mapRenderer = renderer;
    }

    /**
     * Gets the renderer for this map.
     */
    public TiledMapRenderer getMapRenderer() {
        return mapRenderer;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public List<Enemy> getEnemies() {
        return new java.util.ArrayList<>(enemies); // Defensive copy
    }

    public List<int[][]> getEnemySpawns() {

        return new ArrayList<>(enemySpawns) ; // Defensive copy
    }

    public int[] getGameCharacterStartPosition() {
        return new int[]{gameCharacterStartX, gameCharacterStartY};
    }

    public List<int[][]> getObjectSpawns() {
        return new java.util.ArrayList<>(objectSpawns); // Defensive copy
    }

    public List<TriggerZone> getTriggerZones() {
        return new ArrayList<>(triggerZones); // Defensive copy
    }

    public List<String> getEnemyTypes() {
        return new ArrayList<>(enemyTypes); // Defensive copy
    }

    public List<WorldObject> getWorldObjects() {
        return worldObjectManager.getWorldObjects();
    }
}

class worldObjectManager{//TODO: classe inutile
    private final List<WorldObject> worldObjects;

    public worldObjectManager() {
        this.worldObjects = new ArrayList<>();
    }

    public void addWorldObject(WorldObject worldObject) {
        if (worldObject != null) {
            worldObjects.add(worldObject);
        }
    }

/*    public void interaction(GameCharacter player) {
        for (WorldObject worldObject : worldObjects) {
            interactWithWorldObject(player, worldObject);
        }
    }*/

    /*private  void interactWithWorldObject(GameCharacter player, WorldObject worldObject) {
        boolean b = distanceGameCharacterObject(player, worldObject);
        if (worldObject instanceof Interactive && b) {
            ((Interactive) worldObject).interact(player);
        }
    }*/

   /* private boolean distanceGameCharacterObject(GameCharacter player,WorldObject worldObject){
        int dx = player.getX() - worldObject.getX();
        int dy = player.getY() - worldObject.getY();
        double distance = Math.sqrt(dx * dx + dy * dy);
        return distance <= 1.5; // Interaction range
    }*/

    public void removeWorldObject(WorldObject worldObject) {
        worldObjects.remove(worldObject);
    }

    public List<WorldObject> getWorldObjects() {
        return new ArrayList<>(worldObjects); // Defensive copy
    }}

/**
 * A zone that triggers map transitions.
 */
class TriggerZone extends Observable implements Interactive {
    private final int x, y, width=2, height=2;
    private String targetMap; // Nome del file della mappa di destinazione (es. "map2.json")

    public TriggerZone(int x, int y) {
        this.x = x;
        this.y = y;
        this.targetMap = null;
    }

    public TriggerZone(int x, int y, String targetMap) {
        this.x = x;
        this.y = y;
        this.targetMap = targetMap;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }

    public String getTargetMap() { return targetMap; }
    public void setTargetMap(String targetMap) { this.targetMap = targetMap; }

    /**
     * Check if a point is within this trigger zone
     */
    public boolean contains(int px, int py) {
        return px < x + width && py < y + height;
    }

    /**
     * Check if player is within this trigger zone
     */
    public boolean isPlayerInZone(GameCharacter player) {
        return player != null && contains(player.getX(), player.getY());
    }

    @Override
    public void interact(GameCharacter player) {
        System.out.println("[DEBUG] TriggerZone.interact: player=(" + player.getX() + ", " + player.getY() + ")");
        System.out.println("[DEBUG] TriggerZone.interact: zone=(" + x + ", " + y + "), size=" + width + "x" + height);
        System.out.println("[DEBUG] TriggerZone.interact: targetMap=" + targetMap);
        if (player != null && isPlayerInZone(player)) {
            System.out.println("[DEBUG] TriggerZone.interact: Player IN zone! Chiamando changeMap()");
            changeMap(player);
        } else {
            System.out.println("[DEBUG] TriggerZone.interact: Player NOT in zone o player null");
        }
    }

    private void changeMap(GameCharacter player) {
        System.out.println("[DEBUG] TriggerZone.changeMap: chiamando notifyObservers() con targetMap=" + targetMap);
        notifyObservers();
    }
}
