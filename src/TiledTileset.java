import com.google.gson.Gson;
import java.io.FileReader;
import java.io.IOException;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.awt.Graphics2D;

class TiledTileset {
    public int firstgid;
    public String name;
    public String image;
    public int imagewidth;
    public int imageheight;
    public int tilewidth;
    public int tileheight;
    public int tilecount;
    public int columns;
}

/**
 * Classe per gestire manualmente i tilesets PNG.
 * Usata per caricare e tagliare i tile dalle immagini.
 */
class TilesetManager {

    // Mappa: firstgid -> TilesetData
    private final java.util.Map<Integer, TilesetData> tilesets;

    public TilesetManager() {
        this.tilesets = new HashMap<>();
    }

    /**
     * Aggiunge un tileset manualmente.
     *
     * @param firstgid Il primo ID globale del tileset (da Tiled)
     * @param imagePath Percorso dell'immagine PNG
     * @param tileWidth Larghezza di ogni tile in pixel
     * @param tileHeight Altezza di ogni tile in pixel
     * @param columns Numero di colonne nel tileset
     */
    public void addTileset(int firstgid, String imagePath, int tileWidth, int tileHeight, int columns) {
        try {
            BufferedImage image = ImageIO.read(new File(imagePath));
            int tileCount = (image.getWidth() / tileWidth) * (image.getHeight() / tileHeight);

            TilesetData data = new TilesetData(firstgid, image, tileWidth, tileHeight, columns, tileCount);
            tilesets.put(firstgid, data);

            System.out.println("[TILESET] Caricato: " + imagePath +
                " (firstgid=" + firstgid + ", tiles=" + tileCount + ", columns=" + columns + ")");
        } catch (IOException e) {
            System.err.println("[TILESET] Errore caricamento: " + imagePath + " - " + e.getMessage());
        }
    }

    /**
     * Ottiene l'immagine di un tile dato il suo ID globale.
     *
     * @param gid ID globale del tile (come nel JSON)
     * @return BufferedImage del tile, o null se non trovato
     */
    public BufferedImage getTileImage(int gid) {
        if (gid <= 0) return null;

        // Trova il tileset corretto
        TilesetData tileset = null;
        int maxFirstgid = 0;

        for (java.util.Map.Entry<Integer, TilesetData> entry : tilesets.entrySet()) {
            int firstgid = entry.getKey();
            if (firstgid <= gid && firstgid > maxFirstgid) {
                maxFirstgid = firstgid;
                tileset = entry.getValue();
            }
        }

        if (tileset == null) return null;

        // Calcola l'indice locale del tile
        int localId = gid - tileset.firstgid;
        return tileset.getTileImage(localId);
    }

    /**
     * Controlla se un tileset è stato caricato.
     */
    public boolean hasTileset(int firstgid) {
        return tilesets.containsKey(firstgid);
    }

    /**
     * Restituisce tutti i firstgid registrati.
     */
    public java.util.Set<Integer> getFirstgids() {
        return tilesets.keySet();
    }
}

/**
 * Dati interni di un tileset.
 */
class TilesetData {
    final int firstgid;
    final BufferedImage image;
    final int tileWidth;
    final int tileHeight;
    final int columns;
    final int tileCount;

    // Cache dei tile già estratti
    private final java.util.Map<Integer, BufferedImage> tileCache;

    TilesetData(int firstgid, BufferedImage image, int tileWidth, int tileHeight, int columns, int tileCount) {
        this.firstgid = firstgid;
        this.image = image;
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.columns = columns;
        this.tileCount = tileCount;
        this.tileCache = new HashMap<>();
    }

    BufferedImage getTileImage(int localId) {
        if (localId < 0 || localId >= tileCount) return null;

        // Controlla cache
        if (tileCache.containsKey(localId)) {
            return tileCache.get(localId);
        }

        // Calcola posizione nel tileset
        int col = localId % columns;
        int row = localId / columns;
        int x = col * tileWidth;
        int y = row * tileHeight;

        // Estrai il tile
        BufferedImage tile = image.getSubimage(x, y, tileWidth, tileHeight);
        tileCache.put(localId, tile);

        return tile;
    }
}

class TiledObject {
    public int id;
    public String name;
    public String type;      // Usato per identificare: "Door", "Chest", "TriggerZone", "Enemy", etc.
    public double x;
    public double y;
    public double width;
    public double height;
    public boolean visible;
    public TiledObjectProperties properties;  // Proprietà custom da Tiled
}

class TiledObjectProperties {
    // Aggiungi qui le proprietà custom che definisci in Tiled
    // Per esempio per una porta:
    public String targetMap;
    public int spawnX;
    public int spawnY;
    // Per un nemico:
    public String enemyType;  // "Skeleton", "Knight", "Boss", etc.
    // Per una chest:
    public String itemType;   // "HealthPotion", "Sword", "Bow", etc.
}

class TileLayer {
    public String name;
    public int width;
    public int height;
    public long[] data;       // Per i layer di tiles (long per supportare flip flags)
    public String type;       // "tilelayer" o "objectgroup"
    public boolean visible;
    public List<TiledObject> objects;  // Per i layer di oggetti
}

class TiledMap {
    public int width;         // Larghezza in tiles
    public int height;        // Altezza in tiles
    public int tilewidth;     // Larghezza singolo tile in pixel
    public int tileheight;    // Altezza singolo tile in pixel
    public List<TiledTileset> tilesets;
    public List<TileLayer> layers;

    // Metodi helper
    public int getWidthInPixels() {
        return width * tilewidth;
    }

    public int getHeightInPixels() {
        return height * tileheight;
    }

    public TileLayer getLayer(String name) {
        for (TileLayer layer : layers) {
            if (layer.name.equals(name)) {
                return layer;
            }
        }
        return null;
    }

    public TileLayer getObjectLayer() {
        for (TileLayer layer : layers) {
            if ("objectgroup".equals(layer.type)) {
                return layer;
            }
        }
        return null;
    }

    public List<TiledObject> getObjectsByType(String type) {
        List<TiledObject> result = new ArrayList<>();
        for (TileLayer layer : layers) {
            if ("objectgroup".equals(layer.type) && layer.objects != null) {
                for (TiledObject obj : layer.objects) {
                    if (type.equals(obj.type)) {
                        result.add(obj);
                    }
                }
            }
        }
        return result;
    }
}

class TiledMapLoader {
    private static final Gson gson = new Gson();

    public static TiledMap loadMap(String filePath) {
        try (FileReader reader = new FileReader(filePath)) {
            TiledMap map = gson.fromJson(reader, TiledMap.class);
            System.out.println("Mappa caricata: " + filePath);
            System.out.println("Dimensioni: " + map.width + "x" + map.height + " tiles");
            System.out.println("Layers trovati: " + map.layers.size());
            return map;
        } catch (IOException e) {
            System.err.println("Errore nel caricamento della mappa: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}

/**
 * Classe per estrarre oggetti di gioco da una mappa Tiled.
 *
 * Da Tiled vengono creati:
 * - TriggerZones, Doors, Stairs (oggetti di tipo "TriggerObject")
 * - Chest vuote (oggetti di tipo "Chest") - da riempire manualmente
 *
 * Manualmente si creano:
 * - Player
 * - Nemici
 * - Contenuto delle chest
 *
 * Le collisioni sono gestite dal CollisionManager.
 */
class TiledGameIntegration {

    private final TiledMap tiledMap;

    // Oggetti estratti da Tiled
    private final List<TriggerZone> triggerZones;
    private final List<Door> doors;
    private final List<Stairs> stairs;
    private final List<Chest> chests;

    public TiledGameIntegration(String jsonPath) {
        this.tiledMap = TiledMapLoader.loadMap(jsonPath);
        if (tiledMap == null) {
            throw new RuntimeException("Impossibile caricare la mappa: " + jsonPath);
        }

        // Inizializza le liste
        this.triggerZones = new ArrayList<>();
        this.doors = new ArrayList<>();
        this.stairs = new ArrayList<>();
        this.chests = new ArrayList<>();

        // Estrai oggetti da Tiled
        parseObjectsFromTiled();
    }

    // ==================== PARSING OGGETTI DA TILED ====================

    private void parseObjectsFromTiled() {
        int tileWidth = tiledMap.tilewidth;
        int tileHeight = tiledMap.tileheight;

        for (TileLayer layer : tiledMap.layers) {
            if (!"objectgroup".equals(layer.type) || layer.objects == null) {
                continue;
            }

            for (TiledObject obj : layer.objects) {
                // Converti da pixel a tile
                int xPixel = (int) obj.x;
                int yPixel = (int) obj.y;
                int x = xPixel / tileWidth;
                int y = yPixel / tileHeight;

                String type = obj.type != null ? obj.type : "";
                String name = obj.name != null ? obj.name : "";
                String targetMap = (obj.properties != null && obj.properties.targetMap != null)
                    ? obj.properties.targetMap : null;

                switch (type) {
                    case "TriggerObject" -> parseTriggerObject(name, x, y, targetMap);
                    case "Chest" -> parseChest(name, x, y);
                    default -> {
                        if (!type.isEmpty()) {
                            System.out.println("[TILED] Oggetto ignorato: type=" + type + " at (" + x + ", " + y + ")");
                        }
                    }
                }
            }
        }

        System.out.println("[TILED] Oggetti caricati: " +
            triggerZones.size() + " TriggerZones, " +
            doors.size() + " Doors, " +
            stairs.size() + " Stairs, " +
            chests.size() + " Chests");
    }

    /**
     * Parsa un TriggerObject in base al suo nome.
     * In Tiled: type="TriggerObject", name="Door"/"Stairs"/"TriggerZone"
     */
    private void parseTriggerObject(String name, int x, int y, String targetMap) {
        switch (name) {
            case "Door" -> {
                Door door = new Door(x, y);
                door.getTriggerZone().setTargetMap(targetMap);
                doors.add(door);
                triggerZones.add(door.getTriggerZone());
                System.out.println("[TILED] Door creata: (" + x + ", " + y + ") -> targetMap=" + targetMap);
            }
            case "Stairs" -> {
                Stairs stair = new Stairs(x, y);
                stair.getTriggerZone().setTargetMap(targetMap);
                stairs.add(stair);
                triggerZones.add(stair.getTriggerZone());
                System.out.println("[TILED] Stairs create: (" + x + ", " + y + ") -> targetMap=" + targetMap);
            }
            case "TriggerZone" -> {
                TriggerZone trigger = new TriggerZone(x, y, targetMap);
                triggerZones.add(trigger);
                System.out.println("[TILED] TriggerZone creata: (" + x + ", " + y + ") -> targetMap=" + targetMap);
            }
            default -> {
                // TriggerObject generico
                TriggerZone trigger = new TriggerZone(x, y, targetMap);
                triggerZones.add(trigger);
                System.out.println("[TILED] TriggerZone generica creata: (" + x + ", " + y + ") -> targetMap=" + targetMap);
            }
        }
    }

    /**
     * Parsa una Chest vuota.
     * In Tiled: type="Chest", name opzionale per identificarla
     */
    private void parseChest(String name, int x, int y) {
        Chest chest = new Chest(null); // Vuota, da riempire manualmente
        chest.setPosition(x, y);
        chests.add(chest);
        System.out.println("[TILED] Chest vuota creata: (" + x + ", " + y + ")" +
            (name.isEmpty() ? "" : " name=" + name));
    }

    // ==================== GETTERS OGGETTI ESTRATTI ====================

    /**
     * Restituisce tutte le TriggerZone (incluse quelle di Door e Stairs).
     */
    public List<TriggerZone> getTriggerZones() {
        return new ArrayList<>(triggerZones);
    }

    /**
     * Restituisce tutte le Door.
     */
    public List<Door> getDoors() {
        return new ArrayList<>(doors);
    }

    /**
     * Restituisce tutte le Stairs.
     */
    public List<Stairs> getStairs() {
        return new ArrayList<>(stairs);
    }

    /**
     * Restituisce tutte le Chest (vuote, da riempire).
     */
    public List<Chest> getChests() {
        return new ArrayList<>(chests);
    }

    /**
     * Restituisce una Chest per indice (per riempirla manualmente).
     */
    public Chest getChest(int index) {
        if (index >= 0 && index < chests.size()) {
            return chests.get(index);
        }
        return null;
    }

    /**
     * Restituisce tutti i WorldObject (Doors, Stairs, Chests).
     */
    public List<WorldObject> getAllWorldObjects() {
        List<WorldObject> all = new ArrayList<>();
        all.addAll(doors);
        all.addAll(stairs);
        all.addAll(chests);
        return all;
    }

    // ==================== GETTERS PER DIMENSIONI ====================

    public int getMapWidthInTiles() {
        return tiledMap.width;
    }

    public int getMapHeightInTiles() {
        return tiledMap.height;
    }

    public int getMapWidthInPixels() {
        return tiledMap.getWidthInPixels();
    }

    public int getMapHeightInPixels() {
        return tiledMap.getHeightInPixels();
    }

    public int getTileWidth() {
        return tiledMap.tilewidth;
    }

    public int getTileHeight() {
        return tiledMap.tileheight;
    }

    // ==================== LAYER DATA PER RENDERING ====================

    /**
     * Ottiene i dati di un layer per il rendering grafico.
     */
    public long[] getLayerData(String layerName) {
        TileLayer layer = tiledMap.getLayer(layerName);
        return (layer != null) ? layer.data : null;
    }

    /**
     * Ottiene il tile ID in una specifica posizione di un layer.
     */
    public int getTileAt(String layerName, int tileX, int tileY) {
        TileLayer layer = tiledMap.getLayer(layerName);
        if (layer == null || layer.data == null) return -1;
        if (tileX < 0 || tileX >= tiledMap.width || tileY < 0 || tileY >= tiledMap.height) return -1;

        int index = tileY * tiledMap.width + tileX;
        long rawGid = layer.data[index];
        return (int)(rawGid & 0x1FFFFFFFL); // Maschera i flip flags
    }

    // ==================== COLLISION DATA PER COLLISION MANAGER ====================

    /**
     * Estrae le posizioni dei tile occupati da un layer (es. "Layer2" per collisioni).
     * Restituisce una lista di coordinate [x, y] in pixel dove ci sono tile solidi.
     * Da passare al CollisionManager.
     *
     * @param collisionLayerName nome del layer di collisione (es. "Layer2")
     * @return lista di int[2] con coordinate [x, y] in pixel dei tile solidi
     */
    // Costanti per mascherare i flip flags di Tiled
    private static final long FLIPPED_HORIZONTALLY_FLAG = 0x80000000L;
    private static final long FLIPPED_VERTICALLY_FLAG   = 0x40000000L;
    private static final long FLIPPED_DIAGONALLY_FLAG   = 0x20000000L;
    private static final long TILE_GID_MASK = 0x1FFFFFFFL; // Maschera per ottenere il GID reale

    public List<int[]> getCollisionTilePositions(String collisionLayerName) {
        List<int[]> positions = new ArrayList<>();
        TileLayer layer = tiledMap.getLayer(collisionLayerName);

        if (layer == null || layer.data == null) {
            System.err.println("[TILED] Layer di collisione non trovato: " + collisionLayerName);
            return positions;
        }

        for (int y = 0; y < tiledMap.height; y++) {
            for (int x = 0; x < tiledMap.width; x++) {
                int index = y * tiledMap.width + x;
                long rawGid = layer.data[index];
                int gid = (int)(rawGid & TILE_GID_MASK); // Maschera i flip flags
                if (gid > 0) { // Tile presente = solido
                    positions.add(new int[]{x, y});
                }
            }
        }

        System.out.println("[TILED] Trovati " + positions.size() + " tile di collisione nel layer: " + collisionLayerName);
        return positions;
    }

    /**
     * Restituisce la lista dei tilesets per caricare le immagini.
     */
    public List<TiledTileset> getTilesets() {
        return tiledMap.tilesets;
    }

    /**
     * Restituisce la TiledMap originale per accesso diretto se necessario.
     */
    public TiledMap getTiledMap() {
        return tiledMap;
    }
}

/**
 * Classe per renderizzare una mappa Tiled usando i tilesets PNG.
 * I tilesets devono essere caricati manualmente con TilesetManager.
 */
class TiledMapRenderer {

    private final TiledGameIntegration integration;
    private final TilesetManager tilesetManager;

    public TiledMapRenderer(TiledGameIntegration integration) {
        this.integration = integration;
        this.tilesetManager = new TilesetManager();
    }

    /**
     * Aggiunge un tileset PNG manualmente.
     * Chiama questo metodo per ogni PNG del tileset prima di renderizzare.
     *
     * Esempio per map1.tmj che usa sheet (1).png:
     * renderer.addTileset(1, "pngs/sheet (1).png", 16, 16, 24);
     *
     * Esempio per castle_lvl1.tmj che usa due tilesets:
     * renderer.addTileset(1, "pngs/mainlevbuild.png", 16, 16, 64);
     * renderer.addTileset(2561, "pngs/sheet (1).png", 16, 16, 24);
     *
     * @param firstgid Il firstgid del tileset (dal JSON della mappa)
     * @param imagePath Percorso del file PNG
     * @param tileWidth Larghezza tile in pixel
     * @param tileHeight Altezza tile in pixel
     * @param columns Numero di colonne nel tileset
     */
    public void addTileset(int firstgid, String imagePath, int tileWidth, int tileHeight, int columns) {
        tilesetManager.addTileset(firstgid, imagePath, tileWidth, tileHeight, columns);
    }

    // Costanti per mascherare i flip flags di Tiled
    private static final long FLIPPED_HORIZONTALLY_FLAG = 0x80000000L;
    private static final long FLIPPED_VERTICALLY_FLAG   = 0x40000000L;
    private static final long FLIPPED_DIAGONALLY_FLAG   = 0x20000000L;
    private static final long TILE_GID_MASK = 0x1FFFFFFFL;

    /**
     * Renderizza un layer di tile su un Graphics2D.
     *
     * @param g Graphics2D su cui disegnare
     * @param layerName Nome del layer (es. "Livello tile 1")
     */
    public void renderLayer(Graphics2D g, String layerName) {
        long[] data = integration.getLayerData(layerName);
        if (data == null) {
            System.err.println("[RENDERER] Layer non trovato: " + layerName);
            return;
        }

        int mapWidth = integration.getMapWidthInTiles();
        int tileWidth = integration.getTileWidth();
        int tileHeight = integration.getTileHeight();

        for (int i = 0; i < data.length; i++) {
            long rawGid = data[i];
            int gid = (int)(rawGid & TILE_GID_MASK); // Maschera i flip flags
            if (gid <= 0) continue;

            BufferedImage tileImage = tilesetManager.getTileImage(gid);
            if (tileImage == null) continue;

            int tileX = i % mapWidth;
            int tileY = i / mapWidth;
            int pixelX = tileX * tileWidth;
            int pixelY = tileY * tileHeight;

            // Estrai i flag di trasformazione
            boolean flipH = (rawGid & FLIPPED_HORIZONTALLY_FLAG) != 0;
            boolean flipV = (rawGid & FLIPPED_VERTICALLY_FLAG) != 0;
            boolean flipD = (rawGid & FLIPPED_DIAGONALLY_FLAG) != 0;

            if (flipH || flipV || flipD) {
                // Salva la trasformazione corrente
                java.awt.geom.AffineTransform oldTransform = g.getTransform();

                // Sposta al centro del tile per ruotare
                g.translate(pixelX + tileWidth / 2.0, pixelY + tileHeight / 2.0);

                // Applica le trasformazioni secondo le regole di Tiled
                // flipD = rotazione 90° antioraria + flip orizzontale
                if (flipD) {
                    g.rotate(Math.PI / 2); // 90° orario
                    if (flipH && flipV) {
                        // 90° antiorario (270° orario)
                        g.rotate(Math.PI); // altri 180°
                    } else if (flipH) {
                        // 90° orario - già fatto
                    } else if (flipV) {
                        // 90° orario + flip verticale = 270° orario
                        g.scale(1, -1);
                    } else {
                        // Solo flipD = 90° antiorario + flip H
                        g.scale(-1, 1);
                    }
                } else {
                    // Solo flip senza rotazione
                    if (flipH) g.scale(-1, 1);
                    if (flipV) g.scale(1, -1);
                }

                // Disegna il tile centrato
                g.drawImage(tileImage, -tileWidth / 2, -tileHeight / 2, null);

                // Ripristina la trasformazione
                g.setTransform(oldTransform);
            } else {
                g.drawImage(tileImage, pixelX, pixelY, null);
            }
        }
    }

    /**
     * Renderizza tutti i layer di tile (non object) nell'ordine corretto.
     *
     * @param g Graphics2D su cui disegnare
     */
    public void renderAllLayers(Graphics2D g) {
        TiledMap map = integration.getTiledMap();
        for (TileLayer layer : map.layers) {
            if ("tilelayer".equals(layer.type) && layer.visible && layer.data != null) {
                renderLayer(g, layer.name);
            }
        }
    }

    /**
     * Renderizza solo i layer di sfondo (layer 1 e 2).
     * Da chiamare PRIMA di disegnare le entità.
     *
     * @param g Graphics2D su cui disegnare
     */
    public void renderBackgroundLayers(Graphics2D g) {
        TiledMap map = integration.getTiledMap();
        for (TileLayer layer : map.layers) {
            if ("tilelayer".equals(layer.type) && layer.visible && layer.data != null) {
                String name = layer.name.toLowerCase();
                // Renderizza layer 1 e 2 (sfondo e collisioni)
                if (name.contains("1") || name.contains("2")) {
                    renderLayer(g, layer.name);
                }
            }
        }
    }

    /**
     * Renderizza solo il layer 3 (foreground/overlay).
     * Da chiamare DOPO aver disegnato le entità per l'effetto "passare sotto".
     *
     * @param g Graphics2D su cui disegnare
     */
    public void renderForegroundLayer(Graphics2D g) {
        TiledMap map = integration.getTiledMap();
        for (TileLayer layer : map.layers) {
            if ("tilelayer".equals(layer.type) && layer.visible && layer.data != null) {
                String name = layer.name.toLowerCase();
                // Renderizza solo layer 3 (foreground)
                if (name.contains("3")) {
                    renderLayer(g, layer.name);
                }
            }
        }
    }

    /**
     * Restituisce l'immagine di un tile dato il suo GID.
     */
    public BufferedImage getTileImage(int gid) {
        return tilesetManager.getTileImage(gid);
    }

    /**
     * Restituisce il TilesetManager per configurazioni avanzate.
     */
    public TilesetManager getTilesetManager() {
        return tilesetManager;
    }
}

