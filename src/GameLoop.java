import java.util.List;

final class GameLoop implements Runnable {
    private static final int  TARGET_FPS  = 60;
    private static final long OPTIMAL_NS  = 1_000_000_000L / TARGET_FPS;
    private static final long FPS_INTERVAL_MS = 1000;

    private final EntityManager      entityManager;
    private final World              world;
    private final InputListener inputListener;
    private GamePanel                gamePanel;
    private boolean                  running;

    GameLoop(CollisionManager collisionManager, EntityManager entityManager,
             List<Map> maps, InputListener inputListener,
             worldObjectManager worldObjectManager,AttackSystem attackSystem,MovementSystem movementSystem) {
        this.entityManager = entityManager;
        this.inputListener = inputListener;
        this.world = new World(maps, collisionManager, entityManager, inputListener.getInputHandler(), attackSystem,worldObjectManager,movementSystem);
    }

    public World         getWorld()         { return world; }
    public EntityManager getEntityManager() { return entityManager; }
    public void setGamePanel(GamePanel gp)  { gamePanel = gp; }

    public void start() { running = true; new Thread(this).start(); }
    public void stop()  { running = false; }

    @Override
    public void run() {
        long fpsTimer = System.currentTimeMillis();
        int  frames   = 0;

        while (running) {
            long now = System.nanoTime();

            inputListener.update();

            if (gamePanel != null) {
                InputHandler inputHandler = inputListener.getInputHandler();

                if (inputHandler.isPausePressed() && !inputHandler.isPauseConsumed()) {
                    State current = gamePanel.getGameState();
                    if (current == State.PLAYING) {
                        gamePanel.setGameState(State.PAUSED);
                    } else if (current == State.PAUSED) {
                        gamePanel.setGameState(State.PLAYING);
                    }
                    inputHandler.setPauseConsumed(true);
                }

                if (inputHandler.isFullscreenTogglePressed() && !inputHandler.isFullscreenToggleConsumed()) {
                    inputHandler.toggle();
                    inputHandler.setFullscreenToggleConsumed(true);
                }

                if (gamePanel.getGameState() == State.PLAYING) {
                    world.update();
                }

                gamePanel.repaint();
            }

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
