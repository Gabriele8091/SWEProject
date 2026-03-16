import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;

class MovementSystemTest {

    private CollisionManager collisionManager;
    private GameCharacter player;
    private MovementSystem movementSystem;
    private EntityManager mockEntityManager;
    private InputHandler mockInputHandler;

    @BeforeEach
    void setUp() {
        mockEntityManager = mock(EntityManager.class);
        mockInputHandler  = mock(InputHandler.class);

        // Prepariamo un CollisionManager pulito 10x10 e il MovementSystem con il mock dell'EntityManager
        collisionManager = new CollisionManager(new ArrayList<>(), 10, 10, new ArrayList<>());
        movementSystem   = new MovementSystem(collisionManager, mockEntityManager);

        // Creiamo il player e poi stubbiamo il getter sull'EntityManager
        player = new GameCharacter(5, 5, mockInputHandler, movementSystem, null, null, null);
        when(mockEntityManager.getGameCharacter()).thenReturn(player);
    }

    @Test
    void testSuccessfulMovement() {
        // Posizione iniziale (5,5)
        int initialX = player.getX();
        int initialY = player.getY();

        when(mockInputHandler.isUp()).thenReturn(true);
        when(mockInputHandler.isDown()).thenReturn(false);
        when(mockInputHandler.isLeft()).thenReturn(false);
        when(mockInputHandler.isRight()).thenReturn(false);



        player.update();

        // Assert: Il player dovrebbe essere in (6,5)
        assertEquals(initialY - 1, player.getY(), "Il player dovrebbe essersi mosso su");
        assertEquals(initialX, player.getX(), "La coordinata X non dovrebbe essere cambiata");
    }

    @Test
    void testCollisionWithWall() {
        // Arrange: Mettiamo un muro a destra del player (in 6,5)
        collisionManager.addSolidTile(6, 5);

        when(mockInputHandler.isUp()).thenReturn(false);
        when(mockInputHandler.isDown()).thenReturn(false);
        when(mockInputHandler.isLeft()).thenReturn(false);
        when(mockInputHandler.isRight()).thenReturn(true);

        // Act
        player.update();

        // Assert: Il player deve essere rimasto in (5,5) causa collisione
        assertEquals(5, player.getX(), "Il player non dovrebbe muoversi se c'è un muro");
    }

    @Test
    void testCollisionWithOtherEntity() {
        // Arrange: Creiamo un'altra entità in (5,6) e aggiorniamo il manager
        Entity npc = new Entity() {
            @Override
            public void update() {
            }

            @Override
            public void attack() {

            }
        };
        npc.setX(5);
        npc.setY(6);
        npc.setHealth(100); // deve risultare vivo per essere considerato in collisione

        ArrayList<Entity> entities = new ArrayList<>();
        entities.add(player);
        entities.add(npc);
        collisionManager.updateEntities(entities);


        when(mockInputHandler.isUp()).thenReturn(false);
        when(mockInputHandler.isDown()).thenReturn(true);
        when(mockInputHandler.isLeft()).thenReturn(false);
        when(mockInputHandler.isRight()).thenReturn(false);
        player.update();

        // Assert
        assertEquals(5, player.getY(), "Il player deve fermarsi davanti a un'altra entità");
    }

    @Test
    void testBoundaryCollision() {
        // Arrange: Portiamo il player al limite della mappa (0,0)
        player = new GameCharacter(0, 0, mock(InputHandler.class),
                movementSystem, null, null, null);

        when(mockInputHandler.isUp()).thenReturn(false);
        when(mockInputHandler.isDown()).thenReturn(false);
        when(mockInputHandler.isLeft()).thenReturn(true);
        when(mockInputHandler.isRight()).thenReturn(false);

        player.update();

        // Assert
        assertEquals(0, player.getX(), "Il player non deve uscire dai bordi della mappa");
    }
}
