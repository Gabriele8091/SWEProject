import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EntityTest {

    // 1. Creiamo una classe "Fantoccio" per testare la classe astratta
    private static class DummyEntity extends Entity {
        @Override
        public void attack() {
            // Metodo vuoto: ci serve solo per rendere concreta la classe
        }
    }

    private DummyEntity entity;

    @BeforeEach
    void setUp() {
        // Arrange: creiamo una nuova entità pulita prima di ogni test
        entity = new DummyEntity();
    }

    @Test
    void testHealthAndDamage() {
        // Arrange
        entity.setHealth(100);
        assertEquals(100, entity.getMaxHealth(), "La max health deve essere impostata correttamente");

        // Act - Danno normale
        entity.takeDamage(30);

        // Assert
        assertEquals(70, entity.getHealth(), "La salute deve scendere a 70 dopo 30 danni");
        assertFalse(entity.isDead(), "L'entità non deve essere morta");

        // Act - Danno letale
        entity.takeDamage(80); // Più danni della vita rimanente

        // Assert
        assertEquals(0, entity.getHealth(), "La salute non deve scendere sotto lo zero");
        assertTrue(entity.isDead(), "L'entità deve essere considerata morta se gli HP sono 0");
    }

    @Test
    void testTakeNegativeDamage() {
        // Arrange
        entity.setHealth(50);

        // Act
        entity.takeDamage(-20); // Danno negativo o cure errate

        // Assert
        assertEquals(50, entity.getHealth(), "I danni negativi devono essere ignorati");
    }

    @Test
    void testAttackCooldown() {
        // Un'entità appena creata dovrebbe poter attaccare (lastAttackTime è 0)
        assertTrue(entity.canAttack(), "Dovrebbe poter attaccare all'inizio");

        // Act: simuliamo un attacco registrando il tempo
        entity.registerAttack();

        // Assert: subito dopo un attacco, il cooldown (1000ms) impedisce di attaccare
        assertFalse(entity.canAttack(), "Non dovrebbe poter attaccare subito dopo aver attaccato");
    }

    @Test
    void testDirectionMemory() {
        // Act: muoviamo a sinistra
        entity.setDirX(-1);
        entity.setDirY(0);

        // Assert: controlliamo che si ricordi l'ultima direzione (utile per le animazioni)
        assertEquals(-1, entity.getLastDirX(), "Deve ricordare la direzione X");
        assertEquals(0, entity.getLastDirY(), "Y deve essere 0");
    }

    @Test
    void testObserverNotificationOnDeath() {
        // Questo è un test avanzato per il tuo pattern Observer!
        entity.setHealth(10);

        // Creiamo un observer fittizio (es. l'EntityManager) che cambia una variabile se notificato
        final boolean[] wasNotified = {false};
        Observer mockObserver = new Observer() {
            @Override
            public void update(Observable observable) {
                wasNotified[0] = true;
            }
        };

        entity.addObserver(mockObserver);

        // Act: Non muore ancora
        entity.takeDamage(5);
        assertFalse(wasNotified[0], "L'observer NON deve essere notificato se l'entità è ancora viva");

        // Act: Colpo letale
        entity.takeDamage(10);

        // Assert
        assertTrue(wasNotified[0], "L'observer DEVE essere notificato quando l'entità muore");
    }
}
