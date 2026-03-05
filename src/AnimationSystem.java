import javax.imageio.ImageIO;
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

    // Indici delle righe dello sprite sheet per direzione
    private static final int ROW_DOWN  = 0;
    private static final int ROW_RIGHT = 1;
    private static final int ROW_UP    = 2;
    private static final int ROW_LEFT  = 3;

    private static final int FRAMES            = 4;
    private static final int FRAME_DURATION_MS = 150;

    private static final int SPRITE_SIZE  = 100;
    private static final int BAT_SIZE     = 32;
    private static final int KNIGHT_SIZE  = 128;

    // [dir][frame] — pre-calcolato al caricamento
    private final BufferedImage[] playerSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] zombieSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] batSprites      = new BufferedImage[FRAMES];
    private final BufferedImage[] knightSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] skeletonSprites = new BufferedImage[FRAMES];
    private final BufferedImage[] bossSprites     = new BufferedImage[FRAMES];

    private final Map<Entity, Integer> currentFrameMap  = new HashMap<>();
    private final Map<Entity, Long>    lastFrameTimeMap = new HashMap<>();
    private final Map<Entity, Integer> currentDirMap    = new HashMap<>();

    // Sistema d'attacco — delegato quando l'entità sta attaccando


    public movmentAnimationSystem() {
        loadSprites();
    }

    /** Mappa dirX/dirY → indice riga sheet. */
    private int dirToRow(int dirX, int dirY) {
        if      (dirY ==  1) return ROW_DOWN;
        else if (dirX ==  1) return ROW_RIGHT;
        else if (dirY == -1) return ROW_UP;
        else if (dirX == -1) return ROW_LEFT;
        return ROW_DOWN;
    }

    private void loadSprites() {
        try {
            BufferedImage soldierSheet = ImageIO.read(new File("pngs/Soldier.png"));
            BufferedImage zombieSheet  = ImageIO.read(new File("pngs/Zombie.png"));
            BufferedImage batSheet     = ImageIO.read(new File("pngs/Bat.png"));
            BufferedImage knightSheet  = ImageIO.read(new File("pngs/knight.png"));

            for (int dir = 0; dir < 4; dir++) {
                for (int f = 0; f < FRAMES; f++) {
                    playerSprites[f]   = soldierSheet.getSubimage(f * SPRITE_SIZE,  SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                    zombieSprites[f]   = zombieSheet .getSubimage(f * SPRITE_SIZE,  SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                    batSprites[f]      = batSheet    .getSubimage(f * BAT_SIZE,     BAT_SIZE,    BAT_SIZE,    BAT_SIZE);
                    knightSprites[f]   = knightSheet .getSubimage(f * KNIGHT_SIZE,  KNIGHT_SIZE, KNIGHT_SIZE, KNIGHT_SIZE);
                    skeletonSprites[f] = zombieSheet .getSubimage(f * SPRITE_SIZE,  SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                    bossSprites[f]     = knightSheet .getSubimage(f * KNIGHT_SIZE,  KNIGHT_SIZE, KNIGHT_SIZE, KNIGHT_SIZE);
                }
            }
            System.out.println("[AnimationSystem] Sprite movimento caricati correttamente.");
        } catch (IOException e) {
            System.err.println("[AnimationSystem] Errore caricamento sprite: " + e.getMessage());
        }
    }

    @Override
    public void animate(Entity entity) {
        // Delega all'animazione d'attacco se l'entità sta attaccando


        // Seleziona il set di sprite corretto per il tipo di entità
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

        // Direzione effettiva: se fermo usa l'ultima direzione non-zero
        int effectiveDirX = isMoving ? entity.dirX : entity.getLastDirX();
        int effectiveDirY = isMoving ? entity.dirY : entity.getLastDirY();
        int dir = dirToRow(effectiveDirX, effectiveDirY);

        // Idle: aggiorna la mappa e mostra frame 0
        if (!isMoving) {
            currentDirMap.put(entity, dir);
            entity.setCurrentSprite(spriteSet[0]);
            return;
        }

        // Cambio direzione → reset frame
        int lastDir = currentDirMap.getOrDefault(entity, -1);
        if (dir != lastDir) {
            currentDirMap.put(entity, dir);
            currentFrameMap.put(entity, 0);
            lastFrameTimeMap.put(entity, System.currentTimeMillis());
            entity.setCurrentSprite(spriteSet[0]);
            return;
        }

        // Avanza frame se è trascorso abbastanza tempo
        long now      = System.currentTimeMillis();
        long lastTime = lastFrameTimeMap.getOrDefault(entity, now);
        int  frame    = currentFrameMap.getOrDefault(entity, 0);

        if (now - lastTime >= FRAME_DURATION_MS) {
            frame = (frame + 1) % FRAMES;
            currentFrameMap.put(entity, frame);
            lastFrameTimeMap.put(entity, now);
        }

        entity.setCurrentSprite(spriteSet[frame]);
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

    // Righe dello sheet usate per l'attacco, per ciascuna direzione (DOWN/RIGHT/UP/LEFT)
    // Se lo sheet non ha righe dedicate all'attacco, si riciclano quelle del movimento


    // [dir][frame]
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

    /** Mappa dirX/dirY → indice 0-3 (DOWN/RIGHT/UP/LEFT). */


    private void loadSprites() {
        try {
            BufferedImage soldierSheet = ImageIO.read(new File("pngs/Soldier.png"));
            BufferedImage zombieSheet  = ImageIO.read(new File("pngs/Zombie.png"));
            BufferedImage batSheet     = ImageIO.read(new File("pngs/Bat.png"));
            BufferedImage knightSheet  = ImageIO.read(new File("pngs/knight.png"));

            for (int d = 0; d < 4; d++) {
                for (int f = 0; f < FRAMES; f++) {
                    playerSprites[f]   = soldierSheet.getSubimage(f * SPRITE_SIZE+1,  2*SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                    zombieSprites[f]   = zombieSheet .getSubimage(f * SPRITE_SIZE+1,  2*SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                    batSprites[f]      = batSheet    .getSubimage(f * BAT_SIZE,     BAT_SIZE,    BAT_SIZE,    BAT_SIZE);
                    knightSprites[f]   = knightSheet .getSubimage(f * KNIGHT_SIZE,  KNIGHT_SIZE, KNIGHT_SIZE, KNIGHT_SIZE);
                    skeletonSprites[f] = zombieSheet .getSubimage(f * SPRITE_SIZE,  SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                    bossSprites[f]     = knightSheet .getSubimage(f * KNIGHT_SIZE,  KNIGHT_SIZE, KNIGHT_SIZE, KNIGHT_SIZE);
                }
            }
            System.out.println("[AttackAnimationSystem] Sprite attacco caricati correttamente.");
        } catch (IOException e) {
            System.err.println("[AttackAnimationSystem] Errore caricamento sprite: " + e.getMessage());
        }
    }

    @Override
    public void animate(Entity entity) {
        // Seleziona il set di sprite corretto per il tipo di entità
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

        // Direzione: usa lastDir se dirX/dirY sono 0 (AttackState ferma il movimento)
        boolean isMoving = (entity.dirX != 0 || entity.dirY != 0);
        int effectiveDirX = isMoving ? entity.dirX : entity.getLastDirX();
        int effectiveDirY = isMoving ? entity.dirY : entity.getLastDirY();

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
                // Ciclo d'attacco completato → torna al movimento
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
}
