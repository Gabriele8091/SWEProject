import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EntityManagerTest {

    private CollisionManager collisionManager;
    private AttackSystem attackSystem;
    private MovementSystem movementSystem;
    private InteractionSystem interactionSystem;
    private EntityManager entityManager;
    private InputHandler inputHandler;

    @BeforeEach
    void setUp() {
        collisionManager   = mock(CollisionManager.class);
        inputHandler       = mock(InputHandler.class);
        interactionSystem  = new InteractionSystem(null);
        entityManager      = new EntityManager(collisionManager, interactionSystem);
        attackSystem       = new AttackSystem(entityManager);
        movementSystem     = new MovementSystem(collisionManager, entityManager);
    }

    @Test
    void clearEntities() {
        entityManager.addGameCharacter(1, 1, inputHandler, attackSystem, movementSystem);
        List<int[][]> spawns = new ArrayList<>();
        spawns.add(new int[][]{{2, 2}});
        List<String> types = new ArrayList<>();
        types.add("Zombie");
        entityManager.spawns(spawns, null, types, attackSystem, movementSystem);

        entityManager.clearEntities();

        assertTrue(entityManager.getEntities().isEmpty(), "clearEntities deve svuotare la lista");
    }

    @Test
    void spawnsAddsEnemies() {
        entityManager.addGameCharacter(0, 0, inputHandler, attackSystem, movementSystem);

        List<int[][]> spawns = new ArrayList<>();
        spawns.add(new int[][]{{1, 1}, {2, 2}});
        List<String> types = new ArrayList<>();
        types.add("Zombie");

        entityManager.spawns(spawns, null, types, attackSystem, movementSystem);

        long zombies = entityManager.getEntities().stream().filter(e -> e instanceof Zombie).count();
        assertEquals(2, zombies, "Devono essere spawnati due zombie");
    }

    @Test
    void addGameCharacterThrowsIfAlreadyPresent() {
        entityManager.addGameCharacter(0, 0, inputHandler, attackSystem, movementSystem);
        assertThrows(IllegalStateException.class,
                () -> entityManager.addGameCharacter(1, 1, inputHandler, attackSystem, movementSystem));
    }

    @Test
    void updatePropagatesToCollisionManager() {
        entityManager.addGameCharacter(0, 0, inputHandler, attackSystem, movementSystem);
        List<int[][]> spawns = new ArrayList<>();
        spawns.add(new int[][]{{3, 3}});
        List<String> types = new ArrayList<>();
        types.add("Zombie");
        entityManager.spawns(spawns, null, types, attackSystem, movementSystem);

        entityManager.update();

        verify(collisionManager, times(1)).updateEntities(anyList());
    }
}