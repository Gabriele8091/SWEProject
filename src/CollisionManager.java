import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manages collision detection for entities and map boundaries.
 */
final class CollisionManager {
    private final List<Entity> entities;
    private int mapWidth;
    private int mapHeight;
    private final List<WorldObject> worldObjects;
    private final Set<Long> solidTiles; // Set di posizioni solide (encoded come long)

    /**
     * Creates a new CollisionManager.
     * @param entities List of entities to check for collisions
     * @param mapWidth Width of the map
     * @param mapHeight Height of the map
     * @param worldObjects List of world objects
     * @throws IllegalArgumentException if mapWidth or mapHeight is negative
     */
    CollisionManager(final List<Entity> entities, final int mapWidth, final int mapHeight, final List<WorldObject> worldObjects) {
        if (mapWidth < 0 || mapHeight < 0) {
            throw new IllegalArgumentException("Map dimensions cannot be negative");
        }

        // Defensive copy to prevent external modification
        this.entities = entities != null ? new ArrayList<>(entities) : new ArrayList<>();
        this.worldObjects = worldObjects != null ? new ArrayList<>(worldObjects) : new ArrayList<>();
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        this.solidTiles = new HashSet<>();
    }

    /**
     * Updates the list of world objects.
     * @param worldObjects New list of world objects
     */
    public void updateWorldObjects(final List<WorldObject> worldObjects) {
        this.worldObjects.clear();
        if (worldObjects != null) {
            this.worldObjects.addAll(worldObjects);
        }
    }

    /**
     * Sets the solid tiles from a Tiled collision layer.
     * @param tilePositions List of [x, y] coordinates in tiles where there are solid tiles
     */
    public void setSolidTiles(final List<int[]> tilePositions) {
        solidTiles.clear();
        if (tilePositions != null) {
            for (int[] pos : tilePositions) {
                if (pos != null && pos.length >= 2) {
                    solidTiles.add(encodePosition(pos[0], pos[1]));
                }
            }
        }
        System.out.println("[COLLISION] Caricate " + solidTiles.size() + " posizioni solide");
    }

    /**
     * Updates the map dimensions (used when changing maps).
     */
    public void updateMapDimensions(int width, int height) {
        this.mapWidth = width;
        this.mapHeight = height;
    }

    /**
     * Encodes x,y position into a single long for fast HashSet lookup.
     */
    private long encodePosition(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    /**
     * Checks if there's a solid tile at the given position.
     */
    private boolean checkSolidTileCollision(final int x, final int y) {
        return solidTiles.contains(encodePosition(x, y));
    }

    /**
     * Checks if the given position has a collision.
     * @param x X coordinate to check
     * @param y Y coordinate to check
     * @return true if there's a collision (entity or boundary), false otherwise
     */
    public boolean checkCollision(final int x, final int y) {
        // Check map boundary collisions first (fastest)
        if (isOutOfBounds(x, y)) {
            return true;
        }

        // Check solid tile collisions (from Tiled layer 2)
        if (checkSolidTileCollision(x, y)) {
            return true;
        }

        // Check entity collisions
        for (final Entity entity : entities) {
            System.out.println("posizione entità: " + entity.getClass().getSimpleName() + " pos(" + entity.getX() + "," + entity.getY() + ")");
            if (checkEntityCollision(entity, x, y)) {
                return true;
            }
        }

        // WorldObjects (chests, doors, stairs) are NOT collidable - only interactable
        return false;
    }


    /**
     * Checks if the given entity is at the specified position.
     * @param entity Entity to check
     * @param x X coordinate
     * @param y Y coordinate
     * @return true if entity is at (x, y), false otherwise
     */
    private boolean checkEntityCollision(final Entity entity, final int x, final int y) {
        return entity.getX() == x && entity.getY() == y;
    }

    /**
     * Checks if the given position is outside map boundaries.
     * @param x X coordinate
     * @param y Y coordinate
     * @return true if position is out of bounds, false otherwise
     */
    private boolean isOutOfBounds(final int x, final int y) {
        return x < 0 || y < 0 || x >= mapWidth || y >= mapHeight;
    }

    /**
     * Updates the entity list (for dynamic entity management).
     * @param entities New list of entities
     */
    public void updateEntities(final List<Entity> entities) {
        this.entities.clear();
        if (entities != null) {
            this.entities.addAll(entities);
        }
    }

    public int getMapWidth() {
        return mapWidth;
    }

    public int getMapHeight() {
        return mapHeight;
    }
}

