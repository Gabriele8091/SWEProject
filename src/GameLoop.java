import java.util.List;

final class GameLoop implements Runnable {
    private static final int  TARGET_FPS  = 60;
    private static final long OPTIMAL_NS  = 1_000_000_000L / TARGET_FPS;
    private static final long FPS_INTERVAL_MS = 1000;

    private final EntityManager      entityManager;
    private final World              world;
    private final InputHandler       inputHandler;
    private GamePanel                gamePanel;
    private boolean                  running;

    GameLoop(CollisionManager collisionManager, EntityManager entityManager,
             List<Map> maps, InputHandler inputHandler,
             worldObjectManager worldObjectManager,AttackSystem attackSystem,MovementSystem movementSystem) {
        this.entityManager = entityManager;
        this.inputHandler  = inputHandler;
        this.world = new World(maps, collisionManager, entityManager, inputHandler, attackSystem,worldObjectManager,movementSystem);
    }

    public World         getWorld()         { return world; }
    public EntityManager getEntityManager() { return entityManager; }
    public void setGamePanel(GamePanel gp)  { gamePanel = gp; }

    public void start() { running = true; new Thread(this).start(); }
    public void stop()  { running = false; }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        long fpsTimer = System.currentTimeMillis();
        int  frames   = 0;

        while (running) {
            long now = System.nanoTime();
            lastTime = now;

            inputHandler.update();
            if (gamePanel != null && gamePanel.getGameState() == State.PLAYING)
                world.update();
            if (gamePanel != null) gamePanel.repaint();

            frames++;
            long sleep = (OPTIMAL_NS - (System.nanoTime() - now)) / 1_000_000;
            if (sleep > 0) try { Thread.sleep(sleep); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

            if (System.currentTimeMillis() - fpsTimer >= FPS_INTERVAL_MS) {
                System.out.println("FPS: " + frames);
                frames = 0;
                fpsTimer += FPS_INTERVAL_MS;
            }
        }
    }
}
