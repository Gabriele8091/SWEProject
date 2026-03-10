import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

interface AnimationSystem {
    void animate(Entity entity);
}

// ─────────────────────────────────────────────────────────────────────────────
// Sistema di animazione del MOVIMENTO (dispatcher principale usato da GamePanel)
// ─────────────────────────────────────────────────────────────────────────────
class movmentAnimationSystem implements AnimationSystem {

    private static final int FRAMES            = 4;
    private static final int FRAME_DURATION_MS = 150;

    private static final int SPRITE_SIZE  = 100;
    private static final int BAT_SIZE     = 32;
    private static final int KNIGHT_SIZE  = 128;
    private static final int BOSS_SIZE  = 125;

    // [dir][frame] — pre-calcolato al caricamento
    private final BufferedImage[] playerSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] zombieSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] batSprites      = new BufferedImage[FRAMES];
    private final BufferedImage[] knightSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] skeletonSprites = new BufferedImage[FRAMES];
    private final BufferedImage[] bossSprites     = new BufferedImage[FRAMES];

    private final Map<Entity, Integer> currentFrameMap  = new HashMap<>();
    private final Map<Entity, Long>    lastFrameTimeMap = new HashMap<>();

    public movmentAnimationSystem() {
        loadSprites();
    }

    private void loadSprites() {
        try {
            BufferedImage soldierSheet = ImageIO.read(new File("pngs/Soldier.png"));
            BufferedImage zombieSheet  = ImageIO.read(new File("pngs/Zombie.png"));
            BufferedImage batSheet     = ImageIO.read(new File("pngs/Bat.png"));
            BufferedImage knightSheet  = ImageIO.read(new File("pngs/knight.png"));
            BufferedImage skeletonSheet = ImageIO.read(new File("pngs/skeleton.png"));
            BufferedImage bossSheet    = ImageIO.read(new File("pngs/boss.png"));


            for (int f = 0; f < FRAMES; f++) {
                playerSprites[f]   = soldierSheet.getSubimage(f * SPRITE_SIZE,  SPRITE_SIZE,  SPRITE_SIZE,  SPRITE_SIZE);
                zombieSprites[f]   = zombieSheet .getSubimage(f * SPRITE_SIZE,  SPRITE_SIZE,  SPRITE_SIZE,  SPRITE_SIZE);
                // Bat: riga 0 (y=0) = frontale verso il basso (verso il player), 4 frame di ali
                batSprites[f]      = batSheet    .getSubimage(f * BAT_SIZE,     0,            BAT_SIZE,     BAT_SIZE);
                knightSprites[f]   = knightSheet .getSubimage(f * KNIGHT_SIZE,  KNIGHT_SIZE,  KNIGHT_SIZE,  KNIGHT_SIZE);
                skeletonSprites[f] = scale(skeletonSheet .getSubimage(f * BOSS_SIZE,  0,  BOSS_SIZE,  BOSS_SIZE), 0.3); // ridimensiona a 80% per adattarsi meglio al tile
                bossSprites[f]     = scale(bossSheet .getSubimage(f * BOSS_SIZE,  0,  BOSS_SIZE,  BOSS_SIZE),0.7);
            }
            System.out.println("[AnimationSystem] Sprite movimento caricati correttamente.");
        } catch (IOException e) {
            System.err.println("[AnimationSystem] Errore caricamento sprite: " + e.getMessage());
        }
    }

    @Override
    public void animate(Entity entity) {
        BufferedImage[] spriteSet = switch (entity) {
            case GameCharacter _ -> playerSprites;
            case Bat _           -> batSprites;
            case Zombie _        -> zombieSprites;
            case Knight _        -> knightSprites;
            case Skeleton _      -> skeletonSprites;
            case Boss _          -> bossSprites;
            default              -> null;
        };
        if (spriteSet == null) return;

        boolean isMoving = (entity.dirX != 0 || entity.dirY != 0);

        if (!isMoving) {
            entity.setCurrentSprite(spriteSet[0]);
            return;
        }

        long now      = System.currentTimeMillis();
        long lastTime = lastFrameTimeMap.getOrDefault(entity, now);
        int  frame    = currentFrameMap.getOrDefault(entity, 0);

        if (now - lastTime >= FRAME_DURATION_MS) {
            frame = (frame + 1) % FRAMES;
            currentFrameMap.put(entity, frame);
            lastFrameTimeMap.put(entity, now);
        } else if (!currentFrameMap.containsKey(entity)) {
            currentFrameMap.put(entity, 0);
            lastFrameTimeMap.put(entity, now);
        }

        entity.setCurrentSprite(spriteSet[frame]);
    }
    private BufferedImage scale(BufferedImage src, double factor) {
        int w = (int)(src.getWidth()  * factor);
        int h = (int)(src.getHeight() * factor);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Sistema di animazione dei PROIETTILI (Spell)
// Genera sprite procedurali per ogni tipo di spell animati su 4 frame
// ─────────────────────────────────────────────────────────────────────────────
class ProjectileAnimationSystem{

    public static final int FRAMES         = 4;
    public static final int SPRITE_SIZE    = 20;
    private static final int FRAME_DURATION_MS = 80;

    private final BufferedImage[] fireballFrames    = new BufferedImage[FRAMES];
    private final BufferedImage[] stormStrikeFrames = new BufferedImage[FRAMES];
    private final BufferedImage[] defaultFrames     = new BufferedImage[FRAMES];
    // Freccia: un solo sprite base (orientato a destra, angolo 0)
    private BufferedImage arrowBase;

    // Stato di animazione per ogni proiettile attivo (non usato per Arrow)
    private final Map<Projectile, Integer> frameMap    = new HashMap<>();
    private final Map<Projectile, Long>    timeMap     = new HashMap<>();

    public ProjectileAnimationSystem() {
        buildFireballSprites();
        buildStormStrikeSprites();
        buildDefaultSprites();
        buildArrowSprite();
    }

    // ── Fireball: palla arancione/rossa che pulsa ─────────────────────────
    private void buildFireballSprites() {
        Color[] core   = { new Color(255, 120,  0), new Color(255, 200, 20),
                           new Color(255, 240, 80), new Color(255, 150, 10) };
        Color[] glow   = { new Color(200,  50,  0, 140), new Color(255, 120,  0, 160),
                           new Color(255, 210,  0, 180), new Color(220,  70,  0, 120) };
        int[] coreSz   = { 5, 6, 7, 6 };
        int[] glowSz   = { 9, 10, 10, 9 };
        for (int f = 0; f < FRAMES; f++) {
            fireballFrames[f] = buildCircleSprite(SPRITE_SIZE, glow[f], core[f], glowSz[f], coreSz[f]);
        }
    }

    // ── StormStrike: palla elettrica azzurra/bianca ───────────────────────
    private void buildStormStrikeSprites() {
        Color[] core   = { new Color( 80, 180, 255), new Color(140, 220, 255),
                           new Color(255, 255, 255), new Color(100, 200, 255) };
        Color[] glow   = { new Color( 50, 100, 255, 130), new Color(100, 180, 255, 150),
                           new Color(200, 240, 255, 180), new Color( 60, 140, 255, 130) };
        int[] coreSz   = { 4, 5, 7, 5 };
        int[] glowSz   = { 8, 9, 10, 8 };
        for (int f = 0; f < FRAMES; f++) {
            stormStrikeFrames[f] = buildCircleSprite(SPRITE_SIZE, glow[f], core[f], glowSz[f], coreSz[f]);
        }
    }

    // ── Default: palla bianca generica ────────────────────────────────────
    private void buildDefaultSprites() {
        for (int f = 0; f < FRAMES; f++) {
            defaultFrames[f] = buildCircleSprite(SPRITE_SIZE,
                    new Color(200, 200, 200, 100), Color.WHITE, 8, 4 + f);
        }
    }

    /**
     * Disegna prima il glow (semitrasparente, più grande) poi il core (opaco, più piccolo).
     *
     * @param size       dimensione canvas (px)
     * @param glow       colore del cerchio esterno semitrasparente
     * @param core       colore del cerchio interno opaco
     * @param glowRadius raggio del glow in px
     * @param coreRadius raggio del core in px
     */
    private BufferedImage buildCircleSprite(int size, Color glow, Color core,
                                            int glowRadius, int coreRadius) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = size / 2;
        int cy = size / 2;

        // Glow esterno (semitrasparente)
        g.setColor(glow);
        g.fillOval(cx - glowRadius, cy - glowRadius, glowRadius * 2, glowRadius * 2);

        // Core interno (opaco)
        g.setColor(core);
        g.fillOval(cx - coreRadius, cy - coreRadius, coreRadius * 2, coreRadius * 2);

        g.dispose();
        return img;
    }

    // ── Arrow: freccia pixel art generata proceduralmente, orientata a destra ─
    private void buildArrowSprite() {
        // Prova a caricare da file, altrimenti genera proceduralmente
        try {
            arrowBase = ImageIO.read(new File("pngs/arrow.png"));
            return;
        } catch (IOException ignored) { }

        // Genera una freccia semplice su canvas 20x20, orientata verso destra (→)
        int w = 20, h = 10;
        arrowBase = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = arrowBase.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Stelo
        g.setColor(new Color(180, 120, 40));   // marrone legno
        g.setStroke(new BasicStroke(2f));
        g.drawLine(0, h / 2, w - 6, h / 2);

        // Punta (triangolo verso destra)
        g.setColor(new Color(180, 180, 200));  // grigio metallo
        int[] px = { w - 6, w, w - 6 };
        int[] py = { 1,    h / 2, h - 1 };
        g.fillPolygon(px, py, 3);

        // Penne (due tratti sul retro)
        g.setColor(new Color(220, 220, 255));
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(0, h / 2 - 2, 5, h / 2);
        g.drawLine(0, h / 2 + 2, 5, h / 2);

        g.dispose();
    }

    /**
     * Ruota lo sprite base della freccia in base alla direzione normalizzata (dirX, dirY).
     * L'immagine base è orientata verso destra (angolo 0).
     */
    private BufferedImage rotateArrow(float dirX, float dirY) {
        double angle = Math.atan2(dirY, dirX); // radianti, 0 = destra
        int w = arrowBase.getWidth();
        int h = arrowBase.getHeight();
        // Il canvas ruotato deve contenere la diagonale massima
        int size = (int) Math.ceil(Math.sqrt(w * w + h * h));
        BufferedImage rotated = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = rotated.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(size / 2.0, size / 2.0);
        g.rotate(angle);
        g.drawImage(arrowBase, -w / 2, -h / 2, null);
        g.dispose();
        return rotated;
    }

    /**
     * Restituisce lo sprite animato per un proiettile attivo.
     * Per Arrow: restituisce lo sprite ruotato nella direzione di volo (nessuna mappa frame).
     * Per le altre spell: gestisce internamente l'avanzamento del frame e il timing.
     */
    public BufferedImage getSprite(Projectile p) {
        // Freccia: sprite unico ruotato nella direzione di volo
        if (p instanceof Arrow) {
            return rotateArrow(p.dirX, p.dirY);
        }

        BufferedImage[] frames = switch (p) {
            case Fireball _    -> fireballFrames;
            case StormStrike _ -> stormStrikeFrames;
            default            -> defaultFrames;
        };

        long now = System.currentTimeMillis();
        int  frame = frameMap.getOrDefault(p, 0);
        long last  = timeMap.getOrDefault(p, now);

        if (now - last >= FRAME_DURATION_MS) {
            frame = (frame + 1) % FRAMES;
            frameMap.put(p, frame);
            timeMap.put(p, now);
        } else if (!frameMap.containsKey(p)) {
            frameMap.put(p, 0);
            timeMap.put(p, now);
        }

        return frames[frame % FRAMES];
    }

    /**
     * Rimuove lo stato di animazione di un proiettile scaduto/rimosso.
     * Da chiamare in ProjectileSystem quando il proiettile viene eliminato.
     */
    public void remove(Projectile p) {
        frameMap.remove(p);
        timeMap.remove(p);
    }
}
// ─────────────────────────────────────────────────────────────────────────────
// Sistema di animazione dell'ATTACCO
// ─────────────────────────────────────────────────────────────────────────────
class AttackAnimationSystem implements AnimationSystem {

    private static final int FRAMES            = 4;
    private static final int FRAME_DURATION_MS = 120;

    private static final int SPRITE_SIZE  = 100;
    private static final int BAT_SIZE     = 32;
    private static final int KNIGHT_SIZE  = 128;
    private static final int BOSS_SIZE  = 125;


    private final BufferedImage[] playerSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] zombieSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] batSprites      = new BufferedImage[FRAMES];
    private final BufferedImage[] knightSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] skeletonSprites = new BufferedImage[FRAMES];
    private final BufferedImage[] bossSprites     = new BufferedImage[FRAMES];

    private final Map<Entity, Integer> currentFrameMap  = new HashMap<>();
    private final Map<Entity, Long>    lastFrameTimeMap = new HashMap<>();

    public AttackAnimationSystem() {
        loadSprites();
    }

    private void loadSprites() {
        try {
            BufferedImage soldierSheet = ImageIO.read(new File("pngs/Soldier.png"));
            BufferedImage zombieSheet  = ImageIO.read(new File("pngs/Zombie.png"));
            BufferedImage batSheet     = ImageIO.read(new File("pngs/Bat.png"));
            BufferedImage knightSheet  = ImageIO.read(new File("pngs/knight.png"));
            BufferedImage skeletonSheet = ImageIO.read(new File("pngs/skeleton.png"));
            BufferedImage bossSheet    = ImageIO.read(new File("pngs/boss.png"));

            for (int f = 0; f < FRAMES; f++) {
                playerSprites[f]   = soldierSheet.getSubimage(f * SPRITE_SIZE + 1, 2 * SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                zombieSprites[f]   = zombieSheet .getSubimage(f * SPRITE_SIZE + 1, 2 * SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                batSprites[f]      = batSheet    .getSubimage(f * BAT_SIZE,        0,               BAT_SIZE,    BAT_SIZE);
                knightSprites[f]   = knightSheet .getSubimage(f * KNIGHT_SIZE,     KNIGHT_SIZE,     KNIGHT_SIZE, KNIGHT_SIZE);
                skeletonSprites[f] = scale(skeletonSheet .getSubimage(f * BOSS_SIZE,     0,     BOSS_SIZE, BOSS_SIZE),0.3);
                bossSprites[f]     = scale(bossSheet .getSubimage(f *BOSS_SIZE ,     0,     BOSS_SIZE, BOSS_SIZE),0.7);
            }
            System.out.println("[AttackAnimationSystem] Sprite attacco caricati correttamente.");
        } catch (IOException e) {
            System.err.println("[AttackAnimationSystem] Errore caricamento sprite: " + e.getMessage());
        }
    }

    @Override
    public void animate(Entity entity) {
        BufferedImage[] spriteSet = switch (entity) {
            case GameCharacter _ -> playerSprites;
            case Bat _           -> batSprites;
            case Zombie _        -> zombieSprites;
            case Knight _        -> knightSprites;
            case Skeleton _      -> skeletonSprites;
            case Boss _          -> bossSprites;
            default              -> null;
        };
        if (spriteSet == null) return;


        long now = System.currentTimeMillis();

        // Prima chiamata per questa sessione d'attacco: inizializza
        if (!lastFrameTimeMap.containsKey(entity)) {
            lastFrameTimeMap.put(entity, now);
            currentFrameMap.put(entity, 0);
        }

        long lastTime = lastFrameTimeMap.get(entity);
        int  frame    = currentFrameMap.get(entity);

        if (now - lastTime >= FRAME_DURATION_MS) {
            frame++;
            if (frame >= FRAMES) {
                currentFrameMap.remove(entity);
                lastFrameTimeMap.remove(entity);
                entity.endAttackAnim();
                entity.setCurrentSprite(spriteSet[0]);
                return;
            }
            currentFrameMap.put(entity, frame);
            lastFrameTimeMap.put(entity, now);
        }

        entity.setCurrentSprite(spriteSet[frame]);
    }
    private BufferedImage scale(BufferedImage src, double factor) {
        int w = (int)(src.getWidth()  * factor);
        int h = (int)(src.getHeight() * factor);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}
