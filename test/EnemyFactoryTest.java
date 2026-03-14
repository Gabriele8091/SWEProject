import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnemyFactoryTest {

    @Test
    void createKnownEnemies() {
        AttackSystem as = mock(AttackSystem.class);
        MovementSystem ms = mock(MovementSystem.class);

        Entity z = (Entity) EnemyFactory.createEnemy("Zombie", 1, 2, as, ms);
        Entity b = (Entity) EnemyFactory.createEnemy("Bat", 3, 4, as, ms);
        Entity s = (Entity) EnemyFactory.createEnemy("Skeleton", 5, 6, as, ms);
        Entity k = (Entity) EnemyFactory.createEnemy("Knight", 7, 8, as, ms);
        Entity boss = (Entity) EnemyFactory.createEnemy("Boss", 9, 10, as, ms);

        assertAll(
                () -> assertTrue(z instanceof Zombie),
                () -> assertTrue(b instanceof Bat),
                () -> assertTrue(s instanceof Skeleton),
                () -> assertTrue(k instanceof Knight),
                () -> assertTrue(boss instanceof Boss),
                () -> assertEquals(1, z.getX()),
                () -> assertEquals(2, z.getY()),
                () -> assertEquals(9, boss.getX()),
                () -> assertEquals(10, boss.getY())
        );
    }

    @Test
    void createUnknownEnemyThrows() {
        AttackSystem as = mock(AttackSystem.class);
        MovementSystem ms = mock(MovementSystem.class);
        assertThrows(IllegalArgumentException.class, () -> EnemyFactory.createEnemy("Unknown", 0, 0, as, ms));
    }
}