import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Main class - Entry point for the game.
 * Sets up all game systems and creates the game window.
 * Uses Tiled maps loaded from TMJ files.
 */
public class Main {
    private static final String GAME_TITLE = "Dungeon Game - Tiled Maps";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Create and show the game
                createAndShowGame();
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                    "Error starting game: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void createAndShowGame() {
        System.out.println("=== INIZIALIZZAZIONE GIOCO CON MAPPE TILED ===");

        // 1. Load Tiled maps
        TiledGameIntegration tiledMap1 = new TiledGameIntegration("tmjs/map1.tmj");
        TiledGameIntegration tiledMap2 = new TiledGameIntegration("tmjs/Map2.tmj");
        TiledGameIntegration tiledMap3 = new TiledGameIntegration("tmjs/castle_entrance.tmj");
        TiledGameIntegration tiledMap4 = new TiledGameIntegration("tmjs/castle_lvl1.tmj");
        TiledGameIntegration tiledMap5 = new TiledGameIntegration("tmjs/castle_lvl2.tmj");

        // Get map dimensions from Tiled
        int mapWidth = tiledMap1.getMapWidthInTiles();
        int mapHeight = tiledMap1.getMapHeightInTiles();

        System.out.println("[DEBUG] Map dimensions: " + mapWidth + "x" + mapHeight + " tiles");

        // 2. Create world object manager
        final worldObjectManager worldObjManager = new worldObjectManager();

        // 3. Create collision manager
        final List<Entity> entities = new ArrayList<>();
        final List<WorldObject> worldObjects = new ArrayList<>();
        final CollisionManager collisionManager = new CollisionManager(entities, mapWidth, mapHeight, worldObjects);

        // 4. Create input handler
        final InputHandler inputHandler = new InputHandler();

        // 5. Create EntityManager with two-phase initialization
        final EntityManager entityManager = new EntityManager(collisionManager, null, null, null);

       // Create systems
        final AttackSystem attackSystem = new AttackSystem(entityManager);
        final MovementSystem movementSystem = new MovementSystem(collisionManager, entityManager);
        final InteractionSystem interactionSystem = new InteractionSystem(worldObjManager);
        // ProjectileSystem: dipende da CollisionManager e EntityManager
        final ProjectileSystem projectileSystem = new ProjectileSystem(collisionManager, entityManager);
        attackSystem.setProjectileSystem(projectileSystem);

        // Set systems in EntityManager
        entityManager.setAttackSystem(attackSystem);
        entityManager.setMovementSystem(movementSystem);
        entityManager.setInteractionSystem(interactionSystem);

        // 6. Fill chests BEFORE creating maps (so objects are already filled)
        fillChestsMap1(tiledMap1);
        fillChestsMap2(tiledMap2);

        // Map 1 - 3 batsaaaaaaa
        final int[][] batSpawnsMap1 = {{5, 5}, {20, 8}, {12, 15}};
        final Map map1 = createMapFromTiled(tiledMap1, 6, 30, null, batSpawnsMap1, null, null, null);

        // Map 2 - 2 zombies
        final int[][] zombieSpawnsMap2 = {{10, 10}, {20, 15}};
        final Map map2 = createMapFromTiled(tiledMap2, 5, 10, zombieSpawnsMap2, null, null, null, null);

        // Map 3 (castle entrance) - no enemies
        final int[][] skeletonSpawnsMap3 = {{8, 6}, {18, 10}};

        final Map map3 = createMapFromTiled(tiledMap3, 8, 12, null, null, null, skeletonSpawnsMap3, null);

        // Map 4 (castle lvl1) - 2 knights + 2 skeleton in posizioni casuali
        final int[][] knightSpawnsMap4 = {{10, 10}, {20, 15}};
        final Map map4 = createMapFromTiled(tiledMap4, 12, 18, null, null, knightSpawnsMap4, null, null);

        // Map 5 (castle lvl2) - 1 boss in posizione casuale
        final int mapW5 = tiledMap5.getMapWidthInTiles();
        final int mapH5 = tiledMap5.getMapHeightInTiles();
        final int[][] bossSpawnsMap5 = {{mapW5 / 2, mapH5 / 2}};
        final Map map5 = createMapFromTiled(tiledMap5, 15, 20, null, null, null, null, bossSpawnsMap5);

        // 7b. Configure trigger zones based on position
        // map1: tutte le porte vanno a map2 (sono tutte in alto)
        configureAllTriggers(tiledMap1, "Map2.tmj");

        // map2: porte in basso (y > 16) -> map1, porte in alto (y <= 16) -> castle_entrance
        configureByHalf(tiledMap2, false, 16, "map1.tmj", "castle_entrance.tmj");

        // castle_entrance: a sinistra (x <= 16) -> castle_lvl1, a destra (x > 16) -> map2
        configureByHalf(tiledMap3, true, 16, "Map2.tmj", "castle_lvl1.tmj");

        // castle_lvl1: in alto (y <= 16) -> castle_lvl2, in basso (y > 16) -> castle_entrance
        configureByHalf(tiledMap4, false, 16, "castle_entrance.tmj", "castle_lvl2.tmj");

        // castle_lvl2: tutte le scale vanno a lvl1
        configureAllTriggers(tiledMap5, "castle_lvl1.tmj");

        // 8. Create renderers for each map
        TiledMapRenderer renderer1 = createRendererForMap1(tiledMap1);
        TiledMapRenderer renderer2 = createRendererForMap1(tiledMap2); // Map2 uses same tileset
        TiledMapRenderer renderer3 = createRendererForCastle(tiledMap3);
        TiledMapRenderer renderer4 = createRendererForCastle(tiledMap4);
        TiledMapRenderer renderer5 = createRendererForCastle(tiledMap5);

        // 9. Set renderers and collision data for each map
        map1.setMapRenderer(renderer1);
        map2.setMapRenderer(renderer2);
        map3.setMapRenderer(renderer3);
        map4.setMapRenderer(renderer4);
        map5.setMapRenderer(renderer5);

        // Extract solid tiles from layer 2 (collision layer)
        List<int[]> solidTiles1 = tiledMap1.getCollisionTilePositions("Livello tile 2");
        List<int[]> solidTiles2 = tiledMap2.getCollisionTilePositions("Livello tile 2");
        List<int[]> solidTiles3 = tiledMap3.getCollisionTilePositions("Livello tile 2");
        List<int[]> solidTiles4 = tiledMap4.getCollisionTilePositions("Livello tile 2");
        List<int[]> solidTiles5 = tiledMap5.getCollisionTilePositions("Livello tile 2");

        // Also check for "Livello tile 3" if layer 2 doesn't exist
        if (solidTiles1.isEmpty()) {
            solidTiles1 = tiledMap1.getCollisionTilePositions("Livello tile 3");
        }
        if (solidTiles2.isEmpty()) {
            solidTiles2 = tiledMap2.getCollisionTilePositions("Livello tile 3");
        }
        map1.setSolidTilePositions(solidTiles1);
        map2.setSolidTilePositions(solidTiles2);
        map3.setSolidTilePositions(solidTiles3);
        map4.setSolidTilePositions(solidTiles4);
        map5.setSolidTilePositions(solidTiles5);

        final List<Map> maps = new ArrayList<>();
        maps.add(map1);
        maps.add(map2);
        maps.add(map3);
        maps.add(map4);
        maps.add(map5);

        // 10. Create game loop
        final GameLoop gameLoop = new GameLoop(collisionManager, entityManager, maps, inputHandler, worldObjManager);

        // 11. Register maps by name for TriggerZone transitions
        final World world = gameLoop.getWorld();
        world.registerMap("map1.tmj", map1);
        world.registerMap("Map2.tmj", map2);
        world.registerMap("castle_entrance.tmj", map3);
        world.registerMap("castle_lvl1.tmj", map4);
        world.registerMap("castle_lvl2.tmj", map5);

        // 12. Create game panel with Tiled renderer
        final UIManager uiManager = new UIManager(entityManager);
        final GamePanel gamePanel = new GamePanel(entityManager, world, projectileSystem, uiManager);
        gamePanel.setMapRenderer(renderer1);  // Set initial renderer// Collega sistema proiettili al rendering
        world.setGamePanel(gamePanel);        // Set reference for map changes
        world.setProjectileSystem(projectileSystem); // Aggiorna proiettili ogni frame
        gamePanel.addKeyListener(inputHandler);
        gamePanel.addMouseListener(inputHandler.createMouseAdapter());
        gameLoop.setGamePanel(gamePanel);
        inputHandler.setGamePanel(gamePanel);

        // 13. Create fullscreen window
        final JFrame frame = new JFrame(GAME_TITLE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setUndecorated(true);  // Rimuove bordi e barra del titolo
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);  // Massimizza a schermo intero
        frame.add(gamePanel);
        frame.setVisible(true);

        // Passa il frame all'InputHandler per il toggle fullscreen
        inputHandler.setGameFrame(frame);

        // 14. Focus and start
        gamePanel.requestFocusInWindow();
        gameLoop.start();

        System.out.println("=== GIOCO AVVIATO CON MAPPE TILED (FULLSCREEN) ===");
        System.out.println("Controls: WASD=Move, X=Attack, E=Interact, F=Use, →=Swap, F11=Fullscreen, ESC=Pause");
    }

    /**
     * Creates a Map from TiledGameIntegration data.
     */
    private static Map createMapFromTiled(TiledGameIntegration tiled,
                                          int playerStartX, int playerStartY) {
        return createMapFromTiled(tiled, playerStartX, playerStartY, null, null, null, null, null);
    }

    /**
     * Creates a Map from TiledGameIntegration data with zombie spawns.
     */
    private static Map createMapFromTiled(TiledGameIntegration tiled,
                                          int playerStartX, int playerStartY,
                                          int[][] zombieSpawns, int[][] batSpawns,
                                          int[][] knightSpawns, int[][] skeletonSpawns,
                                          int[][] bossSpawns) {
        int width  = tiled.getMapWidthInTiles();
        int height = tiled.getMapHeightInTiles();

        List<WorldObject> worldObjects = tiled.getAllWorldObjects();
        List<TriggerZone> triggerZones = tiled.getTriggerZones();
        List<String>      enemyTypes      = new ArrayList<>();
        List<int[][]>     enemySpawnsList = new ArrayList<>();
        List<int[][]>     objectSpawns    = new ArrayList<>();

        if (zombieSpawns   != null && zombieSpawns.length   > 0) { enemyTypes.add("Zombie");   enemySpawnsList.add(zombieSpawns);   }
        if (batSpawns      != null && batSpawns.length      > 0) { enemyTypes.add("Bat");      enemySpawnsList.add(batSpawns);      }
        if (knightSpawns   != null && knightSpawns.length   > 0) { enemyTypes.add("Knight");   enemySpawnsList.add(knightSpawns);   }
        if (skeletonSpawns != null && skeletonSpawns.length > 0) { enemyTypes.add("Skeleton"); enemySpawnsList.add(skeletonSpawns); }
        if (bossSpawns     != null && bossSpawns.length     > 0) { enemyTypes.add("Boss");     enemySpawnsList.add(bossSpawns);     }

        System.out.println("[DEBUG] Created map from Tiled: " + width + "x" + height +
                          ", objects=" + worldObjects.size() + ", triggers=" + triggerZones.size());

        return new Map(width, height, new ArrayList<>(), enemySpawnsList,
                      objectSpawns, triggerZones, playerStartX, playerStartY, worldObjects, enemyTypes);
    }

    /**
     * Configura TUTTE le trigger zones di una mappa con una singola destinazione.
     */
    private static void configureAllTriggers(TiledGameIntegration tiled, String targetMap) {
        int count = 0;
        for (TriggerZone tz : tiled.getTriggerZones()) {
            tz.setTargetMap(targetMap);
            count++;
        }
        for (Door door : tiled.getDoors()) {
            door.getTriggerZone().setTargetMap(targetMap);
            count++;
        }
        for (Stairs stair : tiled.getStairs()) {
            stair.getTriggerZone().setTargetMap(targetMap);
            count++;
        }
        System.out.println("[DEBUG] configureAllTriggers: " + count + " trigger -> " + targetMap);
    }

    /**
     * Configura le trigger zones dividendo a metà la mappa.
     * @param tiled L'integrazione Tiled
     * @param useX true = divide per X (sinistra/destra), false = divide per Y (alto/basso)
     * @param threshold Il punto di divisione (metà mappa in tile)
     * @param targetAbove Destinazione per trigger con coord > threshold (destra o basso)
     * @param targetBelow Destinazione per trigger con coord <= threshold (sinistra o alto)
     */
    private static void configureByHalf(TiledGameIntegration tiled, boolean useX, int threshold,
                                        String targetAbove, String targetBelow) {
        int countAbove = 0, countBelow = 0;

        for (TriggerZone tz : tiled.getTriggerZones()) {
            int coord = useX ? tz.getX() : tz.getY();
            if (coord > threshold) {
                tz.setTargetMap(targetAbove);
                countAbove++;
            } else {
                tz.setTargetMap(targetBelow);
                countBelow++;
            }
        }
        for (Door door : tiled.getDoors()) {
            TriggerZone tz = door.getTriggerZone();
            int coord = useX ? tz.getX() : tz.getY();
            if (coord > threshold) {
                tz.setTargetMap(targetAbove);
                countAbove++;
            } else {
                tz.setTargetMap(targetBelow);
                countBelow++;
            }
        }
        for (Stairs stair : tiled.getStairs()) {
            TriggerZone tz = stair.getTriggerZone();
            int coord = useX ? tz.getX() : tz.getY();
            if (coord > threshold) {
                tz.setTargetMap(targetAbove);
                countAbove++;
            } else {
                tz.setTargetMap(targetBelow);
                countBelow++;
            }
        }
        String axis = useX ? "X" : "Y";
        System.out.println("[DEBUG] configureByHalf " + axis + ">" + threshold + ": " +
                          countAbove + " -> " + targetAbove + ", " + countBelow + " -> " + targetBelow);
    }


    /**
     * Fill chests in map1 with items.
     */
    private static void fillChestsMap1(TiledGameIntegration tiled) {
        // map1.tmj has 4 chests
        Chest c0 = tiled.getChest(0);
        if (c0 != null) c0.setItem(new HealthPotion());

        Chest c1 = tiled.getChest(1);
        if (c1 != null) c1.setItem(new Sword());

        Chest c2 = tiled.getChest(2);
        if (c2 != null) c2.setItem(new Bow());

        // Leave other chests empty or add more items
        System.out.println("[DEBUG] Filled chests in map1");
    }

    /**
     * Fill chests in map2 with items.
     */
    private static void fillChestsMap2(TiledGameIntegration tiled) {
        // Map2.tmj has 4 chests
        Chest c0 = tiled.getChest(0);
        if (c0 != null) c0.setItem(new Fireball());

        Chest c1 = tiled.getChest(1);
        if (c1 != null) c1.setItem(new ManaPotion());

        System.out.println("[DEBUG] Filled chests in map2");
    }

    // ==================== METODI PER MAPPE TILED ====================

    /**
     * Crea un renderer per la mappa 1 (usa sheet (1).png).
     *
     * ESEMPIO DI UTILIZZO:
     * <pre>
     * TiledGameIntegration integration = new TiledGameIntegration("tmjs/map1.tmj");
     * TiledMapRenderer renderer = createRendererForMap1(integration);
     *
     * // Nel metodo paintComponent del GamePanel:
     * renderer.renderAllLayers((Graphics2D) g);
     * </pre>
     */
    public static TiledMapRenderer createRendererForMap1(TiledGameIntegration integration) {
        TiledMapRenderer renderer = new TiledMapRenderer(integration);
        // map1.tmj usa solo sheet (1).png con firstgid=1
        // Il PNG ha 24 colonne (384px / 16px = 24)
        renderer.addTileset(1, "pngs/sheet (1).png", 16, 16, 24);
        return renderer;
    }

    /**
     * Crea un renderer per le mappe del castello (castle_lvl1, castle_lvl2, castle_entrance).
     * Usano due tilesets: mainlevbuild.png e sheet (1).png.
     *
     * ESEMPIO DI UTILIZZO:
     * <pre>
     * TiledGameIntegration integration = new TiledGameIntegration("tmjs/castle_lvl1.tmj");
     * TiledMapRenderer renderer = createRendererForCastle(integration);
     *
     * // Nel metodo paintComponent del GamePanel:
     * renderer.renderAllLayers((Graphics2D) g);
     * </pre>
     */
    public static TiledMapRenderer createRendererForCastle(TiledGameIntegration integration) {
        TiledMapRenderer renderer = new TiledMapRenderer(integration);
        // castle_lvl1.tmj usa:
        // - castle.tsx (mainlevbuild.png) con firstgid=1, 64 colonne (1024px / 16px = 64)
        // - sheet (1).tsx con firstgid=2561, 24 colonne
        renderer.addTileset(1, "pngs/mainlevbuild.png", 16, 16, 64);
        renderer.addTileset(2561, "pngs/sheet (1).png", 16, 16, 24);
        return renderer;
    }

    /**
     * Crea una mappa di gioco da un file Tiled.
     * Gli oggetti (Door, Stairs, Chest, TriggerZone) sono estratti automaticamente.
     * I contenuti delle chest e i nemici devono essere aggiunti manualmente.
     *
     * @param jsonPath Percorso del file .tmj (es. "tmjs/map1.tmj")
     * @param collisionLayerName Nome del layer di collisione (es. "Livello tile 2")
     * @param playerStartX Posizione iniziale X del player
     * @param playerStartY Posizione iniziale Y del player
     * @return Una TiledMapData con integration, renderer e mappa
     */
    public static TiledMapData loadTiledMap(String jsonPath, String collisionLayerName,
                                            int playerStartX, int playerStartY) {
        // Carica la mappa Tiled
        TiledGameIntegration integration = new TiledGameIntegration(jsonPath);

        // Crea il renderer appropriato
        TiledMapRenderer renderer;
        if (jsonPath.contains("castle")) {
            renderer = createRendererForCastle(integration);
        } else {
            renderer = createRendererForMap1(integration);
        }

        // Estrai dimensioni
        int mapWidth = integration.getMapWidthInTiles();
        int mapHeight = integration.getMapHeightInTiles();

        // Estrai oggetti da Tiled
        List<WorldObject> worldObjects = integration.getAllWorldObjects();
        List<TriggerZone> triggerZones = integration.getTriggerZones();

        // Crea la mappa (senza nemici - vanno aggiunti manualmente)
        List<Enemy> enemyTemplates = new ArrayList<>();
        List<int[][]> enemySpawns = new ArrayList<>();
        List<int[][]> objectSpawns = new ArrayList<>();

        Map map = new Map(mapWidth, mapHeight, enemyTemplates, enemySpawns,
                         objectSpawns, triggerZones, playerStartX, playerStartY, worldObjects);

        return new TiledMapData(integration, renderer, map);
    }
}

/**
 * Container per i dati di una mappa Tiled.
 * Contiene l'integration per accedere ai dati, il renderer per disegnare,
 * e la Map per il gameplay.
 */
class TiledMapData {
    private final TiledGameIntegration integration;
    private final TiledMapRenderer renderer;
    private final Map map;

    public TiledMapData(TiledGameIntegration integration, TiledMapRenderer renderer, Map map) {
        this.integration = integration;
        this.renderer = renderer;
        this.map = map;
    }

    public TiledGameIntegration getIntegration() { return integration; }
    public TiledMapRenderer getRenderer() { return renderer; }
    public Map getMap() { return map; }

    /**
     * Aggiunge nemici alla mappa.
     * @param templates Lista di template nemici
     * @param spawns Lista di spawn points per ogni template
     */
    public void addEnemies(List<Enemy> templates, List<int[][]> spawns) {
        // I nemici vengono gestiti dall'EntityManager
        System.out.println("[TILED] Aggiunti " + templates.size() + " template nemici");
    }

    /**
     * Riempie una chest estratta da Tiled con un item.
     * @param chestIndex Indice della chest (ordine di parsing)
     * @param item Item da inserire nella chest
     */
    public void fillChest(int chestIndex, Item item) {
        Chest chest = integration.getChest(chestIndex);
        if (chest != null) {
            chest.setItem(item);
            System.out.println("[TILED] Chest " + chestIndex + " riempita con " + item.getClass().getSimpleName());
        }
    }
}
