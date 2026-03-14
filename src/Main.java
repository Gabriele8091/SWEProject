import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

public class Main {
    private static final String GAME_TITLE = "Dungeon Game";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { createAndShowGame(); }
            catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Error starting game: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void createAndShowGame() {
        TiledGameIntegration tiledMap1 = new TiledGameIntegration("tmjs/map1.tmj");
        TiledGameIntegration tiledMap2 = new TiledGameIntegration("tmjs/Map2.tmj");
        TiledGameIntegration tiledMap3 = new TiledGameIntegration("tmjs/castle_entrance.tmj");
        TiledGameIntegration tiledMap4 = new TiledGameIntegration("tmjs/castle_lvl1.tmj");
        TiledGameIntegration tiledMap5 = new TiledGameIntegration("tmjs/castle_lvl2.tmj");

        final worldObjectManager worldObjManager = new worldObjectManager();
        final CollisionManager collisionManager  = new CollisionManager(
                new ArrayList<>(), tiledMap1.getMapWidthInTiles(), tiledMap1.getMapHeightInTiles(), new ArrayList<>());
        final InputHandler inputHandler          = new InputHandler();

        final EntityManager entityManager        = new EntityManager(collisionManager, null, null, null);

        final AttackSystem       attackSystem       = new AttackSystem(entityManager);
        final MovementSystem     movementSystem     = new MovementSystem(collisionManager, entityManager);
        final InteractionSystem  interactionSystem  = new InteractionSystem(worldObjManager);
        final ProjectileSystem   projectileSystem   = new ProjectileSystem(collisionManager, entityManager);
        attackSystem.setProjectileSystem(projectileSystem);
        entityManager.setAttackSystem(attackSystem);
        entityManager.setMovementSystem(movementSystem);
        entityManager.setInteractionSystem(interactionSystem);

        fillChests(tiledMap1, new HealthPotion(), new Sword(), new Bow());
        fillChests(tiledMap2, new Fireball(), new ManaPotion());
        fillChests(tiledMap3, new StormStrike());

        final Map map1 = createMap(tiledMap1, 6,  30, null,           new int[][]{{5,5},{20,8},{12,15}}, null, null, null);
        final Map map2 = createMap(tiledMap2, 5,  10, new int[][]{{10,10},{20,15}}, null, null, null, null);
        final Map map3 = createMap(tiledMap3, 8,  12, null, null, null, new int[][]{{8,6},{18,10}}, null);
        final Map map4 = createMap(tiledMap4, 12, 18, null, null, new int[][]{{10,10},{20,15}}, null, null);
        final Map map5 = createMap(tiledMap5, 15, 20, null, null, null, null,
                new int[][]{{tiledMap5.getMapWidthInTiles()/2, tiledMap5.getMapHeightInTiles()/2}});

        configureAllTriggers(tiledMap1, "Map2.tmj");
        configureByHalf(tiledMap2, false, 16, "map1.tmj",          "castle_entrance.tmj");
        configureByHalf(tiledMap3, true,  16, "Map2.tmj",          "castle_lvl1.tmj");
        configureByHalf(tiledMap4, false, 16, "castle_entrance.tmj","castle_lvl2.tmj");
        configureAllTriggers(tiledMap5, "castle_lvl1.tmj");

        map1.setMapRenderer(createRendererForMap1(tiledMap1));
        map2.setMapRenderer(createRendererForMap1(tiledMap2));
        map3.setMapRenderer(createRendererForCastle(tiledMap3));
        map4.setMapRenderer(createRendererForCastle(tiledMap4));
        map5.setMapRenderer(createRendererForCastle(tiledMap5));

        map1.setSolidTilePositions(solidTiles(tiledMap1));
        map2.setSolidTilePositions(solidTiles(tiledMap2));
        map3.setSolidTilePositions(tiledMap3.getCollisionTilePositions("Livello tile 2"));
        map4.setSolidTilePositions(tiledMap4.getCollisionTilePositions("Livello tile 2"));
        map5.setSolidTilePositions(tiledMap5.getCollisionTilePositions("Livello tile 2"));

        final List<Map> maps = List.of(map1, map2, map3, map4, map5);
        final GameLoop gameLoop = new GameLoop(collisionManager, entityManager, new ArrayList<>(maps), inputHandler, worldObjManager);

        final World world = gameLoop.getWorld();
        world.registerMap("map1.tmj",           map1);
        world.registerMap("Map2.tmj",           map2);
        world.registerMap("castle_entrance.tmj",map3);
        world.registerMap("castle_lvl1.tmj",    map4);
        world.registerMap("castle_lvl2.tmj",    map5);

        final UIManager  uiManager  = new UIManager(entityManager);
        final GamePanel  gamePanel  = new GamePanel(entityManager, world, projectileSystem, uiManager);
        gamePanel.setMapRenderer(map1.getMapRenderer());
        world.setGamePanel(gamePanel);
        world.setProjectileSystem(projectileSystem);
        gamePanel.addKeyListener(inputHandler);
        gamePanel.addMouseListener(inputHandler.createMouseAdapter());
        gameLoop.setGamePanel(gamePanel);
        inputHandler.setGamePanel(gamePanel);

        WordlHooks wordlHooks = new WordlHooks(world, gamePanel);
        entityManager.setWorldHooks(wordlHooks);

        final JFrame frame = new JFrame(GAME_TITLE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setUndecorated(true);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.add(gamePanel);
        frame.setVisible(true);
        inputHandler.setGameFrame(frame);
        gamePanel.requestFocusInWindow();
        gameLoop.start();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static List<int[]> solidTiles(TiledGameIntegration t) {
        List<int[]> tiles = t.getCollisionTilePositions("Livello tile 2");
        if (tiles.isEmpty()) tiles = t.getCollisionTilePositions("Livello tile 3");
        return tiles;
    }

    private static void fillChests(TiledGameIntegration tiled, Item... items) {
        for (int i = 0; i < items.length; i++) {
            Chest c = tiled.getChest(i);
            if (c != null) c.setItem(items[i]);
        }
    }

    private static Map createMap(TiledGameIntegration tiled, int startX, int startY,
                                 int[][] zombieSpawns, int[][] batSpawns,
                                 int[][] knightSpawns, int[][] skeletonSpawns, int[][] bossSpawns) {
        List<String>  enemyTypes  = new ArrayList<>();
        List<int[][]> enemySpawns = new ArrayList<>();
        addSpawn(enemyTypes, enemySpawns, "Zombie",   zombieSpawns);
        addSpawn(enemyTypes, enemySpawns, "Bat",      batSpawns);
        addSpawn(enemyTypes, enemySpawns, "Knight",   knightSpawns);
        addSpawn(enemyTypes, enemySpawns, "Skeleton", skeletonSpawns);
        addSpawn(enemyTypes, enemySpawns, "Boss",     bossSpawns);
        return new Map(tiled.getMapWidthInTiles(), tiled.getMapHeightInTiles(),
                new ArrayList<>(), enemySpawns, new ArrayList<>(),
                tiled.getTriggerZones(), startX, startY,
                tiled.getAllWorldObjects(), enemyTypes);
    }

    private static void addSpawn(List<String> types, List<int[][]> spawns, String type, int[][] pts) {
        if (pts != null && pts.length > 0) { types.add(type); spawns.add(pts); }
    }

    private static void configureAllTriggers(TiledGameIntegration tiled, String target) {
        tiled.getTriggerZones().forEach(tz -> tz.setTargetMap(target));
        tiled.getDoors() .forEach(d -> d.getTriggerZone().setTargetMap(target));
        tiled.getStairs().forEach(s -> s.getTriggerZone().setTargetMap(target));
    }

    private static void configureByHalf(TiledGameIntegration tiled, boolean useX, int threshold,
                                        String targetAbove, String targetBelow) {
        List<TriggerZone> allZones = new ArrayList<>(tiled.getTriggerZones());
        tiled.getDoors() .forEach(d -> allZones.add(d.getTriggerZone()));
        tiled.getStairs().forEach(s -> allZones.add(s.getTriggerZone()));
        for (TriggerZone tz : allZones) {
            int coord = useX ? tz.getX() : tz.getY();
            tz.setTargetMap(coord > threshold ? targetAbove : targetBelow);
        }
    }

    public static TiledMapRenderer createRendererForMap1(TiledGameIntegration integration) {
        TiledMapRenderer r = new TiledMapRenderer(integration);
        r.addTileset(1, "pngs/sheet (1).png", 16, 16, 24);
        return r;
    }

    public static TiledMapRenderer createRendererForCastle(TiledGameIntegration integration) {
        TiledMapRenderer r = new TiledMapRenderer(integration);
        r.addTileset(1,    "pngs/mainlevbuild.png", 16, 16, 64);
        r.addTileset(2561, "pngs/sheet (1).png",    16, 16, 24);
        return r;
    }
}
