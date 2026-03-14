import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;

class CollisionManagerTest {

    private CollisionManager collisionManager;
    private Entity dummyEntity;

    @BeforeEach
    void setUp() {
        // Creiamo una mappa vuota 10x10
        collisionManager = new CollisionManager(new ArrayList<>(), 10, 10, new ArrayList<>());

        // Creiamo un'entità fittizia per i test (posizionata a x=2, y=2)
        dummyEntity = new Entity() {
            @Override public void update() {}

            @Override
            public void attack() {
            }
        };
        dummyEntity.setX(2);
        dummyEntity.setY(2);
        dummyEntity.setHealth(100); // non deve risultare morta nei test di hit
    }

    @Test
    void testMapBoundaries() {
        // Assert: La mappa è 10x10, quindi da 0 a 9.
        assertTrue(collisionManager.checkCollision(-1, 5), "Dovrebbe collidere fuori a sinistra");
        assertTrue(collisionManager.checkCollision(10, 5), "Dovrebbe collidere fuori a destra");
        assertTrue(collisionManager.checkCollision(5, -1), "Dovrebbe collidere fuori in alto");
        assertTrue(collisionManager.checkCollision(5, 10), "Dovrebbe collidere fuori in basso");

        assertFalse(collisionManager.checkCollision(5, 5), "Il centro della mappa dovrebbe essere libero");
    }

    @Test
    void testSolidTiles() {
        // Arrange: Aggiungiamo un muro in (3,3)
        collisionManager.addSolidTile(3, 3);

        // Assert
        assertTrue(collisionManager.checkCollision(3, 3), "Dovrebbe rilevare il muro in 3,3");
        assertFalse(collisionManager.checkCollision(3, 4), "La cella adiacente dovrebbe essere libera");
    }

    @Test
    void testProjectileHitDetection() {
        // Arrange: Inseriamo la nostra entità nella lista del manager
        ArrayList<Entity> entities = new ArrayList<>();
        entities.add(dummyEntity);
        collisionManager.updateEntities(entities);

        // Simuliamo la posizione dell'entità in pixel (assumendo TILE_SIZE = 16)

        // Act & Assert
        // 1. Proiettile lanciato esattamente addosso
        boolean hit = collisionManager.checkEntityHit(40f, 40f, 16f, null);
        assertTrue(hit, "Il proiettile dovrebbe colpire l'entità");

        // 2. Proiettile lanciato lontano (x=100, y=100)
        boolean miss = collisionManager.checkEntityHit(100f, 100f, 16f, null);
        assertFalse(miss, "Il proiettile non dovrebbe colpire se è lontano");
    }
}