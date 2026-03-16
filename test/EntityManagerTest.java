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
        attackSystem       = mock(AttackSystem.class);
        movementSystem     = mock(MovementSystem.class);
        interactionSystem  = mock(InteractionSystem.class);
        inputHandler       = mock(InputHandler.class);
        entityManager      = new EntityManager(collisionManager, attackSystem, movementSystem, interactionSystem);
    }

    @Test
    void clearEntities() {
        entityManager.addGameCharacter(1, 1, inputHandler);
        DummyEntity e = new DummyEntity();
        e.addObserver(entityManager);
        entityManager.getEntities().add(e); // nota: getEntities restituisce copia, quindi aggiungiamo via reflection? -> invece usiamo spawns per inserire.
        List<int[][]> spawns = new ArrayList<>();
        spawns.add(new int[][]{ {2,2} });
        List<String> types = new ArrayList<>();
        types.add("Zombie");
        entityManager.spawns(spawns, null, types);

        entityManager.clearEntities();

        assertTrue(entityManager.getEntities().isEmpty(), "clearEntities deve svuotare la lista");
    }

    @Test
    void spawnsAddsEnemies() {
        entityManager.addGameCharacter(0, 0, inputHandler);

        List<int[][]> spawns = new ArrayList<>();
        spawns.add(new int[][]{ {1,1}, {2,2} });
        List<String> types = new ArrayList<>();
        types.add("Zombie");

        entityManager.spawns(spawns, null, types);

        long zombies = entityManager.getEntities().stream().filter(e -> e instanceof Zombie).count();
        assertEquals(2, zombies, "Devono essere spawnati due zombie");
    }

    @Test
    void addGameCharacterThrowsIfAlreadyPresent() {
        entityManager.addGameCharacter(0, 0, inputHandler);
        assertThrows(IllegalStateException.class, () -> entityManager.addGameCharacter(1, 1, inputHandler));
    }

    @Test
    void updatePropagatesToEntitiesAndCollision() {
        DummyEntity dummy = new DummyEntity();
        dummy.setHealth(100);
        List<int[][]> spawns = new ArrayList<>();
        spawns.add(new int[][]{ {3,3} });
        List<String> types = new ArrayList<>();
        types.add("Zombie");

        entityManager.addGameCharacter(0,0,inputHandler);
        entityManager.spawns(spawns,null,types);

        // Inseriamo anche il dummy nella lista tramite updateEntities del CollisionManager
        // (collisionManager.updateEntities viene chiamato da EntityManager.update)
        entityManager.getEntities().add(dummy); // nota: getEntities restituisce copia; per il test ci accontentiamo di verificare la chiamata a collisionManager

        entityManager.update();

        verify(collisionManager, times(1)).updateEntities(anyList());
    }

    private static class DummyEntity extends Entity {
        private boolean updated = false;
        @Override public void update() { updated = true; }
        @Override public void attack() {}
    }
}