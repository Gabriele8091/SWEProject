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

class movmentAnimationSystem implements AnimationSystem {
    private static final int FRAMES            = 4;
    private static final int FRAME_DURATION_MS = 150;
    private static final int SPRITE_SIZE       = 100;
    private static final int BAT_SIZE          = 32;
    private static final int KNIGHT_SIZE       = 128;
    private static final int BOSS_SIZE         = 125;

    private final BufferedImage[] playerSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] zombieSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] batSprites      = new BufferedImage[FRAMES];
    private final BufferedImage[] knightSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] skeletonSprites = new BufferedImage[FRAMES];
    private final BufferedImage[] bossSprites     = new BufferedImage[FRAMES];

    private final Map<Entity, Integer> frameMap = new HashMap<>();
    private final Map<Entity, Long>    timeMap  = new HashMap<>();

    movmentAnimationSystem() { loadSprites(); }

    private void loadSprites() {
        try {
            BufferedImage soldier  = ImageIO.read(new File("pngs/Soldier.png"));
            BufferedImage zombie   = ImageIO.read(new File("pngs/Zombie.png"));
            BufferedImage bat      = ImageIO.read(new File("pngs/Bat.png"));
            BufferedImage knight   = ImageIO.read(new File("pngs/knight.png"));
            BufferedImage skeleton = ImageIO.read(new File("pngs/skeleton.png"));
            BufferedImage boss     = ImageIO.read(new File("pngs/boss.png"));
            for (int f = 0; f < FRAMES; f++) {
                playerSprites[f]   = soldier .getSubimage(f * SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                zombieSprites[f]   = zombie  .getSubimage(f * SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                batSprites[f]      = bat     .getSubimage(f * BAT_SIZE,    0,           BAT_SIZE,    BAT_SIZE);
                knightSprites[f]   = knight  .getSubimage(f * KNIGHT_SIZE, KNIGHT_SIZE, KNIGHT_SIZE, KNIGHT_SIZE);
                skeletonSprites[f] = scale(skeleton.getSubimage(f * BOSS_SIZE, 0, BOSS_SIZE, BOSS_SIZE), 0.3);
                bossSprites[f]     = scale(boss    .getSubimage(f * BOSS_SIZE, 0, BOSS_SIZE, BOSS_SIZE), 0.7);
            }
        } catch (IOException e) {
            System.err.println("[AnimationSystem] Errore caricamento sprite: " + e.getMessage());
        }
    }

    @Override
    public void animate(Entity entity) {
        BufferedImage[] sprites;
            if (entity instanceof GameCharacter) {
                sprites = playerSprites;
            } else if (entity instanceof Bat) {
                sprites = batSprites;
            } else if (entity instanceof Zombie) {
                sprites = zombieSprites;
            } else if (entity instanceof Knight) {
                sprites = knightSprites;
            } else if (entity instanceof Skeleton) {
                sprites = skeletonSprites;
            } else if (entity instanceof Boss) {
                sprites = bossSprites;
            } else {
                sprites = null;
            }
        if (sprites == null) return;

        if (entity.dirX == 0 && entity.dirY == 0) { entity.setCurrentSprite(sprites[0]); return; }

        long now  = System.currentTimeMillis();
        long last = timeMap.getOrDefault(entity, now);
        int  frame = frameMap.getOrDefault(entity, 0);

        if (now - last >= FRAME_DURATION_MS) {
            frame = (frame + 1) % FRAMES;
            frameMap.put(entity, frame);
            timeMap.put(entity, now);
        } else if (!frameMap.containsKey(entity)) {
            frameMap.put(entity, 0);
            timeMap.put(entity, now);
        }
        entity.setCurrentSprite(sprites[frame]);
    }

    private static BufferedImage scale(BufferedImage src, double factor) {
        int w = (int)(src.getWidth() * factor), h = (int)(src.getHeight() * factor);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}

class ProjectileAnimationSystem {
    public static final int FRAMES         = 4;
    public static final int SPRITE_SIZE    = 20;
    private static final int FRAME_DURATION_MS = 80;

    private final BufferedImage[] fireballFrames    = new BufferedImage[FRAMES];
    private final BufferedImage[] stormStrikeFrames = new BufferedImage[FRAMES];
    private final BufferedImage[] defaultFrames     = new BufferedImage[FRAMES];
    private BufferedImage arrowBase;

    private final Map<Projectile, Integer> frameMap = new HashMap<>();
    private final Map<Projectile, Long>    timeMap  = new HashMap<>();

    ProjectileAnimationSystem() {
        buildFireballSprites();
        buildStormStrikeSprites();
        buildDefaultSprites();
        buildArrowSprite();
    }

    private void buildFireballSprites() {
        Color[] core  = { new Color(255,120,0),  new Color(255,200,20), new Color(255,240,80), new Color(255,150,10) };
        Color[] glow  = { new Color(200,50,0,140),new Color(255,120,0,160),new Color(255,210,0,180),new Color(220,70,0,120) };
        int[] coreSz  = { 5, 6, 7, 6 };
        int[] glowSz  = { 9, 10, 10, 9 };
        for (int f = 0; f < FRAMES; f++)
            fireballFrames[f] = buildCircleSprite(SPRITE_SIZE, glow[f], core[f], glowSz[f], coreSz[f]);
    }

    private void buildStormStrikeSprites() {
        Color[] core  = { new Color(80,180,255), new Color(140,220,255), new Color(255,255,255), new Color(100,200,255) };
        Color[] glow  = { new Color(50,100,255,130),new Color(100,180,255,150),new Color(200,240,255,180),new Color(60,140,255,130) };
        int[] coreSz  = { 4, 5, 7, 5 };
        int[] glowSz  = { 8, 9, 10, 8 };
        for (int f = 0; f < FRAMES; f++)
            stormStrikeFrames[f] = buildCircleSprite(SPRITE_SIZE, glow[f], core[f], glowSz[f], coreSz[f]);
    }

    private void buildDefaultSprites() {
        for (int f = 0; f < FRAMES; f++)
            defaultFrames[f] = buildCircleSprite(SPRITE_SIZE, new Color(200,200,200,100), Color.WHITE, 8, 4 + f);
    }

    private BufferedImage buildCircleSprite(int size, Color glow, Color core, int glowR, int coreR) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int cx = size / 2, cy = size / 2;
        g.setColor(glow); g.fillOval(cx - glowR, cy - glowR, glowR * 2, glowR * 2);
        g.setColor(core); g.fillOval(cx - coreR, cy - coreR, coreR * 2, coreR * 2);
        g.dispose();
        return img;
    }

    private void buildArrowSprite() {
        try { arrowBase = ImageIO.read(new File("pngs/arrow.png")); return; } catch (IOException ignored) {}
        int w = 20, h = 10;
        arrowBase = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = arrowBase.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(180, 120, 40)); g.setStroke(new BasicStroke(2f)); g.drawLine(0, h/2, w-6, h/2);
        g.setColor(new Color(180, 180, 200)); g.fillPolygon(new int[]{w-6,w,w-6}, new int[]{1,h/2,h-1}, 3);
        g.setColor(new Color(220, 220, 255)); g.setStroke(new BasicStroke(1.5f));
        g.drawLine(0, h/2-2, 5, h/2); g.drawLine(0, h/2+2, 5, h/2);
        g.dispose();
    }

    private BufferedImage rotateArrow(float dirX, float dirY) {
        double angle = Math.atan2(dirY, dirX);
        int w = arrowBase.getWidth(), h = arrowBase.getHeight();
        int size = (int) Math.ceil(Math.sqrt(w * w + h * h));
        BufferedImage rotated = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = rotated.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(size / 2.0, size / 2.0);
        g.rotate(angle);
        g.drawImage(arrowBase, -w/2, -h/2, null);
        g.dispose();
        return rotated;
    }

    public BufferedImage getSprite(Projectile p) {
        if (p instanceof Arrow) return rotateArrow(p.dirX, p.dirY);

        BufferedImage[] frames;
        if (p instanceof Fireball) {
            frames = fireballFrames;
        } else if (p instanceof StormStrike) {
            frames = stormStrikeFrames;
        } else {
            frames = defaultFrames;
        }

        long now  = System.currentTimeMillis();
        int  frame = frameMap.getOrDefault(p, 0);
        long last  = timeMap.getOrDefault(p, now);

        if (now - last >= FRAME_DURATION_MS) {
            frame = (frame + 1) % FRAMES;
            frameMap.put(p, frame); timeMap.put(p, now);
        } else if (!frameMap.containsKey(p)) {
            frameMap.put(p, 0); timeMap.put(p, now);
        }
        return frames[frame % FRAMES];
    }

    public void remove(Projectile p) { frameMap.remove(p); timeMap.remove(p); }
}

class AttackAnimationSystem implements AnimationSystem {
    private static final int FRAMES            = 4;
    private static final int FRAME_DURATION_MS = 120;
    private static final int SPRITE_SIZE       = 100;
    private static final int BAT_SIZE          = 32;
    private static final int KNIGHT_SIZE       = 128;
    private static final int BOSS_SIZE         = 125;

    private final BufferedImage[] playerSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] zombieSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] batSprites      = new BufferedImage[FRAMES];
    private final BufferedImage[] knightSprites   = new BufferedImage[FRAMES];
    private final BufferedImage[] skeletonSprites = new BufferedImage[FRAMES];
    private final BufferedImage[] bossSprites     = new BufferedImage[FRAMES];

    private final Map<Entity, Integer> frameMap = new HashMap<>();
    private final Map<Entity, Long>    timeMap  = new HashMap<>();

    AttackAnimationSystem() { loadSprites(); }

    private void loadSprites() {
        try {
            BufferedImage soldier  = ImageIO.read(new File("pngs/Soldier.png"));
            BufferedImage zombie   = ImageIO.read(new File("pngs/Zombie.png"));
            BufferedImage bat      = ImageIO.read(new File("pngs/Bat.png"));
            BufferedImage knight   = ImageIO.read(new File("pngs/knight.png"));
            BufferedImage skeleton = ImageIO.read(new File("pngs/skeleton.png"));
            BufferedImage boss     = ImageIO.read(new File("pngs/boss.png"));
            for (int f = 0; f < FRAMES; f++) {
                playerSprites[f]   = soldier .getSubimage(f * SPRITE_SIZE + 1, 2 * SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                zombieSprites[f]   = zombie  .getSubimage(f * SPRITE_SIZE + 1, 2 * SPRITE_SIZE, SPRITE_SIZE, SPRITE_SIZE);
                batSprites[f]      = bat     .getSubimage(f * BAT_SIZE,        0,               BAT_SIZE,    BAT_SIZE);
                knightSprites[f]   = knight  .getSubimage(f * KNIGHT_SIZE,     KNIGHT_SIZE,     KNIGHT_SIZE, KNIGHT_SIZE);
                skeletonSprites[f] = scale(skeleton.getSubimage(f * BOSS_SIZE, 0, BOSS_SIZE, BOSS_SIZE), 0.3);
                bossSprites[f]     = scale(boss    .getSubimage(f * BOSS_SIZE, 0, BOSS_SIZE, BOSS_SIZE), 0.7);
            }
        } catch (IOException e) {
            System.err.println("[AttackAnimationSystem] Errore caricamento sprite: " + e.getMessage());
        }
    }

    @Override
    public void animate(Entity entity) {
        BufferedImage[] sprites;
        if (entity instanceof GameCharacter) {
            sprites = playerSprites;
        } else if (entity instanceof Bat) {
            sprites = batSprites;
        } else if (entity instanceof Zombie) {
            sprites = zombieSprites;
        } else if (entity instanceof Knight) {
            sprites = knightSprites;
        } else if (entity instanceof Skeleton) {
            sprites = skeletonSprites;
        } else if (entity instanceof Boss) {
            sprites = bossSprites;
        } else {
            sprites = null;
        }
        if (sprites == null) return;

        long now = System.currentTimeMillis();
        if (!timeMap.containsKey(entity)) { timeMap.put(entity, now); frameMap.put(entity, 0); }

        long last  = timeMap.get(entity);
        int  frame = frameMap.get(entity);

        if (now - last >= FRAME_DURATION_MS) {
            if (++frame >= FRAMES) {
                frameMap.remove(entity); timeMap.remove(entity);
                entity.endAttackAnim();
                entity.setCurrentSprite(sprites[0]);
                return;
            }
            frameMap.put(entity, frame);
            timeMap.put(entity, now);
        }
        entity.setCurrentSprite(sprites[frame]);
    }

    private static BufferedImage scale(BufferedImage src, double factor) {
        int w = (int)(src.getWidth() * factor), h = (int)(src.getHeight() * factor);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}
