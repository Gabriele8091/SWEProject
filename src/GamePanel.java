import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

enum State { MENU, PLAYING, PAUSED, GAME_OVER,WON }

final class GamePanel extends JPanel {
    private static final int TILE_SIZE   = 16;
    private static final int GAME_WIDTH  = 512;
    private static final int GAME_HEIGHT = 512;
    private static final Color HP_BAR_BG = Color.RED;
    private static final Color HP_BAR_FG = Color.GREEN;
    private static final int HP_BAR_H    = 4;
    private static final int HP_BAR_OFF  = 6;
    private static final Color SKELETON_COLOR = new Color(200, 200, 200);
    private static final Color BOSS_COLOR     = new Color(148, 0, 211);
    private static final Color ENEMY_COLOR    = Color.RED;

    private final EntityManager    entityManager;
    private final ProjectileSystem projectileSystem;
    private final UIManager        uiManager;
    private TiledMapRenderer       mapRenderer;
    private final BufferedImage    gameBuffer;
    private Chest bossLoot=null;
    public void setBossLoot(Chest bossLoot) {this.bossLoot=bossLoot;}

    private final AnimationSystem          animationSystem  = new movmentAnimationSystem();
    private final AttackAnimationSystem    attackAnimSystem = new AttackAnimationSystem();
    private final ProjectileAnimationSystem projectileAnimSystem = new ProjectileAnimationSystem();
    private BufferedImage bossLootSprite;

    GamePanel(EntityManager entityManager, World world, ProjectileSystem projectileSystem, UIManager uiManager) {
        this.entityManager    = entityManager;
        this.projectileSystem = projectileSystem;
        this.uiManager        = uiManager;
        this.gameBuffer       = new BufferedImage(GAME_WIDTH, GAME_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        try { bossLootSprite = ImageIO.read(new File("pngs/BossLoot.png")); } catch (IOException ignored) {}
        projectileSystem.setProjectileAnimationSystem(projectileAnimSystem);
        setBackground(Color.BLACK);
        setFocusable(true);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                double scale = Math.min((double) getWidth() / GAME_WIDTH, (double) getHeight() / GAME_HEIGHT);
                int offX = (getWidth()  - (int)(GAME_WIDTH  * scale)) / 2;
                int offY = (getHeight() - (int)(GAME_HEIGHT * scale)) / 2;
                uiManager.handleClick((int)((e.getX() - offX) / scale), (int)((e.getY() - offY) / scale));
            }
        });
    }

    public State getGameState()             { return uiManager.getGameState(); }
    public void  setGameState(State state)  { uiManager.setGameState(state); }
    public void  toggleShowControls()       { uiManager.toggleShowControls(); }
    public void  setMapRenderer(TiledMapRenderer r) { this.mapRenderer = r; }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D screenG = (Graphics2D) g;
        Graphics2D bufG    = gameBuffer.createGraphics();
        bufG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        bufG.setColor(Color.BLACK);
        bufG.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        switch (uiManager.getGameState()) {
            case MENU      -> uiManager.renderMenu(bufG);
            case GAME_OVER -> uiManager.renderGameOver(bufG);
            case WON       -> uiManager.renderVictory(bufG);
            case PAUSED    -> {
	            try {
		            renderGameWorld(bufG);
	            } catch (IOException e) {
		            throw new RuntimeException(e);
	            }
	            uiManager.renderPauseOverlay(bufG); }
            default        -> {
	            try {
		            renderGameWorld(bufG);
	            } catch (IOException e) {
		            throw new RuntimeException(e);
	            }
	            uiManager.renderHUD(bufG);
                if (uiManager.isShowControls()) uiManager.renderControlsOverlay(bufG);
            }
        }
        bufG.dispose();

        double scale = Math.min((double) getWidth() / GAME_WIDTH, (double) getHeight() / GAME_HEIGHT);
        int sw = (int)(GAME_WIDTH * scale), sh = (int)(GAME_HEIGHT * scale);
        int ox = (getWidth() - sw) / 2,    oy = (getHeight() - sh) / 2;

        screenG.setColor(Color.BLACK);
        screenG.fillRect(0, 0, getWidth(), getHeight());
        screenG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        screenG.drawImage(gameBuffer, ox, oy, sw, sh, null);
    }

    private void renderGameWorld(Graphics2D g) throws IOException {
        if (mapRenderer != null) {
            mapRenderer.renderBackgroundLayers(g);
            renderEntities(g);
            mapRenderer.renderForegroundLayer(g);
        } else {
            renderEntities(g);
        }
        renderProjectiles(g);
        if (bossLoot != null) renderBossLoot(g);
    }

    private void renderBossLoot(Graphics2D g) {
        if (bossLoot == null) return;
        int x = bossLoot.getX() * TILE_SIZE;
        int y = bossLoot.getY() * TILE_SIZE;
        if (bossLootSprite != null) {
            g.drawImage(bossLootSprite,
                    x - (bossLootSprite.getWidth()  - TILE_SIZE) / 2,
                    y - (bossLootSprite.getHeight() - TILE_SIZE) / 2, null);
        } else {
            g.setColor(Color.YELLOW);
            g.fillRect(x, y, TILE_SIZE, TILE_SIZE);
        }
    }

    private void renderEntities(Graphics2D g) {
        for (Entity entity : entityManager.getEntities()) {
            if (entity.isDead()) continue;
            int x = Math.round(entity.getVisualX());
            int y = Math.round(entity.getVisualY());

            if (entity.isAttacking()) attackAnimSystem.animate(entity);
            else                      animationSystem.animate(entity);

            BufferedImage sprite = entity.getCurrentSprite();
            if (sprite != null) {
                g.drawImage(sprite,
                        x - (sprite.getWidth()  - TILE_SIZE) / 2,
                        y - (sprite.getHeight() - TILE_SIZE) / 2, null);
            } else {
                drawFallback(g, entity, x, y);
            }
            renderHealthBar(g, entity, x, y);
        }
    }

    private void renderProjectiles(Graphics2D g) {
        for (Projectile p : projectileSystem.getActiveProjectiles()) {
            int x = Math.round(p.getVisualX());
            int y = Math.round(p.getVisualY());
            BufferedImage sprite = projectileAnimSystem.getSprite(p);
            if (sprite != null) g.drawImage(sprite, x - sprite.getWidth()/2, y - sprite.getHeight()/2, null);
            else { g.setColor(Color.ORANGE); g.fillOval(x - 5, y - 5, 10, 10); }
        }
    }

    private void drawFallback(Graphics2D g, Entity entity, int x, int y) {
        if (entity instanceof Boss) {
            g.setColor(BOSS_COLOR);     g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
            g.setColor(Color.YELLOW);   g.fillRect(x + TILE_SIZE/4, y - 4, TILE_SIZE/2, 4);
        } else if (entity instanceof Skeleton) {
            g.setColor(SKELETON_COLOR); g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
            g.setColor(Color.WHITE);
            g.fillRect(x + TILE_SIZE/2 - 1, y + TILE_SIZE/4,     2, TILE_SIZE/2);
            g.fillRect(x + TILE_SIZE/4,     y + TILE_SIZE/2 - 1, TILE_SIZE/2, 2);
        } else if (entity instanceof GameCharacter) {
            g.setColor(Color.BLUE);     g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
        } else if (entity instanceof AbstractEnemy) {
            g.setColor(ENEMY_COLOR);    g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
        }
    }

    private void renderHealthBar(Graphics2D g, Entity entity, int x, int y) {
        int   maxHp = entity.getMaxHealth();
        float pct   = maxHp > 0 ? (float) entity.getHealth() / maxHp : 1f;
        g.setColor(HP_BAR_BG); g.fillRect(x, y - HP_BAR_OFF, TILE_SIZE, HP_BAR_H);
        g.setColor(HP_BAR_FG); g.fillRect(x, y - HP_BAR_OFF, (int)(TILE_SIZE * pct), HP_BAR_H);
    }
}
