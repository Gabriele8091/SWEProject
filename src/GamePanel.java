
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

final class GamePanel extends JPanel {
    private static final int TILE_SIZE = 16;  // Tiled usa tile da 16px
    private static final int GAME_WIDTH = 512;  // 32 tiles * 16px (dimensione logica del gioco)
    private static final int GAME_HEIGHT = 512; // 32 tiles * 16px
    private static final int SPRITE_SIZE = 100; // Dimensione sprite nel file PNG
    private static final int BAT_SIZE = 32;
    private static final int KNIGHT_SIZE = 128;
    private static final Color HP_BAR_BACKGROUND = Color.RED;
    private static final Color HP_BAR_FOREGROUND = Color.GREEN;
    private static final int HP_BAR_HEIGHT = 4;
    private static final int HP_BAR_OFFSET = 6;

    // Fallback colors per entità senza texture
    private static final Color SKELETON_COLOR = new Color(200, 200, 200);
    private static final Color BOSS_COLOR = new Color(148, 0, 211);
    private static final Color ENEMY_COLOR = Color.RED;

    private final EntityManager entityManager;
    private final World world;
    private TiledMapRenderer mapRenderer;

    // Buffer per il rendering scalato
    private BufferedImage gameBuffer;

    // Sprite per player e zombie (prima texture 100x100)
    private BufferedImage playerSprite;
    private BufferedImage zombieSprite;
    private BufferedImage batSprite;
    private BufferedImage knightSprite;

    public GamePanel(final EntityManager entityManager, final World world) {
        this.entityManager = entityManager;
        this.world = world;
        this.mapRenderer = null;
        this.gameBuffer = new BufferedImage(GAME_WIDTH, GAME_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        setBackground(Color.BLACK);
        setFocusable(true);

        // Carica le texture
        loadSprites();
    }

    private BufferedImage scaleImage(BufferedImage original, int newWidth, int newHeight) {
        BufferedImage scaled = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = scaled.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(original, 0, 0, newWidth, newHeight, null);
        g2d.dispose();
        return scaled;
    }


    /**
     * Carica gli sprite da file PNG.
     * Estrae la prima texture 100x100 da ogni spritesheet.
     */
    private void loadSprites() {
        try {
            // Carica Soldier.png e prendi la prima texture 100x100
            BufferedImage soldierSheet = ImageIO.read(new File("pngs/Soldier.png"));
            playerSprite = soldierSheet.getSubimage(0, 0, SPRITE_SIZE, SPRITE_SIZE);
            System.out.println("[DEBUG] Caricato sprite player da Soldier.png");

            // Carica Zombie.png e prendi la prima texture 100x100
            BufferedImage zombieSheet = ImageIO.read(new File("pngs/Zombie.png"));
            zombieSprite = zombieSheet.getSubimage(0, 0, SPRITE_SIZE, SPRITE_SIZE);
            System.out.println("[DEBUG] Caricato sprite zombie da Zombie.png");

            BufferedImage batSheet = ImageIO.read(new File("pngs/Bat.png"));
            batSprite = batSheet.getSubimage(64, 0, BAT_SIZE, BAT_SIZE);
            System.out.println("[DEBUG] Caricato sprite bat da Bat.jpeg");

            BufferedImage knightSheet = ImageIO.read(new File("pngs/knight.png"));
            BufferedImage knightFrame = knightSheet.getSubimage(0, 0, KNIGHT_SIZE, KNIGHT_SIZE);
            knightSprite = scaleImage(knightFrame, 64, 64);  // Scala a 32x32
            System.out.println("[DEBUG] Caricato sprite knight da knight.jpg");

        } catch (IOException e) {
            System.err.println("[ERROR] Impossibile caricare sprite: " + e.getMessage());
            playerSprite = null;
            zombieSprite = null;
        }
    }

    /**
     * Sets the Tiled map renderer for drawing the map.
     */
    public void setMapRenderer(final TiledMapRenderer renderer) {
        this.mapRenderer = renderer;
    }

    @Override
    protected void paintComponent(final Graphics g) {
        super.paintComponent(g);
        final Graphics2D screenG = (Graphics2D) g;

        // Disegna prima sul buffer alla risoluzione nativa del gioco
        final Graphics2D bufferG = gameBuffer.createGraphics();
        bufferG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Pulisci il buffer
        bufferG.setColor(Color.BLACK);
        bufferG.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        if (mapRenderer != null) {
            // 1. Renderizza layer di sfondo (layer 1 e 2)
            mapRenderer.renderBackgroundLayers(bufferG);

            // 2. Renderizza entità (player, nemici) - sopra lo sfondo
            renderEntities(bufferG);

            // 3. Renderizza layer foreground (layer 3) - sopra le entità
            mapRenderer.renderForegroundLayer(bufferG);
        } else {
            // Fallback se non c'è renderer
            renderEntities(bufferG);
        }

        // 4. Renderizza HUD sul buffer
        renderHUD(bufferG);

        bufferG.dispose();

        // Scala il buffer alla dimensione dello schermo mantenendo l'aspect ratio
        int screenWidth = getWidth();
        int screenHeight = getHeight();

        // Calcola la scala mantenendo l'aspect ratio
        double scaleX = (double) screenWidth / GAME_WIDTH;
        double scaleY = (double) screenHeight / GAME_HEIGHT;
        double scale = Math.min(scaleX, scaleY);  // Usa la scala minore per mantenere proporzioni

        int scaledWidth = (int) (GAME_WIDTH * scale);
        int scaledHeight = (int) (GAME_HEIGHT * scale);

        // Centra il gioco sullo schermo
        int offsetX = (screenWidth - scaledWidth) / 2;
        int offsetY = (screenHeight - scaledHeight) / 2;

        // Riempi lo sfondo nero per le bande laterali
        screenG.setColor(Color.BLACK);
        screenG.fillRect(0, 0, screenWidth, screenHeight);

        // Disegna il buffer scalato e centrato
        screenG.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        screenG.drawImage(gameBuffer, offsetX, offsetY, scaledWidth, scaledHeight, null);
    }


    private void renderEntities(final Graphics2D g) {
        for (final Entity entity : entityManager.getEntities()) {
            final int x = entity.getX() * TILE_SIZE;
            final int y = entity.getY() * TILE_SIZE;

            // Render entity with sprites or fallback colors
            if (entity instanceof GameCharacter) {
                if (playerSprite != null) {
                    // Disegna lo sprite a dimensione originale (100x100), centrato sul tile
                    int offsetX = (SPRITE_SIZE - TILE_SIZE) / 2;
                    int offsetY = (SPRITE_SIZE - TILE_SIZE) / 2;
                    g.drawImage(playerSprite, x - offsetX, y - offsetY, null);
                } else {
                    // Fallback: cerchio blu
                    g.setColor(Color.BLUE);
                    g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
                }
            } else if (entity instanceof Boss) {
                g.setColor(BOSS_COLOR);
                g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
                g.setColor(Color.YELLOW);
                g.fillRect(x + TILE_SIZE / 4, y - 4, TILE_SIZE / 2, 4);
            } else if (entity instanceof Knight) {
                if (knightSprite != null) {
                    // Sprite scalato a 32x32, centrato sul tile
                    int spriteSize = knightSprite.getWidth();
                    int offsetX = (spriteSize - TILE_SIZE) / 2;
                    int offsetY = (spriteSize - TILE_SIZE) / 2;
                    g.drawImage(knightSprite, x - offsetX, y - offsetY, null);
                } else {
                    g.setColor(Color.ORANGE);
                    g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
                }
            } else if (entity instanceof Skeleton) {
                g.setColor(SKELETON_COLOR);
                g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
                g.setColor(Color.WHITE);
                g.fillRect(x + TILE_SIZE / 2 - 1, y + TILE_SIZE / 4, 2, TILE_SIZE / 2);
                g.fillRect(x + TILE_SIZE / 4, y + TILE_SIZE / 2 - 1, TILE_SIZE / 2, 2);
            } else if (entity instanceof Zombie) {
                if (zombieSprite != null) {
                    // Disegna lo sprite a dimensione originale (100x100), centrato sul tile
                    int offsetX = (SPRITE_SIZE - TILE_SIZE) / 2;
                    int offsetY = (SPRITE_SIZE - TILE_SIZE) / 2;
                    g.drawImage(zombieSprite, x - offsetX, y - offsetY, null);
                } else {
                    // Fallback: cerchio verde
                    g.setColor(Color.GREEN);
                    g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
                }
            } else if (entity instanceof Bat) {
                if (batSprite != null) {
                    // Sprite scalato, centrato sul tile
                    int spriteSize = batSprite.getWidth();
                    int offsetX = (spriteSize - TILE_SIZE) / 2;
                    int offsetY = (spriteSize - TILE_SIZE) / 2;
                    g.drawImage(batSprite, x - offsetX, y - offsetY, null);
                } else {
                    g.setColor(Color.DARK_GRAY);
                    g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
                }
            } else if (entity instanceof AbstractEnemy) {
                g.setColor(ENEMY_COLOR);
                g.fillOval(x, y, TILE_SIZE, TILE_SIZE);
            }

            // HP bar
            renderHealthBar(g, entity, x, y);
        }
    }

    private void renderHealthBar(final Graphics2D g, final Entity entity, final int x, final int y) {
        final int barWidth = TILE_SIZE;
        // Usa getMaxHealth() di Entity per tutte le entità
        final int maxHealth = entity.getMaxHealth();
        final float hpPercent = maxHealth > 0 ? (float) entity.getHealth() / maxHealth : 1f;

        // Background (barra rossa - HP persi)
        g.setColor(HP_BAR_BACKGROUND);
        g.fillRect(x, y - HP_BAR_OFFSET, barWidth, HP_BAR_HEIGHT);

        // Foreground (barra verde - HP rimanenti)
        g.setColor(HP_BAR_FOREGROUND);
        g.fillRect(x, y - HP_BAR_OFFSET, (int) (barWidth * hpPercent), HP_BAR_HEIGHT);
    }

    private void renderHUD(final Graphics2D g) {
        final GameCharacter player = entityManager.getGameCharacter();
        if (player == null) return;

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 14));

        // Player stats
        g.drawString("HP: " + player.getHealth() + "/" + player.getMaxHealth(), 10, 20);
        g.drawString("Mana: " + player.getMana() + "/" + player.getMaxMana(), 10, 40);

        // Equipped item
        final Item equipped = player.getInventory().getCurrentlyEquipped();
        if (equipped != null) {
            final String itemName = equipped.getClass().getSimpleName();
            g.drawString("Equipped: " + itemName, 10, 60);

            if (equipped instanceof Bow bow) {
                g.drawString("Ammo: " + bow.getAmmoCapacity(), 10, 80);
            } else if (equipped instanceof Spell spell) {
                g.drawString("Mana Cost: " + spell.getManaCost(), 10, 80);
            }
        }

        // Controls hint
        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.drawString("WASD=Move X=Attack E=Interact F=Use Shift=Run F11=Fullscreen ESC=Exit", 10, GAME_HEIGHT - 10);
    }
}

