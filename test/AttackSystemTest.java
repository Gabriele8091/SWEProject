import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

class AttackSystemTest {

    private AttackSystem attackSystem;

    // Creiamo i "Mock" (oggetti finti controllati da noi)
    private EntityManager mockEntityManager;
    private ProjectileSystem mockProjectileSystem;
    private GameCharacter mockPlayer;
    private Inventory mockInventory;

    @BeforeEach
    void setUp() {
        // Inizializziamo i mock
        mockEntityManager = mock(EntityManager.class);
        mockProjectileSystem = mock(ProjectileSystem.class);
        mockPlayer = mock(GameCharacter.class);
        mockInventory = mock(Inventory.class);

        // Diciamo al finto player di restituire il nostro finto inventario
        when(mockPlayer.getInventory()).thenReturn(mockInventory);

        // Diciamo all'EntityManager di restituire il nostro finto player
        when(mockEntityManager.getGameCharacter()).thenReturn(mockPlayer);

        // Creiamo il sistema da testare passandogli i mock
        attackSystem = new AttackSystem(mockEntityManager, mockProjectileSystem);
    }

    @Test
    void testPlayerAttacksWithSpellSpawnsProjectile() {
        // Arrange: Creiamo una magia finta e un nemico finto
        Spell mockSpell = mock(Spell.class);
        AbstractEnemy mockEnemy = mock(AbstractEnemy.class);

        // Configuriamo le posizioni affinché il nemico sia vicino al player
        when(mockPlayer.getX()).thenReturn(5);
        when(mockPlayer.getY()).thenReturn(5);
        when(mockEnemy.getX()).thenReturn(5);
        when(mockEnemy.getY()).thenReturn(6);

        // L'EntityManager ci dirà che c'è un nemico nei paraggi
        when(mockEntityManager.getEntities()).thenReturn(Arrays.asList(mockEnemy));

        // Configuriamo l'arma e il player
        when(mockInventory.getCurrentlyEquipped()).thenReturn(mockSpell);
        when(mockSpell.getRange()).thenReturn(5);
        when(mockSpell.canCast(mockPlayer)).thenReturn(true);
        when(mockSpell.getDamage()).thenReturn(20);

        // Act: Facciamo attaccare il player
        attackSystem.attack(mockPlayer);

        // Assert: Verifichiamo che la magia abbia consumato mana
        verify(mockSpell, times(1)).consumeMana(mockPlayer);

        // Verifichiamo che il nemico abbia preso il danno dalla magia
        verify(mockEnemy, times(1)).takeDamage(20);

        // Verifichiamo che il sistema di proiettili sia stato chiamato per spawnare l'effetto!
        verify(mockProjectileSystem, times(1)).spawnProjectile(eq(mockSpell), eq(mockPlayer), anyFloat(), anyFloat());
    }

    @Test
    void testPlayerCannotCastSpellWithoutMana() {
        // Arrange
        Spell mockSpell = mock(Spell.class);
        when(mockInventory.getCurrentlyEquipped()).thenReturn(mockSpell);

        // IL PUNTO CHIAVE: canCast restituisce FALSE (es. mana insufficiente)
        when(mockSpell.canCast(mockPlayer)).thenReturn(false);
        when(mockSpell.getRange()).thenReturn(5);

        AbstractEnemy mockEnemy = mock(AbstractEnemy.class);
        when(mockEntityManager.getEntities()).thenReturn(Arrays.asList(mockEnemy));

        // Act
        attackSystem.attack(mockPlayer);

        // Assert: Assicuriamoci che NON sia stato inflitto danno e NON sia partito il proiettile
        verify(mockEnemy, never()).takeDamage(anyInt());
        verify(mockProjectileSystem, never()).spawnProjectile(any(), any(), anyFloat(), anyFloat());
    }
}