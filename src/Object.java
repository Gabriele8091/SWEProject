import java.util.ArrayList;
import java.util.List;

abstract class WorldObject {
    private int x, y;
    public int getX()            { return x; }
    public void setX(int x)      { this.x = x; }
    public int getY()            { return y; }
    public void setY(int y)      { this.y = y; }
    public void setPosition(int x, int y) { this.x = x; this.y = y; }
}

class Chest extends WorldObject implements Interactive {
    private Item item;

    Chest(Item item) { this.item = item; }

    public Item getItem()       { return item; }
    public void setItem(Item i) { item = i; }

    @Override
    public void interact(GameCharacter player) {
        if (player != null && item != null) {
            item.interact(player);
            item = null;
        }
    }
}

class Door extends WorldObject implements Interactive {
    private TriggerZone triggerZone;

    Door(int x, int y) {
        setPosition(x, y);
        triggerZone = new TriggerZone(x, y);
    }

    @Override
    public void interact(GameCharacter player) {
        if (player != null && triggerZone != null) triggerZone.interact(player);
    }

    public void addTriggerZone(TriggerZone tz) { triggerZone = tz; }
    public TriggerZone getTriggerZone()        { return triggerZone; }
}

class Stairs extends WorldObject implements Interactive {
    private TriggerZone triggerZone;

    Stairs(int x, int y) {
        setPosition(x, y);
        triggerZone = new TriggerZone(x, y);
    }

    @Override
    public void interact(GameCharacter player) {
        if (player != null && triggerZone != null) triggerZone.interact(player);
    }

    public void addTriggerZone(TriggerZone tz) { triggerZone = tz; }
    public TriggerZone getTriggerZone()        { return triggerZone; }
}

class Decoration extends WorldObject {
    private final String decorationType;
    Decoration(String decorationType) { this.decorationType = decorationType; }
    public String getDecorationType() { return decorationType; }
}

class Map {
    private final int width, height;
    private final List<int[][]> enemySpawns;
    private final List<Enemy> enemies;
    private final List<String> enemyTypes;
    private final List<int[][]> objectSpawns;
    private final List<TriggerZone> triggerZones;
    private final int gameCharacterStartX, gameCharacterStartY;
    private final worldObjectManager worldObjectManager;
    private final List<WorldObject> worldObjects;
    private List<int[]> solidTilePositions = new ArrayList<>();
    private TiledMapRenderer mapRenderer;

    Map(int width, int height, List<Enemy> enemies, List<int[][]> enemySpawns,
        List<int[][]> objectSpawns, List<TriggerZone> triggerZones,
        int playerStartX, int playerStartY, List<WorldObject> worldObjects) {
        this(width, height, enemies, enemySpawns, objectSpawns, triggerZones,
             playerStartX, playerStartY, worldObjects, null);
    }

    Map(int width, int height, List<Enemy> enemies, List<int[][]> enemySpawns,
        List<int[][]> objectSpawns, List<TriggerZone> triggerZones,
        int playerStartX, int playerStartY, List<WorldObject> worldObjects,
        List<String> enemyTypes) {
        this.width  = width;
        this.height = height;
        this.gameCharacterStartX = playerStartX;
        this.gameCharacterStartY = playerStartY;
        this.worldObjectManager  = new worldObjectManager();
        this.enemyTypes    = enemyTypes    != null ? new ArrayList<>(enemyTypes)    : new ArrayList<>();
        this.enemySpawns   = enemySpawns   != null ? new ArrayList<>(enemySpawns)   : new ArrayList<>();
        this.objectSpawns  = objectSpawns  != null ? new ArrayList<>(objectSpawns)  : new ArrayList<>();
        this.triggerZones  = triggerZones  != null ? new ArrayList<>(triggerZones)  : new ArrayList<>();
        this.enemies       = enemies       != null ? new ArrayList<>(enemies)       : new ArrayList<>();

        this.worldObjects = new ArrayList<>();
        if (worldObjects != null) {
            for (int i = 0; i < worldObjects.size(); i++) {
                WorldObject obj = worldObjects.get(i);
                if (objectSpawns != null && i < objectSpawns.size()) {
                    int[][] positions = objectSpawns.get(i);
                    if (positions != null && positions.length > 0 && positions[0].length >= 2)
                        obj.setPosition(positions[0][0], positions[0][1]);
                }
                worldObjectManager.addWorldObject(obj);
                this.worldObjects.add(obj);
            }
        }
    }

    public void setSolidTilePositions(List<int[]> positions) {
        solidTilePositions = positions != null ? new ArrayList<>(positions) : new ArrayList<>();
    }
    public List<int[]> getSolidTilePositions() { return solidTilePositions; }

    public void setMapRenderer(TiledMapRenderer renderer) { mapRenderer = renderer; }
    public TiledMapRenderer getMapRenderer()              { return mapRenderer; }

    public int getWidth()  { return width; }
    public int getHeight() { return height; }

    public int[] getGameCharacterStartPosition() { return new int[]{gameCharacterStartX, gameCharacterStartY}; }
    public List<Enemy>      getEnemies()       { return new ArrayList<>(enemies); }
    public List<int[][]>    getEnemySpawns()   { return new ArrayList<>(enemySpawns); }
    public List<String>     getEnemyTypes()    { return new ArrayList<>(enemyTypes); }
    public List<int[][]>    getObjectSpawns()  { return new ArrayList<>(objectSpawns); }
    public List<TriggerZone> getTriggerZones() { return new ArrayList<>(triggerZones); }
    public List<WorldObject> getWorldObjects() { return worldObjectManager.getWorldObjects(); }
}

class worldObjectManager {
    private final List<WorldObject> worldObjects = new ArrayList<>();

    public void addWorldObject(WorldObject obj)    { if (obj != null) worldObjects.add(obj); }
    public void removeWorldObject(WorldObject obj) { worldObjects.remove(obj); }
    public List<WorldObject> getWorldObjects()     { return new ArrayList<>(worldObjects); }
}

class TriggerZone extends Observable implements Interactive {
    private final int x, y, width = 2, height = 2;
    private String targetMap;

    TriggerZone(int x, int y)               { this.x = x; this.y = y; }
    TriggerZone(int x, int y, String target){ this.x = x; this.y = y; this.targetMap = target; }

    public int    getX()          { return x; }
    public int    getY()          { return y; }
    public int    getWidth()      { return width; }
    public int    getHeight()     { return height; }
    public String getTargetMap()  { return targetMap; }
    public void   setTargetMap(String t) { targetMap = t; }

    public boolean contains(int px, int py)          { return px < x + width && py < y + height; }
    public boolean isPlayerInZone(GameCharacter p)   { return p != null && contains(p.getX(), p.getY()); }

    @Override
    public void interact(GameCharacter player) {
        if (player != null && isPlayerInZone(player)) notifyObservers();
    }
}
