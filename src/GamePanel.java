import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

final class GamePanel extends JPanel {
    private static final int TILE_SIZE   = 16;
    private static final int GAME_WIDTH  = 512;
    private static final int GAME_HEIGHT = 512;
    private static final Color HP_BAR_BACKGROUND = Color.RED;
    private static final Color HP_BAR_FOREGROUND = Color.GREEN;
    private static final int HP_BAR_HEIGHT = 4;
    private static final int HP_BAR_OFFSET = 6;
    private static final Color SKELETON_COLOR = new Color(200, 200, 200);
    private static final Color BOSS_COLOR     = new Color(148, 0, 211);
    private static final Color ENEMY_COLOR    = Color.RED;

    private final EntityManager entityManager;
    private final ProjectileSystem projectileSystem;
    private final World world;
    private TiledMapRenderer mapRenderer;
    private final BufferedImage gameBuffer;

    // Sistema di animazione: carica i PNG e aggiorna entity.currentSprite ogni frame
    private final AnimationSystem animationSystem = new movmentAnimationSystem();
    private final AttackAnimationSystem attackAnimSystem = new AttackAnimationSystem();
    private final ProjectileAnimationSystem projectileAnimSystem = new ProjectileAnimationSystem();


    public GamePanel(final EntityManager entityManager, final World world, final ProjectileSystem projectileSystem) {
        this.entityManager = entityManager;
        this.world         = world;
        this.projectileSystem = projectileSystem;
        this.gameBuffer    = new BufferedImage(GAME_WIDTH, GAME_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        projectileSystem.setProjectileAnimationSystem(projectileAnimSystem);
        setBackground(Color.BLACK);
        setFocusable(true);
    }

    public void setMapRenderer(final TiledMapRenderer renderer) {
        this.mapRenderer = renderer;
    }

    @Override
    protected void paintComponent(final Graphics g) {
        super.paintComponent(g);
        final Graphics2D screenG = (Graphics2D) g;
        final Graphics2D bufferG = gameBuffer.createGraphics();

        bufferG.setColor(Color.BLACK);
        bufferG.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        if (mapRenderer != null) {
            mapRenderer.renderBackgroundLayers(bufferG);
            renderEntities(bufferG);
            mapRenderer.renderForegroundLayer(bufferG);
            renderProjectiles(bufferG);  // sopra tutto, sempre visibile
        } else {
            renderEntities(bufferG);
            renderProjectiles(bufferG);
        }

        renderHUD(bufferG);
        bufferG.dispose();

        // Scala mantenendo aspect ratio (letterbox nero)
        final double scale = Math.min((double) getWidth() / GAME_WIDTH, (double) getHeight() / GAME_HEIGHT);
        final int scaledW  = (int) (GAME_WIDTH  * scale);
        final int scaledH  = (int) (GAME_HEIGHT * scale);
        final int offsetX  = (getWidth()  - scaledW) / 2;
        final int offsetY  = (getHeight() - scaledH) / 2;

        screenG.setColor(Color.BLACK);
        screenG.fillRect(0, 0, getWidth(), getHeight());
        screenG.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        screenG.drawImage(gameBuffer, offsetX, offsetY, scaledW, scaledH, null);
    }

    private void renderEntities(final Graphics2D g) {
        for (final Entity entity : entityManager.getEntities()) {
            // Usa la posizione visiva interpolata (pixel) invece di getX()*TILE_SIZE
            // così il personaggio si sposta piano piano durante il moveDelay
            final int x = Math.round(entity.getVisualX());
            final int y = Math.round(entity.getVisualY());

            // Chiama animate(): aggiorna entity.currentSprite con il frame corretto
            if(entity.isAttacking())
                attackAnimSystem.animate(entity);
            else
                animationSystem.animate(entity);


            // Legge il frame direttamente dall'entità
            final BufferedImage sprite = entity.getCurrentSprite();
            if (sprite != null) {
                final int offX = (sprite.getWidth()  - TILE_SIZE) / 2;
                final int offY = (sprite.getHeight() - TILE_SIZE) / 2;
                g.drawImage(sprite, x - offX, y - offY, null);
            } else {
                drawFallback(g, entity, x, y);
            }

            renderHealthBar(g, entity, x, y);
        }
    }
    private void renderProjectiles(final Graphics2D g) {
        for (final Projectile p : projectileSystem.getActiveProjectiles()) {
            final int x = Math.round(p.getVisualX());
            final int y = Math.round(p.getVisualY());
            final BufferedImage sprite = projectileAnimSystem.getSprite(p);
            if (sprite != null) {
                g.drawImage(sprite, x - sprite.getWidth() / 2, y - sprite.getHeight() / 2, null);
            } else {
                g.setColor(Color.ORANGE);
                g.fillOval(x - 5, y - 5, 10, 10);
            }
        }
    }

    private void drawFallback(final Graphics2D g, final Entity entity, final int x, final int y) {
        if (entity instanceof Boss) {
            g.setColor(BOSS_COLOR);
            g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
            g.setColor(Color.YELLOW);
            g.fillRect(x + TILE_SIZE / 4, y - 4, TILE_SIZE / 2, 4);
        } else if (entity instanceof Skeleton) {
            g.setColor(SKELETON_COLOR);
            g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
            g.setColor(Color.WHITE);
            g.fillRect(x + TILE_SIZE / 2 - 1, y + TILE_SIZE / 4,     2, TILE_SIZE / 2);
            g.fillRect(x + TILE_SIZE / 4,     y + TILE_SIZE / 2 - 1, TILE_SIZE / 2, 2);
        } else if (entity instanceof GameCharacter) {
            g.setColor(Color.BLUE);
            g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
        } else if (entity instanceof AbstractEnemy) {
            g.setColor(ENEMY_COLOR);
            g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
        }
    }

    private void renderHealthBar(final Graphics2D g, final Entity entity, final int x, final int y) {
        final int   maxHp = entity.getMaxHealth();
        final float pct   = maxHp > 0 ? (float) entity.getHealth() / maxHp : 1f;
        g.setColor(HP_BAR_BACKGROUND);
        g.fillRect(x, y - HP_BAR_OFFSET, TILE_SIZE, HP_BAR_HEIGHT);
        g.setColor(HP_BAR_FOREGROUND);
        g.fillRect(x, y - HP_BAR_OFFSET, (int) (TILE_SIZE * pct), HP_BAR_HEIGHT);
    }

    private void renderHUD(final Graphics2D g) {
        final GameCharacter player = entityManager.getGameCharacter();
        if (player == null) return;

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString("HP: "   + player.getHealth() + "/" + player.getMaxHealth(), 10, 20);
        g.drawString("Mana: " + player.getMana()   + "/" + player.getMaxMana(),   10, 40);

        final Item equipped = player.getInventory().getCurrentlyEquipped();
        if (equipped != null) {
            g.drawString("Equipped: " + equipped.getClass().getSimpleName(), 10, 60);
            if      (equipped instanceof Bow bow)  g.drawString("Ammo: "      + bow.getAmmoCapacity(), 10, 80);
            else if (equipped instanceof Spell s)  g.drawString("Mana Cost: " + s.getManaCost(),       10, 80);
        }

        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.drawString("WASD=Move X=Attack E=Interact F=Use Shift=Run F11=Fullscreen ESC=Exit",
                10, GAME_HEIGHT - 10);
    }


}

