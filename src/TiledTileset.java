import com.google.gson.Gson;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

class TiledTileset {
    public int firstgid;
    public String name;
    public String image;
    public int imagewidth, imageheight;
    public int tilewidth, tileheight;
    public int tilecount, columns;
}

class TilesetManager {
    private final java.util.Map<Integer, TilesetData> tilesets = new HashMap<>();

    public void addTileset(int firstgid, String imagePath, int tileWidth, int tileHeight, int columns) {
        try {
            BufferedImage image = ImageIO.read(new File(imagePath));
            int tileCount = (image.getWidth() / tileWidth) * (image.getHeight() / tileHeight);
            tilesets.put(firstgid, new TilesetData(firstgid, image, tileWidth, tileHeight, columns, tileCount));
        } catch (IOException e) {
            System.err.println("[TILESET] Errore caricamento: " + imagePath + " - " + e.getMessage());
        }
    }

    public BufferedImage getTileImage(int gid) {
        if (gid <= 0) return null;
        TilesetData tileset = null;
        int maxFirstgid = 0;
        for (java.util.Map.Entry<Integer, TilesetData> entry : tilesets.entrySet()) {
            int fg = entry.getKey();
            if (fg <= gid && fg > maxFirstgid) { maxFirstgid = fg; tileset = entry.getValue(); }
        }
        return tileset == null ? null : tileset.getTileImage(gid - tileset.firstgid);
    }
}

class TilesetData {
    final int firstgid;
    final int tileWidth, tileHeight, columns, tileCount;
    private final BufferedImage image;
    private final java.util.Map<Integer, BufferedImage> cache = new HashMap<>();

    TilesetData(int firstgid, BufferedImage image, int tileWidth, int tileHeight, int columns, int tileCount) {
        this.firstgid  = firstgid;
        this.image     = image;
        this.tileWidth = tileWidth; this.tileHeight = tileHeight;
        this.columns   = columns;   this.tileCount  = tileCount;
    }

    BufferedImage getTileImage(int localId) {
        if (localId < 0 || localId >= tileCount) return null;
        return cache.computeIfAbsent(localId, id -> {
            int col = id % columns, row = id / columns;
            return image.getSubimage(col * tileWidth, row * tileHeight, tileWidth, tileHeight);
        });
    }
}

class TiledObject {
    public int id;
    public String name, type;
    public double x, y, width, height;
    public boolean visible;
    public TiledObjectProperties properties;
}

class TiledObjectProperties {
    public String targetMap;
    public int spawnX, spawnY;
    public String enemyType;
    public String itemType;
}

class TileLayer {
    public String name, type;
    public int width, height;
    public long[] data;
    public boolean visible;
    public List<TiledObject> objects;
}

class TiledMap {
    public int width, height;
    public int tilewidth, tileheight;
    public List<TiledTileset> tilesets;
    public List<TileLayer> layers;

    public TileLayer getLayer(String name) {
        for (TileLayer layer : layers)
            if (layer.name.equals(name)) return layer;
        return null;
    }
}

class TiledMapLoader {
    private static final Gson gson = new Gson();

    public static TiledMap loadMap(String filePath) {
        try (FileReader reader = new FileReader(filePath)) {
            return gson.fromJson(reader, TiledMap.class);
        } catch (IOException e) {
            System.err.println("Errore nel caricamento della mappa: " + e.getMessage());
            return null;
        }
    }
}

class TiledGameIntegration {
    private final TiledMap tiledMap;
    private final List<TriggerZone> triggerZones = new ArrayList<>();
    private final List<Door>        doors        = new ArrayList<>();
    private final List<Stairs>      stairs       = new ArrayList<>();
    private final List<Chest>       chests       = new ArrayList<>();

    TiledGameIntegration(String jsonPath) {
        this.tiledMap = TiledMapLoader.loadMap(jsonPath);
        if (tiledMap == null) throw new RuntimeException("Impossibile caricare la mappa: " + jsonPath);
        parseObjects();
    }

    private void parseObjects() {
        int tw = tiledMap.tilewidth, th = tiledMap.tileheight;
        for (TileLayer layer : tiledMap.layers) {
            if (!"objectgroup".equals(layer.type) || layer.objects == null) continue;
            for (TiledObject obj : layer.objects) {
                int x = (int) obj.x / tw, y = (int) obj.y / th;
                String type   = obj.type   != null ? obj.type   : "";
                String name   = obj.name   != null ? obj.name   : "";
                String target = (obj.properties != null) ? obj.properties.targetMap : null;
                if ("TriggerObject".equals(type)) parseTrigger(name, x, y, target);
                else if ("Chest".equals(type))    parseChest(x, y);
            }
        }
    }

    private void parseTrigger(String name, int x, int y, String target) {
        switch (name) {
            case "Door" -> {
                Door door = new Door(x, y);
                door.getTriggerZone().setTargetMap(target);
                doors.add(door);
                triggerZones.add(door.getTriggerZone());
            }
            case "Stairs" -> {
                Stairs stair = new Stairs(x, y);
                stair.getTriggerZone().setTargetMap(target);
                stairs.add(stair);
                triggerZones.add(stair.getTriggerZone());
            }
            default -> triggerZones.add(new TriggerZone(x, y, target));
        }
    }

    private void parseChest(int x, int y) {
        Chest chest = new Chest(null);
        chest.setPosition(x, y);
        chests.add(chest);
    }

    public List<TriggerZone>  getTriggerZones()    { return new ArrayList<>(triggerZones); }
    public List<Door>         getDoors()           { return new ArrayList<>(doors); }
    public List<Stairs>       getStairs()          { return new ArrayList<>(stairs); }
    public Chest              getChest(int index)  { return (index >= 0 && index < chests.size()) ? chests.get(index) : null; }

    public List<WorldObject> getAllWorldObjects() {
        List<WorldObject> all = new ArrayList<>();
        all.addAll(doors); all.addAll(stairs); all.addAll(chests);
        return all;
    }

    public int  getMapWidthInTiles()  { return tiledMap.width; }
    public int  getMapHeightInTiles() { return tiledMap.height; }
    public int  getTileWidth()        { return tiledMap.tilewidth; }
    public int  getTileHeight()       { return tiledMap.tileheight; }
    public TiledMap getTiledMap()     { return tiledMap; }

    public long[] getLayerData(String layerName) {
        TileLayer layer = tiledMap.getLayer(layerName);
        return layer != null ? layer.data : null;
    }

    private static final long TILE_GID_MASK = 0x1FFFFFFFL;

    public List<int[]> getCollisionTilePositions(String layerName) {
        List<int[]> positions = new ArrayList<>();
        TileLayer layer = tiledMap.getLayer(layerName);
        if (layer == null || layer.data == null) return positions;
        for (int y = 0; y < tiledMap.height; y++)
            for (int x = 0; x < tiledMap.width; x++)
                if ((layer.data[y * tiledMap.width + x] & TILE_GID_MASK) > 0)
                    positions.add(new int[]{x, y});
        return positions;
    }
}

class TiledMapRenderer {
    private static final long FLIPPED_H    = 0x80000000L;
    private static final long FLIPPED_V    = 0x40000000L;
    private static final long FLIPPED_D    = 0x20000000L;
    private static final long TILE_GID_MASK = 0x1FFFFFFFL;

    private final TiledGameIntegration integration;
    private final TilesetManager tilesetManager = new TilesetManager();

    TiledMapRenderer(TiledGameIntegration integration) { this.integration = integration; }

    public void addTileset(int firstgid, String imagePath, int tileWidth, int tileHeight, int columns) {
        tilesetManager.addTileset(firstgid, imagePath, tileWidth, tileHeight, columns);
    }

    public void renderLayer(Graphics2D g, String layerName) {
        long[] data = integration.getLayerData(layerName);
        if (data == null) return;
        int mapW = integration.getMapWidthInTiles();
        int tw   = integration.getTileWidth();
        int th   = integration.getTileHeight();

        for (int i = 0; i < data.length; i++) {
            long raw = data[i];
            int  gid = (int)(raw & TILE_GID_MASK);
            if (gid <= 0) continue;
            BufferedImage tile = tilesetManager.getTileImage(gid);
            if (tile == null) continue;

            int px = (i % mapW) * tw;
            int py = (i / mapW) * th;

            boolean fH = (raw & FLIPPED_H) != 0;
            boolean fV = (raw & FLIPPED_V) != 0;
            boolean fD = (raw & FLIPPED_D) != 0;

            if (fH || fV || fD) {
                java.awt.geom.AffineTransform old = g.getTransform();
                g.translate(px + tw / 2.0, py + th / 2.0);
                if (fD) {
                    g.rotate(Math.PI / 2);
                    if (fH && fV) g.rotate(Math.PI);
                    else if (fV)  g.scale(1, -1);
                    else if (!fH) g.scale(-1, 1);
                } else {
                    if (fH) g.scale(-1, 1);
                    if (fV) g.scale(1, -1);
                }
                g.drawImage(tile, -tw / 2, -th / 2, null);
                g.setTransform(old);
            } else {
                g.drawImage(tile, px, py, null);
            }
        }
    }

    public void renderBackgroundLayers(Graphics2D g) {
        for (TileLayer layer : integration.getTiledMap().layers) {
            if (isTileLayer(layer)) {
                String n = layer.name.toLowerCase();
                if (n.contains("1") || n.contains("2")) renderLayer(g, layer.name);
            }
        }
    }

    public void renderForegroundLayer(Graphics2D g) {
        for (TileLayer layer : integration.getTiledMap().layers)
            if (isTileLayer(layer) && layer.name.toLowerCase().contains("3"))
                renderLayer(g, layer.name);
    }

    private boolean isTileLayer(TileLayer layer) {
        return "tilelayer".equals(layer.type) && layer.visible && layer.data != null;
    }
}
