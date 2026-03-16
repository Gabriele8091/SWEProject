import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class World implements updatable, Observer {
    private final java.util.Map<String, Map> mapsByName = new HashMap<>();
    private final List<Map> maps;
    private final EntityManager entityManager;
    private final CollisionManager collisionManager;
    private final InputHandler inputHandler;
    private final worldObjectManager worldObjectManager;
    private final Set<Map> visitedMaps = new HashSet<>();
    private GamePanel gamePanel;
    private ProjectileSystem projectileSystem;

    private int currentMapIndex = 0;
    private Map currentMap;
    private boolean pendingMapSwitch = false;
    private String pendingTargetMap;
    private String previousMapName;
    private List<TriggerZone> triggerZones = new ArrayList<>();
    AttackSystem attackSystem;
    MovementSystem movementSystem;


    public GamePanel getGamePanel() {
        return gamePanel;
    }

    World(List<Map> maps, CollisionManager collisionManager,
          EntityManager entityManager, InputHandler inputHandler, AttackSystem attackSystem,
          worldObjectManager worldObjectManager,MovementSystem movementSystem) {
        if (maps == null || maps.isEmpty()) throw new IllegalArgumentException("Maps list cannot be null or empty");
        this.entityManager     = entityManager;
        this.worldObjectManager = worldObjectManager;
        this.collisionManager  = collisionManager;
        this.inputHandler      = inputHandler;
        this.maps              = maps;
        this.currentMap        = maps.get(0);
        this.attackSystem=attackSystem;
        this.movementSystem = movementSystem;

        initializeCurrentMap();
    }

    public void setGamePanel(GamePanel panel)            { gamePanel = panel; }
    public void setProjectileSystem(ProjectileSystem ps) { projectileSystem = ps; }
    public Map  getCurrentMap()                          { return currentMap; }

    public void registerMap(String name, Map map) {
        mapsByName.put(name, map);
        if (!maps.contains(map)) maps.add(map);
    }

    private void initializeCurrentMap() {
        int[] spawn;
        if (previousMapName != null) {
            int[] ts = findSpawnFromTrigger(previousMapName);
            spawn = ts != null ? ts : currentMap.getGameCharacterStartPosition();
        } else {
            spawn = currentMap.getGameCharacterStartPosition();
        }

        GameCharacter existing = entityManager.getGameCharacter();
        entityManager.clearEntities();

        if (existing != null) {
            existing.setX(spawn[0]); existing.setY(spawn[1]);
            entityManager.addGameCharacter(existing);
        } else {
            entityManager.addGameCharacter(spawn[0], spawn[1], inputHandler,attackSystem,movementSystem);
        }

        if (!visitedMaps.contains(currentMap)) {
            entityManager.spawns(currentMap.getEnemySpawns(), currentMap.getEnemies(), currentMap.getEnemyTypes(),attackSystem,movementSystem);
            visitedMaps.add(currentMap);
        }

        List<WorldObject> worldObjects = currentMap.getWorldObjects();
        collisionManager.updateWorldObjects(worldObjects);
        collisionManager.setSolidTiles(currentMap.getSolidTilePositions());
        collisionManager.updateMapDimensions(currentMap.getWidth(), currentMap.getHeight());

        if (gamePanel != null && currentMap.getMapRenderer() != null)
            gamePanel.setMapRenderer(currentMap.getMapRenderer());

        // Sync worldObjectManager
        List<WorldObject> current = worldObjectManager.getWorldObjects();
        for (int i = current.size() - 1; i >= 0; i--) worldObjectManager.removeWorldObject(current.get(i));
        for (WorldObject obj : worldObjects) worldObjectManager.addWorldObject(obj);

        setTriggerZones(currentMap.getTriggerZones());
    }

    public void setTriggerZones(List<TriggerZone> zones) {
        if (triggerZones != null) triggerZones.forEach(z -> z.removeObserver(this));
        triggerZones = zones != null ? new ArrayList<>(zones) : new ArrayList<>();
        triggerZones.forEach(z -> z.addObserver(this));
    }

    public List<TriggerZone> getTriggerZones() { return new ArrayList<>(triggerZones); }

    public void addMap(Map map) { maps.add(map); }

    public void switchToMap(int index) {
        if (index < 0 || index >= maps.size()) throw new IndexOutOfBoundsException("Invalid map index");
        currentMapIndex = index;
    }

    private int[] findSpawnFromTrigger(String fromMapName) {
        for (TriggerZone tz : currentMap.getTriggerZones()) {
            if (!fromMapName.equals(tz.getTargetMap())) continue;
            int tx = tz.getX(), ty = tz.getY();
            int mw = currentMap.getWidth(), mh = currentMap.getHeight();
            int sx = tx, sy = ty;
            if      (ty <= 2)        sy = ty + 2;
            else if (ty >= mh - 3)   sy = ty - 2;
            else if (tx <= 2)        sx = tx + 2;
            else if (tx >= mw - 3)   sx = tx - 2;
            else                     sy = ty + 1;
            return new int[]{sx, sy};
        }
        return null;
    }

    private String getCurrentMapName() {
        return mapsByName.entrySet().stream()
            .filter(e -> e.getValue() == currentMap)
            .map(java.util.Map.Entry::getKey)
            .findFirst().orElse(null);
    }

    @Override
    public void update() {
        if (pendingMapSwitch) {
            previousMapName = getCurrentMapName();
            if (pendingTargetMap != null && mapsByName.containsKey(pendingTargetMap)) {
                currentMap = mapsByName.get(pendingTargetMap);
                currentMapIndex = maps.indexOf(currentMap);
            } else {
                switchToMap((currentMapIndex + 1) % maps.size());
                currentMap = maps.get(currentMapIndex);
            }
            initializeCurrentMap();
            pendingMapSwitch = false;
            pendingTargetMap = null;
        }
        entityManager.update();
        if (projectileSystem != null) projectileSystem.update();
    }

    @Override
    public void update(Observable observable) {
        if (observable instanceof TriggerZone tz) {
            GameCharacter player = entityManager.getGameCharacter();
            if (player != null && entityManager.getEntities().size() == 1) {
                pendingTargetMap = tz.getTargetMap();
                pendingMapSwitch = true;
            }
        }
    }
    public Chest addSinleItemChest(int x, int y, Item item) {
        Chest chest = new Chest(item);
        chest.setPosition(x, y);
        worldObjectManager.addWorldObject(chest);
        collisionManager.updateWorldObjects(worldObjectManager.getWorldObjects());
        return chest;
    }
}
