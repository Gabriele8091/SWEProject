import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

final class UIManager {
    static final int GAME_WIDTH  = 512;
    static final int GAME_HEIGHT = 512;
    private static final int HUD_CHAR_HEIGHT = 12;

    private State gameState = State.MENU;
    private boolean showControls = false;

    private final EntityManager entityManager;

    private BufferedImage menuBackground, playButton, exitButton,gameOverBackground,victoryBackground;

    private final java.util.Map<Character, BufferedImage> greenLetters = new java.util.HashMap<>();
    private final java.util.Map<Character, BufferedImage> blueLetters  = new java.util.HashMap<>();
    private final java.util.Map<Character, BufferedImage> digitImages  = new java.util.HashMap<>();

    UIManager(EntityManager entityManager) {
        this.entityManager = entityManager;
        loadMenuAssets();
        loadHUDFonts();
    }

    public State   getGameState()        { return gameState; }
    public void    setGameState(State s) { gameState = s; }
    public void    toggleShowControls()  { showControls = !showControls; }
    public boolean isShowControls()      { return showControls; }

    public boolean handleClick(int bufX, int bufY) {
        if (gameState != State.MENU && gameState != State.PAUSED&& gameState != State.GAME_OVER&& gameState != State.WON) return false;
        if (playButton != null) {
            int w = playButton.getWidth(), h = playButton.getHeight();
            int x = (GAME_WIDTH - w) / 2, y = GAME_HEIGHT / 4 - h / 2;
            if (bufX >= x && bufX <= x + w && bufY >= y && bufY <= y + h) { gameState = State.PLAYING; return true; }
        }
        if (exitButton != null) {
            int w = exitButton.getWidth(), h = exitButton.getHeight();
            int x = (GAME_WIDTH - w) / 2, y = (GAME_HEIGHT * 3) / 4 - h / 2;
            if (bufX >= x && bufX <= x + w && bufY >= y && bufY <= y + h) { System.exit(0); return true; }
        }
        return false;
    }

    public void renderMenu(Graphics2D g) {
        if (menuBackground != null) g.drawImage(menuBackground, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
        else { g.setColor(Color.DARK_GRAY); g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT); }
        drawButtons(g);
    }

    public void renderGameOver(Graphics2D g) {
        if (gameOverBackground != null) g.drawImage(gameOverBackground, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
        else { g.setColor(Color.DARK_GRAY); g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT); }
        drawExitButtons(g);
    }
    public void renderVictory(Graphics2D g) {
        if (victoryBackground != null) g.drawImage(victoryBackground, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
        else { g.setColor(Color.DARK_GRAY); g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT); }
        drawExitButtons(g);
    }

    public void renderPauseOverlay(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);
        drawButtons(g);
    }

    public void renderHUD(Graphics2D g) {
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

    private void drawButtons(Graphics2D g) {
        if (playButton != null) {
            int w = playButton.getWidth(), h = playButton.getHeight();
            int x = (GAME_WIDTH - w) / 2, y = GAME_HEIGHT / 4 - h / 2;
            g.drawImage(playButton, x, y, w, h, null);
        }
        if (exitButton != null) {
            int w = exitButton.getWidth(), h = exitButton.getHeight();
            int x = (GAME_WIDTH - w) / 2, y = (GAME_HEIGHT * 3) / 4 - h / 2;
            g.drawImage(exitButton, x, y, w, h, null);
        }
    }

    private void drawExitButtons(Graphics2D g) {
        if (exitButton != null) {
            int w = exitButton.getWidth(), h = exitButton.getHeight();
            int x = (GAME_WIDTH - w) / 2, y = (GAME_HEIGHT * 3) / 4 - h / 2;
            g.drawImage(exitButton, x, y, w, h, null);
        }
    }

    private void loadMenuAssets() {
        try { menuBackground = ImageIO.read(new File("pngs/menu.png"));
        gameOverBackground=ImageIO.read(new File("pngs/game_over.png"));
        victoryBackground=ImageIO.read(new File("pngs/victory.png"));}
        catch (IOException e) { System.err.println("[UIManager] menu.png: " + e.getMessage()); }
        try {
            BufferedImage sheet = ImageIO.read(new File("pngs/buttons.png"));
            playButton = sheet.getSubimage(75, 281, 111, 46);
            exitButton = sheet.getSubimage(216, 281, 108, 46);
        } catch (IOException e) { System.err.println("[UIManager] buttons.png: " + e.getMessage()); }
    }

    private void loadHUDFonts() {
        final int[][] letterCoords = {
            {221, 71, 159, 149}, {392, 70, 140, 150}, {546, 70, 138, 153},
            {696, 70, 153, 150}, {864, 73, 131, 149}, {1016, 71, 122, 148},
            {1150, 71, 147, 153},{226, 272, 160, 150}, {414, 275, 76, 146},
            {512, 272, 120, 154},{659, 274, 152, 148}, {824, 277, 128, 147},
            {955, 273, 182, 148},{1148, 271, 150, 154},{199, 466, 161, 158},
            {376, 466, 143, 153},{533, 466, 165, 168}, {705, 466, 157, 156},
            {873, 466, 131, 158},{1017, 469, 143, 151},{1174, 469, 142, 152},
            {223, 684, 151, 153},{381, 682, 163, 155}, {550, 687, 214, 149},
            {771, 682, 161, 153},{1109, 681, 149, 156}
        };
        final int[][] digitCoords = {
            {242, 168, 197, 221},{465, 167, 111, 219},{602, 167, 189, 219},
            {812, 169, 190, 218},{1025, 168, 203, 218},{243, 477, 188, 223},
            {452, 476, 194, 224},{664, 477, 185, 223},{857, 476, 201, 224},
            {1075, 476, 198, 224}
        };

        try {
            BufferedImage sheet = ImageIO.read(new File("pngs/greenalph.png"));
            for (int i = 0; i < letterCoords.length; i++) {
                int[] c = letterCoords[i];
                BufferedImage raw = sheet.getSubimage(c[0], c[1], c[2], c[3]);
                greenLetters.put((char)('A' + i), scaleImage(raw, Math.max((int)((float)c[2]/c[3]*HUD_CHAR_HEIGHT), 1), HUD_CHAR_HEIGHT));
            }
        } catch (IOException e) { System.err.println("[UIManager] greenalph.png: " + e.getMessage()); }

        try {
            BufferedImage sheet = ImageIO.read(new File("pngs/blualph.png"));
            for (int i = 0; i < letterCoords.length; i++) {
                int[] c = letterCoords[i];
                BufferedImage raw = sheet.getSubimage(c[0], c[1], c[2], c[3]);
                blueLetters.put((char)('A' + i), scaleImage(raw, Math.max((int)((float)c[2]/c[3]*HUD_CHAR_HEIGHT), 1), HUD_CHAR_HEIGHT));
            }
        } catch (IOException e) { System.err.println("[UIManager] blualph.png: " + e.getMessage()); }

        try {
            BufferedImage sheet = ImageIO.read(new File("pngs/numbers.png"));
            for (int i = 0; i < digitCoords.length; i++) {
                int[] c = digitCoords[i];
                BufferedImage raw = sheet.getSubimage(c[0], c[1], c[2], c[3]);
                digitImages.put((char)('0' + i), scaleImage(raw, Math.max((int)((float)c[2]/c[3]*HUD_CHAR_HEIGHT), 1), HUD_CHAR_HEIGHT));
            }
        } catch (IOException e) { System.err.println("[UIManager] numbers.png: " + e.getMessage()); }
    }

    private int drawBitmapString(Graphics2D g, String text, int x, int y,
                                 java.util.Map<Character, BufferedImage> font) {
        for (char ch : text.toUpperCase().toCharArray()) {
            BufferedImage img = font.get(ch);
            if (img != null) { g.drawImage(img, x, y, null); x += img.getWidth() + 1; }
            else x += 4;
        }
        return x;
    }

    private int drawBitmapNumber(Graphics2D g, String number, int x, int y) {
        for (char ch : number.toCharArray()) {
            BufferedImage img = digitImages.get(ch);
            if (img != null) { g.drawImage(img, x, y, null); x += img.getWidth() + 1; }
            else x += 4;
        }
        return x;
    }

    private int drawBitmapChar(Graphics2D g, char ch, int x, int y) {
        if (ch == '/') {
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, HUD_CHAR_HEIGHT));
            g.drawString("/", x, y + HUD_CHAR_HEIGHT - 2);
            return x + 6;
        }
        return x + 4;
    }

    private static BufferedImage scaleImage(BufferedImage original, int newWidth, int newHeight) {
        BufferedImage scaled = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = scaled.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(original, 0, 0, newWidth, newHeight, null);
        g2d.dispose();
        return scaled;
    }
}
