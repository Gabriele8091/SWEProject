import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Gestisce tutta la UI del gioco: menu principale, pausa, game over, HUD (HP, Mana, item),
 * overlay dei comandi e bottoni interattivi.
 * Possiede lo stato di gioco (State) e le risorse grafiche relative alla UI.
 */
final class UIManager {
    // Dimensioni logiche del gioco (devono corrispondere a quelle di GamePanel)
    static final int GAME_WIDTH = 512;
    static final int GAME_HEIGHT = 512;

    // HUD
    private static final int HUD_CHAR_HEIGHT = 12;

    // Stato di gioco
    private State gameState = State.MENU;
    private boolean showControls = false;

    // Riferimento all'EntityManager per leggere HP/mana del player
    private final EntityManager entityManager;

    // Immagini menu
    private BufferedImage menuBackground;
    private BufferedImage playButton;
    private BufferedImage exitButton;

    // HUD bitmap font
    private final java.util.Map<Character, BufferedImage> greenLetters = new java.util.HashMap<>();
    private final java.util.Map<Character, BufferedImage> blueLetters = new java.util.HashMap<>();
    private final java.util.Map<Character, BufferedImage> digitImages = new java.util.HashMap<>();

    public UIManager(final EntityManager entityManager) {
        this.entityManager = entityManager;
        loadMenuAssets();
        loadHUDFonts();
    }

    // ========================= STATO DI GIOCO =========================

    public State getGameState() {
        return gameState;
    }

    public void setGameState(final State newState) {
        this.gameState = newState;
    }

    public void toggleShowControls() {
        this.showControls = !this.showControls;
    }

    public boolean isShowControls() {
        return showControls;
    }

    // ========================= CLICK MENU/PAUSA =========================

    /**
     * Gestisce un click del mouse convertito in coordinate buffer.
     * Restituisce true se il click è stato consumato (bottone premuto).
     */
    public boolean handleClick(final int bufX, final int bufY) {
        if (gameState != State.MENU && gameState != State.PAUSED) return false;

        final int btnScale = 1;

        // Controlla click su PLAY
        if (playButton != null) {
            final int btnW = playButton.getWidth() * btnScale;
            final int btnH = playButton.getHeight() * btnScale;
            final int btnX = (GAME_WIDTH - btnW) / 2;
            final int btnY = GAME_HEIGHT / 4 - btnH / 2;
            if (bufX >= btnX && bufX <= btnX + btnW && bufY >= btnY && bufY <= btnY + btnH) {
                gameState = State.PLAYING;
                System.out.println("[MENU] PLAY premuto - avvio gioco");
                return true;
            }
        }

        // Controlla click su EXIT
        if (exitButton != null) {
            final int btnW = exitButton.getWidth() * btnScale;
            final int btnH = exitButton.getHeight() * btnScale;
            final int btnX = (GAME_WIDTH - btnW) / 2;
            final int btnY = (GAME_HEIGHT * 3) / 4 - btnH / 2;
            if (bufX >= btnX && bufX <= btnX + btnW && bufY >= btnY && bufY <= btnY + btnH) {
                System.out.println("[MENU] EXIT premuto - chiusura gioco");
                System.exit(0);
                return true;
            }
        }

        return false;
    }

    // ========================= RENDERING =========================

    /**
     * Disegna la schermata del menu principale.
     */
    public void renderMenu(final Graphics2D g) {
        if (menuBackground != null) {
            g.drawImage(menuBackground, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
        } else {
            g.setColor(Color.DARK_GRAY);
            g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);
        }
        drawButtons(g);
    }

    /**
     * Disegna la schermata di Game Over.
     */
    public void renderGameOver(final Graphics2D g) {
        g.setColor(Color.RED);
        g.setFont(new Font("Arial", Font.BOLD, 48));
        final String gameOverText = "GAME OVER";
        final int textWidth = g.getFontMetrics().stringWidth(gameOverText);
        g.drawString(gameOverText, (GAME_WIDTH - textWidth) / 2, GAME_HEIGHT / 2);
    }

    /**
     * Disegna l'overlay di pausa (semi-trasparente + bottoni).
     * La mappa e le entità devono essere già state disegnate prima.
     */
    public void renderPauseOverlay(final Graphics2D g) {
        // Overlay semi-trasparente
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);
        drawButtons(g);
    }

    /**
     * Disegna l'HUD con HP, Mana e item equipaggiato.
     */
    public void renderHUD(final Graphics2D g) {
        final GameCharacter player = entityManager.getGameCharacter();
        if (player == null) return;

        final int hudX = 4;
        final int hudY = 4;
        final int lineSpacing = HUD_CHAR_HEIGHT + 4;

        // Riga 1: "HP" in verde + numeri "currentHP/maxHP"
        int cursorX = hudX;
        cursorX = drawBitmapString(g, "HP", cursorX, hudY, greenLetters);
        cursorX = drawBitmapChar(g, ' ', cursorX, hudY);
        cursorX = drawBitmapNumber(g, String.valueOf(player.getHealth()), cursorX, hudY);
        cursorX = drawBitmapChar(g, '/', cursorX, hudY);
        drawBitmapNumber(g, String.valueOf(player.getMaxHealth()), cursorX, hudY);

        // Riga 2: "MANA" in blu + numeri "currentMana/maxMana"
        cursorX = hudX;
        final int row2Y = hudY + lineSpacing;
        cursorX = drawBitmapString(g, "MANA", cursorX, row2Y, blueLetters);
        cursorX = drawBitmapChar(g, ' ', cursorX, row2Y);
        cursorX = drawBitmapNumber(g, String.valueOf(player.getMana()), cursorX, row2Y);
        cursorX = drawBitmapChar(g, '/', cursorX, row2Y);
        drawBitmapNumber(g, String.valueOf(player.getMaxMana()), cursorX, row2Y);

        // Riga 3: item equipaggiato (testo verde)
        final int row3Y = hudY + lineSpacing * 2;
        final Item equipped = player.getInventory().getCurrentlyEquipped();
        if (equipped != null) {
            final String itemName = equipped.getClass().getSimpleName().toUpperCase();
            cursorX = hudX;
            drawBitmapString(g, itemName, cursorX, row3Y, greenLetters);

            // Riga 4: ammo o mana cost
            final int row4Y = hudY + lineSpacing * 3;
            if (equipped instanceof Bow) {
                final Bow bow = (Bow) equipped;
                cursorX = hudX;
                cursorX = drawBitmapString(g, "AMMO", cursorX, row4Y, greenLetters);
                cursorX = drawBitmapChar(g, ' ', cursorX, row4Y);
                drawBitmapNumber(g, String.valueOf(bow.getAmmoCapacity()), cursorX, row4Y);
            } else if (equipped instanceof Spell) {
                final Spell spell = (Spell) equipped;
                cursorX = hudX;
                cursorX = drawBitmapString(g, "COST", cursorX, row4Y, blueLetters);
                cursorX = drawBitmapChar(g, ' ', cursorX, row4Y);
                drawBitmapNumber(g, String.valueOf(spell.getManaCost()), cursorX, row4Y);
            }
        }
    }

    /**
     * Disegna l'overlay con la lista dei comandi.
     */
    public void renderControlsOverlay(final Graphics2D g) {
        // Overlay scuro
        g.setColor(new Color(0, 0, 0, 180));
        final int boxW = 280;
        final int boxH = 180;
        final int boxX = (GAME_WIDTH - boxW) / 2;
        final int boxY = (GAME_HEIGHT - boxH) / 2;
        g.fillRoundRect(boxX, boxY, boxW, boxH, 10, 10);

        // Bordo
        g.setColor(new Color(255, 255, 255, 100));
        g.drawRoundRect(boxX, boxY, boxW, boxH, 10, 10);

        // Testo comandi
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        final int textX = boxX + 15;
        int textY = boxY + 22;
        final int lineH = 16;

        g.drawString("CONTROLS", boxX + boxW / 2 - 35, textY);
        textY += lineH + 4;

        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.drawString("W A S D  -  Move", textX, textY); textY += lineH;
        g.drawString("SHIFT    -  Run", textX, textY); textY += lineH;
        g.drawString("Mouse Right        -  Attack", textX, textY); textY += lineH;
        g.drawString("E        -  Interact", textX, textY); textY += lineH;
        g.drawString("F        -  Use Item", textX, textY); textY += lineH;
        g.drawString("->       -  Swap Item", textX, textY); textY += lineH;
        g.drawString("I        -  Toggle Controls", textX, textY); textY += lineH;
        g.drawString("ESC      -  Pause", textX, textY); textY += lineH;
        g.drawString("F11      -  Fullscreen", textX, textY);
    }

    // ========================= METODI PRIVATI =========================

    /**
     * Disegna i bottoni PLAY ed EXIT.
     */
    private void drawButtons(final Graphics2D g) {
        final int btnScale = 1;
        if (playButton != null) {
            final int btnW = playButton.getWidth() * btnScale;
            final int btnH = playButton.getHeight() * btnScale;
            final int btnX = (GAME_WIDTH - btnW) / 2;
            final int btnY = GAME_HEIGHT / 4 - btnH / 2;
            g.drawImage(playButton, btnX, btnY, btnW, btnH, null);
        }
        if (exitButton != null) {
            final int btnW = exitButton.getWidth() * btnScale;
            final int btnH = exitButton.getHeight() * btnScale;
            final int btnX = (GAME_WIDTH - btnW) / 2;
            final int btnY = (GAME_HEIGHT * 3) / 4 - btnH / 2;
            g.drawImage(exitButton, btnX, btnY, btnW, btnH, null);
        }
    }

    private void loadMenuAssets() {
        // Menu background
        try {
            menuBackground = ImageIO.read(new File("pngs/menu.png"));
            System.out.println("[UIManager] Caricato menu background da menu.png");
        } catch (IOException e) {
            System.err.println("[UIManager] Impossibile caricare menu.png: " + e.getMessage());
            menuBackground = null;
        }

        // Bottoni da buttons.png (400x600)
        try {
            final BufferedImage buttonsSheet = ImageIO.read(new File("pngs/buttons.png"));
            playButton = buttonsSheet.getSubimage(75, 281, 111, 46);
            exitButton = buttonsSheet.getSubimage(216, 281, 108, 46);
            System.out.println("[UIManager] Caricati bottoni PLAY e EXIT da buttons.png");
        } catch (IOException e) {
            System.err.println("[UIManager] Impossibile caricare buttons.png: " + e.getMessage());
            playButton = null;
            exitButton = null;
        }
    }

    private void loadHUDFonts() {
        // Coordinate lettere A-Z
        final int[][] letterCoords = {
            {221, 71, 159, 149},   // A
            {392, 70, 140, 150},   // B
            {546, 70, 138, 153},   // C
            {696, 70, 153, 150},   // D
            {864, 73, 131, 149},   // E
            {1016, 71, 122, 148},  // F
            {1150, 71, 147, 153},  // G
            {226, 272, 160, 150},  // H
            {414, 275, 76, 146},   // I
            {512, 272, 120, 154},  // J
            {659, 274, 152, 148},  // K
            {824, 277, 128, 147},  // L
            {955, 273, 182, 148},  // M
            {1148, 271, 150, 154}, // N
            {199, 466, 161, 158},  // O
            {376, 466, 143, 153},  // P
            {533, 466, 165, 168},  // Q
            {705, 466, 157, 156},  // R
            {873, 466, 131, 158},  // S
            {1017, 469, 143, 151}, // T
            {1174, 469, 142, 152}, // U
            {223, 684, 151, 153},  // V
            {381, 682, 163, 155},  // W
            {550, 687, 214, 149},  // X
            {771, 682, 161, 153},  // Y
            {1109, 681, 149, 156}  // Z
        };

        // Coordinate numeri 0-9
        final int[][] digitCoords = {
            {242, 168, 197, 221},  // 0
            {465, 167, 111, 219},  // 1
            {602, 167, 189, 219},  // 2
            {812, 169, 190, 218},  // 3
            {1025, 168, 203, 218}, // 4
            {243, 477, 188, 223},  // 5
            {452, 476, 194, 224},  // 6
            {664, 477, 185, 223},  // 7
            {857, 476, 201, 224},  // 8
            {1075, 476, 198, 224}  // 9
        };

        // Lettere verdi (per HP)
        try {
            final BufferedImage greenSheet = ImageIO.read(new File("pngs/greenalph.png"));
            for (int i = 0; i < letterCoords.length; i++) {
                final int[] c = letterCoords[i];
                final BufferedImage raw = greenSheet.getSubimage(c[0], c[1], c[2], c[3]);
                final int scaledW = (int) ((float) c[2] / c[3] * HUD_CHAR_HEIGHT);
                greenLetters.put((char) ('A' + i), scaleImage(raw, Math.max(scaledW, 1), HUD_CHAR_HEIGHT));
            }
            System.out.println("[UIManager] Caricato font verde - " + greenLetters.size() + " lettere");
        } catch (IOException e) {
            System.err.println("[UIManager] Impossibile caricare greenalph.png: " + e.getMessage());
        }

        // Lettere blu (per MANA)
        try {
            final BufferedImage blueSheet = ImageIO.read(new File("pngs/blualph.png"));
            for (int i = 0; i < letterCoords.length; i++) {
                final int[] c = letterCoords[i];
                final BufferedImage raw = blueSheet.getSubimage(c[0], c[1], c[2], c[3]);
                final int scaledW = (int) ((float) c[2] / c[3] * HUD_CHAR_HEIGHT);
                blueLetters.put((char) ('A' + i), scaleImage(raw, Math.max(scaledW, 1), HUD_CHAR_HEIGHT));
            }
            System.out.println("[UIManager] Caricato font blu - " + blueLetters.size() + " lettere");
        } catch (IOException e) {
            System.err.println("[UIManager] Impossibile caricare blualph.png: " + e.getMessage());
        }

        // Numeri
        try {
            final BufferedImage numbersSheet = ImageIO.read(new File("pngs/numbers.png"));
            for (int i = 0; i < digitCoords.length; i++) {
                final int[] c = digitCoords[i];
                final BufferedImage raw = numbersSheet.getSubimage(c[0], c[1], c[2], c[3]);
                final int scaledW = (int) ((float) c[2] / c[3] * HUD_CHAR_HEIGHT);
                digitImages.put((char) ('0' + i), scaleImage(raw, Math.max(scaledW, 1), HUD_CHAR_HEIGHT));
            }
            System.out.println("[UIManager] Caricato font numeri - " + digitImages.size() + " cifre");
        } catch (IOException e) {
            System.err.println("[UIManager] Impossibile caricare numbers.png: " + e.getMessage());
        }
    }

    // ========================= UTILITY =========================

    private int drawBitmapString(final Graphics2D g, final String text,
                                  int x, final int y,
                                  final java.util.Map<Character, BufferedImage> font) {
        for (int i = 0; i < text.length(); i++) {
            final char ch = Character.toUpperCase(text.charAt(i));
            final BufferedImage img = font.get(ch);
            if (img != null) {
                g.drawImage(img, x, y, null);
                x += img.getWidth() + 1;
            } else {
                x += 4;
            }
        }
        return x;
    }

    private int drawBitmapNumber(final Graphics2D g, final String number,
                                  int x, final int y) {
        for (int i = 0; i < number.length(); i++) {
            final char ch = number.charAt(i);
            final BufferedImage img = digitImages.get(ch);
            if (img != null) {
                g.drawImage(img, x, y, null);
                x += img.getWidth() + 1;
            } else {
                x += 4;
            }
        }
        return x;
    }

    private int drawBitmapChar(final Graphics2D g, final char ch, final int x, final int y) {
        if (ch == '/') {
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, HUD_CHAR_HEIGHT));
            g.drawString("/", x, y + HUD_CHAR_HEIGHT - 2);
            return x + 6;
        } else if (ch == ' ') {
            return x + 4;
        }
        return x + 4;
    }

    private static BufferedImage scaleImage(final BufferedImage original, final int newWidth, final int newHeight) {
        final BufferedImage scaled = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g2d = scaled.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(original, 0, 0, newWidth, newHeight, null);
        g2d.dispose();
        return scaled;
    }
}
