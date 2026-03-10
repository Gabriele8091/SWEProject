import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class World implements updatable, Observer {
    private final java.util.Map<String, Map> mapsByName;
    private final List<Map> maps;
    private final EntityManager entityManager;
    private final CollisionManager collisionManager;
    private final InputHandler inputHandler;
    private final worldObjectManager worldObjectManager;
    private GamePanel gamePanel;
    private final Set<Map> visitedMaps;
    private ProjectileSystem projectileSystem; // ← aggiunto

    private int currentMapIndex;
    private Map currentMap;
    private boolean pendingMapSwitch;
    private String pendingTargetMap; // Nome della mappa di destinazione
    private String previousMapName; // Nome della mappa di provenienza (per spawn coerente)
    private List<TriggerZone> triggerZones;

    public World(final List<Map> maps, final CollisionManager collisionManager,
                 final EntityManager entityManager, final InputHandler inputHandler,
                 final worldObjectManager worldObjectManager) {
        if (maps == null || maps.isEmpty()) {
            throw new IllegalArgumentException("Maps list cannot be null or empty");
        }
        this.entityManager = entityManager;
        this.worldObjectManager = worldObjectManager;
        this.collisionManager = collisionManager;
        this.inputHandler = inputHandler;
        this.maps = maps;
        this.mapsByName = new HashMap<>();
        this.visitedMaps = new HashSet<>();
        this.currentMapIndex = 0;
        this.currentMap = maps.get(0);
        this.pendingMapSwitch = false;
        this.pendingTargetMap = null;
        this.previousMapName = null;
        this.triggerZones = new ArrayList<>();
        this.gamePanel = null;

        // Initialize the first map
        initializeCurrentMap();
    }

    /**
     * Sets the game panel reference (for updating renderer on map change).
     */
    public void setGamePanel(final GamePanel panel) {
        this.gamePanel = panel;
    }

    /** Imposta il sistema proiettili — viene aggiornato ogni frame in update(). */
    public void setProjectileSystem(final ProjectileSystem ps) {
        this.projectileSystem = ps;
    }

    /**
     * Registra una mappa con un nome (usato per le transizioni tramite targetMap).
     * @param name nome del file mappa (es. "map1.json")
     * @param map la Map da registrare
     */
    public void registerMap(final String name, final Map map) {
        mapsByName.put(name, map);
        if (!maps.contains(map)) {
            maps.add(map);
        }
        System.out.println("[DEBUG] World.registerMap: Registrata mappa '" + name + "'");
    }

    private void initializeCurrentMap() {
        // Trova la posizione di spawn corretta
        int spawnX, spawnY;

        // Se arriviamo da un'altra mappa, cerca il trigger che punta alla mappa di provenienza
        if (previousMapName != null) {
            int[] triggerSpawn = findSpawnFromTrigger(previousMapName);
            if (triggerSpawn != null) {
                spawnX = triggerSpawn[0];
                spawnY = triggerSpawn[1];
                System.out.println("[DEBUG] World.initializeCurrentMap: Spawn coerente trovato da trigger -> (" + spawnX + ", " + spawnY + ")");
            } else {
                // Fallback alla posizione di default
                final int[] playerStart = currentMap.getGameCharacterStartPosition();
                spawnX = playerStart[0];
                spawnY = playerStart[1];
                System.out.println("[DEBUG] World.initializeCurrentMap: Nessun trigger trovato, uso default -> (" + spawnX + ", " + spawnY + ")");
            }
        } else {//TODO: il secondo if è uguale al primo, si può semplificare
            // Prima mappa, usa posizione di default
            final int[] playerStart = currentMap.getGameCharacterStartPosition();
            spawnX = playerStart[0];
            spawnY = playerStart[1];
            System.out.println("[DEBUG] World.initializeCurrentMap: Prima mappa, spawn default -> (" + spawnX + ", " + spawnY + ")");
        }

        // Save reference to existing player before clearing
        final GameCharacter existingPlayer = entityManager.getGameCharacter();

        // Clear all entities (including player temporarily)
        entityManager.clearEntities();

        // Restore or create player
        if (existingPlayer != null) {
            // Map switch - reuse existing player with new position
            System.out.println("[DEBUG] World.initializeCurrentMap: Riutilizzo player esistente");
            existingPlayer.setX(spawnX);
            existingPlayer.setY(spawnY);
            entityManager.addGameCharacter(existingPlayer);
        } else {
            // First initialization - create new player
            System.out.println("[DEBUG] World.initializeCurrentMap: Creazione nuovo player");
            entityManager.addGameCharacter(spawnX, spawnY, inputHandler);
        }

        // Spawn enemies ONLY if this map has not been visited before
        if (!visitedMaps.contains(currentMap)) {
            final List<int[][]> enemySpawns = currentMap.getEnemySpawns();
            final List<Enemy> enemies = currentMap.getEnemies();
            final List<String> enemyTypes = currentMap.getEnemyTypes();
            entityManager.spawns(enemySpawns, enemies, enemyTypes);
            visitedMaps.add(currentMap);
            System.out.println("[DEBUG] World.initializeCurrentMap: Prima visita - spawnati nemici");
        } else {
            System.out.println("[DEBUG] World.initializeCurrentMap: Mappa già visitata - NO respawn nemici");
        }

        // Update collision manager with world objects
        final List<WorldObject> worldObjects = currentMap.getWorldObjects();
        collisionManager.updateWorldObjects(worldObjects);

        // Update collision manager with solid tiles from Tiled
        List<int[]> solidTiles = currentMap.getSolidTilePositions();
        collisionManager.setSolidTiles(solidTiles);
        collisionManager.updateMapDimensions(currentMap.getWidth(), currentMap.getHeight());

        // Update game panel renderer if available
        if (gamePanel != null && currentMap.getMapRenderer() != null) {
            gamePanel.setMapRenderer(currentMap.getMapRenderer());
            System.out.println("[DEBUG] World.initializeCurrentMap: Aggiornato renderer mappa");
        }

        // Sync worldObjectManager with current map's objects
        final List<WorldObject> currentObjects = worldObjectManager.getWorldObjects();
        // Remove all old objects
        for (int i = currentObjects.size() - 1; i >= 0; i--) {
            worldObjectManager.removeWorldObject(currentObjects.get(i));
        }
        // Add all objects from current map
        for (final WorldObject obj : worldObjects) {
            worldObjectManager.addWorldObject(obj);
        }

        System.out.println("[DEBUG] World.initializeCurrentMap: Sincronizzati " + worldObjects.size() + " oggetti nel worldObjectManager");

        // Set trigger zones and register this World as observer
        final List<TriggerZone> zones = currentMap.getTriggerZones();
        setTriggerZones(zones);
    }

    public void setTriggerZones(final List<TriggerZone> triggerZones) {
        // Unregister from old trigger zones
        if (this.triggerZones != null) {
            for (final TriggerZone zone : this.triggerZones) {
                zone.removeObserver(this);
            }
        }

        // Set new trigger zones
        this.triggerZones = triggerZones != null ? new ArrayList<>(triggerZones) : new ArrayList<>();

        System.out.println("[DEBUG] World.setTriggerZones: Registrando " + this.triggerZones.size() + " trigger zones");

        // Register this World as observer for all new trigger zones
        for (final TriggerZone zone : this.triggerZones) {
            zone.addObserver(this);
            System.out.println("[DEBUG] World.setTriggerZones: Registrato observer per TriggerZone a (" + zone.getX() + ", " + zone.getY() + ")");
        }
    }

    public List<TriggerZone> getTriggerZones() {
        return new ArrayList<>(triggerZones);
    }

    public Map getCurrentMap() {
        return currentMap;
    }

    public void addMap(final Map map) {
        maps.add(map);
    }

    public void setPendingMapSwitch(final boolean pending) {
        this.pendingMapSwitch = pending;
    }

    public void switchToMap(final int index) {
        if (index >= 0 && index < maps.size()) {
            currentMapIndex = index;
        } else {
            throw new IndexOutOfBoundsException("Invalid map index");
        }
    }

    /**
     * Trova la posizione di spawn cercando un trigger nella mappa corrente che punta alla mappa di provenienza.
     * Restituisce una posizione ADIACENTE al trigger (non sopra) per evitare collisioni.
     * @param fromMapName Nome della mappa da cui si arriva
     * @return [x, y] posizione adiacente al trigger, o null se non trovato
     */
    private int[] findSpawnFromTrigger(String fromMapName) {
        List<TriggerZone> zones = currentMap.getTriggerZones();
        for (TriggerZone tz : zones) {
            if (fromMapName.equals(tz.getTargetMap())) {
                // Trovato! Spawn in posizione adiacente (non sopra il trigger)
                int triggerX = tz.getX();
                int triggerY = tz.getY();

                // Calcola posizione adiacente basata sulla posizione del trigger nella mappa
                int spawnX = triggerX;
                int spawnY = triggerY;

                int mapWidth = currentMap.getWidth();
                int mapHeight = currentMap.getHeight();

                // Se il trigger è vicino al bordo, spawna verso il centro della mappa
                if (triggerY <= 2) {
                    // Trigger in alto -> spawn sotto
                    spawnY = triggerY + 2;
                } else if (triggerY >= mapHeight - 3) {
                    // Trigger in basso -> spawn sopra
                    spawnY = triggerY - 2;
                } else if (triggerX <= 2) {
                    // Trigger a sinistra -> spawn a destra
                    spawnX = triggerX + 2;
                } else if (triggerX >= mapWidth - 3) {
                    // Trigger a destra -> spawn a sinistra
                    spawnX = triggerX - 2;
                } else {
                    // Trigger al centro -> spawn sotto di default
                    spawnY = triggerY + 1;
                }

                System.out.println("[DEBUG] Trigger trovato a (" + triggerX + ", " + triggerY +
                                  ") -> spawn adiacente a (" + spawnX + ", " + spawnY + ")");
                return new int[]{spawnX, spawnY};
            }
        }
        return null;
    }

    /**
     * Trova il nome della mappa corrente cercando nelle mappe registrate.
     */
    private String getCurrentMapName() {
        for (java.util.Map.Entry<String, Map> entry : mapsByName.entrySet()) {
            if (entry.getValue() == currentMap) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    public void update() {
        if (pendingMapSwitch) {
            // Salva il nome della mappa corrente prima di cambiare
            previousMapName = getCurrentMapName();
            System.out.println("[DEBUG] World.update: Mappa di provenienza = '" + previousMapName + "'");

            if (pendingTargetMap != null && mapsByName.containsKey(pendingTargetMap)) {
                // Cambio mappa tramite targetMap
                currentMap = mapsByName.get(pendingTargetMap);
                currentMapIndex = maps.indexOf(currentMap);
                System.out.println("[DEBUG] World.update: Cambio a mappa '" + pendingTargetMap + "'");
            } else {
                // Fallback: mappa successiva nell'ordine
                switchToMap((currentMapIndex + 1) % maps.size());
                currentMap = maps.get(currentMapIndex);
                System.out.println("[DEBUG] World.update: Cambio a mappa index " + currentMapIndex);
            }
            initializeCurrentMap();
            pendingMapSwitch = false;
            pendingTargetMap = null;
        }
        entityManager.update();
        if (projectileSystem != null) {
            projectileSystem.update();
        }
    }

    @Override
    public void update(final Observable observable) {
        // TriggerZone notified - check if all enemies are defeated
        if (observable instanceof TriggerZone triggerZone) {
            System.out.println("[DEBUG] World.update(Observable): TriggerZone notificato!");
            System.out.println("[DEBUG] World.update: targetMap=" + triggerZone.getTargetMap());
            final GameCharacter player = entityManager.getGameCharacter();
            final int totalEntities = entityManager.getEntities().size();
            System.out.println("[DEBUG] World.update: player=" + player + ", totalEntities=" + totalEntities);

            // Only allow map switch if player exists and all enemies are defeated
            // (entities.size() == 1 means only the player remains)
            if (player != null && totalEntities == 1) {
                System.out.println("[DEBUG] World.update: Tutti i nemici sconfitti! Cambio mappa...");
                pendingTargetMap = triggerZone.getTargetMap();
                setPendingMapSwitch(true);
            } else {
                System.out.println("[DEBUG] World.update: NON posso cambiare mappa - ci sono ancora " + (totalEntities - 1) + " nemici");
            }
        }
    }
}
