import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class CollisionManager {
    private final List<Entity> entities;
    private final List<WorldObject> worldObjects;
    private final Set<Long> solidTiles = new HashSet<>();
    private int mapWidth, mapHeight;

    CollisionManager(List<Entity> entities, int mapWidth, int mapHeight, List<WorldObject> worldObjects) {
        if (mapWidth < 0 || mapHeight < 0) throw new IllegalArgumentException("Map dimensions cannot be negative");
        this.entities     = entities     != null ? new ArrayList<>(entities)     : new ArrayList<>();
        this.worldObjects = worldObjects != null ? new ArrayList<>(worldObjects) : new ArrayList<>();
        this.mapWidth  = mapWidth;
        this.mapHeight = mapHeight;
    }

    public void updateWorldObjects(List<WorldObject> worldObjects) {
        this.worldObjects.clear();
        if (worldObjects != null) {this.worldObjects.addAll(worldObjects);
        for (WorldObject worldObject : worldObjects) {
            addSolidTile(worldObject.getX(), worldObject.getY());}
        }
    }

    public void setSolidTiles(List<int[]> tilePositions) {
        solidTiles.clear();
        if (tilePositions != null)
            for (int[] pos : tilePositions)
                if (pos != null && pos.length >= 2) solidTiles.add(encode(pos[0], pos[1]));
    }

    public void addSolidTile(int x, int y) { solidTiles.add(encode(x, y)); }

    public void updateMapDimensions(int width, int height) { mapWidth = width; mapHeight = height; }

    public boolean checkCollision(int x, int y) {
        if (isOutOfBounds(x, y) || solidTiles.contains(encode(x, y))) return true;
        for (Entity e : entities)
            if (!e.isDead() && e.getX() == x && e.getY() == y) return true;
        return false;
    }

    /** Controlla se la posizione pixel (px, py) di un proiettile colpisce un'entità
     *  entro tolerance pixel dal suo centro. Esclude l'entità caster. */
    public boolean checkEntityHit(float px, float py, float tolerance, Entity exclude) {
        final int TILE = 16;
        for (Entity e : entities) {
            if (e == exclude || e.isDead()) continue;
            float dx = px - (e.getX() * TILE + TILE / 2f);
            float dy = py - (e.getY() * TILE + TILE / 2f);
            if (dx * dx + dy * dy <= tolerance * tolerance) return true;
        }
        return false;
    }

    public void updateEntities(List<Entity> entities) {
        this.entities.clear();
        if (entities != null) this.entities.addAll(entities);
    }

    private long encode(int x, int y)           { return ((long) x << 32) | (y & 0xFFFFFFFFL); }
    private boolean isOutOfBounds(int x, int y) { return x < 0 || y < 0 || x >= mapWidth || y >= mapHeight; }
}
