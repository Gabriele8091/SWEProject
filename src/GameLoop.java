import java.util.List;

final class GameLoop implements Runnable {
    private static final int TARGET_FPS = 60;
    private static final long OPTIMAL_TIME = 1000000000 / TARGET_FPS; // in nanoseconds
    private static final long NANOSECONDS_TO_MILLISECONDS = 1000000;
    private static final long FPS_UPDATE_INTERVAL = 1000;

    private final EntityManager entityManager;
    private final World world;
    private final InputHandler inputHandler;
    private final worldObjectManager worldObjectManager;
    private final CollisionManager collisionManager;
    private GamePanel gamePanel;
    private boolean running;

    public GameLoop(final CollisionManager collisionManager, final EntityManager entityManager,
                    final List<Map> maps, final InputHandler inputHandler,
                    final worldObjectManager worldObjectManager) {
        this.collisionManager = collisionManager;
        this.entityManager = entityManager;
        this.inputHandler = inputHandler;
        this.worldObjectManager = worldObjectManager;
        this.world = new World(maps, collisionManager, entityManager, inputHandler, worldObjectManager);
        this.running = false;
    }

    public InputHandler getInputHandler() {
        return inputHandler;
    }

    public World getWorld() {
        return world;
    }

    public EntityManager getEntityManager() {
        return entityManager;
    }

    public void setGamePanel(final GamePanel gamePanel) {
        this.gamePanel = gamePanel;
    }

    public void start() {
        running = true;
        new Thread(this).start();
    }

    public void stop() {
        running = false;
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        long timer = System.currentTimeMillis();
        int frames = 0;

        while (running) {
            final long now = System.nanoTime();
            final long updateLength = now - lastTime;
            lastTime = now;

            // Update input
            inputHandler.update();

            // Update game logic solo se si sta giocando
            if (gamePanel != null && gamePanel.getGameState() == State.PLAYING) {
                updateGame();
            }

            // Render the game
            renderGame();

            frames++;

            // Sleep to maintain target FPS
            final long sleepTime = (OPTIMAL_TIME - (System.nanoTime() - now)) / NANOSECONDS_TO_MILLISECONDS;
            if (sleepTime > 0) {
                try {
                    Thread.sleep(sleepTime);
                } catch (final InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }

            // Print FPS every second
            if (System.currentTimeMillis() - timer >= FPS_UPDATE_INTERVAL) {
                System.out.println("FPS: " + frames);
                frames = 0;
                timer += FPS_UPDATE_INTERVAL;
            }
        }
    }

    private void updateGame() {
        world.update();
    }

    private void renderGame() {
        if (gamePanel != null) {
            gamePanel.repaint();
        }
    }
}
