import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

class InteractionSystemTest {

    private InteractionSystem interactionSystem;
    private worldObjectManager mockWorldObjectManager;
    private GameCharacter mockPlayer;
    private Inventory mockInventory;

    @BeforeEach
    void setUp() {
        mockWorldObjectManager = mock(worldObjectManager.class);
        mockPlayer = mock(GameCharacter.class);
        mockInventory = mock(Inventory.class);

        // Colleghiamo il finto inventario al finto player
        when(mockPlayer.getInventory()).thenReturn(mockInventory);

        interactionSystem = new InteractionSystem(mockWorldObjectManager);
    }

    @Test
    void testSuccessfulInteraction() {
        // ARRANGE: Creiamo un forziere in posizione (2,2)
        Chest mockChest = mock(Chest.class);
        when(mockChest.getX()).thenReturn(2);
        when(mockChest.getY()).thenReturn(2);

        // Posizioniamo il player vicino (2,1) -> distanza = 1
        when(mockPlayer.getX()).thenReturn(2);
        when(mockPlayer.getY()).thenReturn(1);

        // Mockiamo la lista di oggetti nel mondo
        List<WorldObject> objects = new ArrayList<>();
        objects.add(mockChest);
        when(mockWorldObjectManager.getWorldObjects()).thenReturn(objects);

        // L'inventario NON è pieno
        when(mockInventory.isFull()).thenReturn(false);

        // ACT
        interactionSystem.interactWithWorldObject(mockPlayer);

        // ASSERT: Verifichiamo che il metodo interact sia stato chiamato
        verify(mockChest, times(1)).interact(mockPlayer);
    }

    @Test
    void testInteractionFailedDueToDistance() {
        // ARRANGE: Oggetto in (10,10)
        Chest mockChest = mock(Chest.class);
        when(mockChest.getX()).thenReturn(10);
        when(mockChest.getY()).thenReturn(10);

        // Player lontano in (2,2)
        when(mockPlayer.getX()).thenReturn(2);
        when(mockPlayer.getY()).thenReturn(2);

        List<WorldObject> objects = new ArrayList<>();
        objects.add(mockChest);
        when(mockWorldObjectManager.getWorldObjects()).thenReturn(objects);

        // ACT
        interactionSystem.interactWithWorldObject(mockPlayer);

        // ASSERT: interact NON deve essere chiamato (range massimo 1.5)
        verify(mockChest, never()).interact(any());
    }

    @Test
    void testInteractionFailedBecauseInventoryFull() {
        // ARRANGE: Vicini, ma inventario pieno
        Chest mockChest = mock(Chest.class);
        when(mockChest.getX()).thenReturn(2);
        when(mockChest.getY()).thenReturn(2);
        when(mockPlayer.getX()).thenReturn(2);
        when(mockPlayer.getY()).thenReturn(1);

        List<WorldObject> objects = new ArrayList<>();
        objects.add(mockChest);
        when(mockWorldObjectManager.getWorldObjects()).thenReturn(objects);

        // L'inventario è PIENO
        when(mockInventory.isFull()).thenReturn(true);

        // ACT
        interactionSystem.interactWithWorldObject(mockPlayer);

        // ASSERT: Il forziere non deve aprirsi se il player non può raccogliere nulla
        verify(mockChest, never()).interact(any());
    }

    @Test
    void testIgnoreNonInteractiveObjects() {
        // ARRANGE: Creiamo un oggetto generico che NON implementa Interactive
        WorldObject genericObj = new WorldObject() {};
        genericObj.setPosition(2, 2);
        when(mockPlayer.getX()).thenReturn(2);
        when(mockPlayer.getY()).thenReturn(2);

        List<WorldObject> objects = new ArrayList<>();
        objects.add(genericObj);
        when(mockWorldObjectManager.getWorldObjects()).thenReturn(objects);

        // ACT & ASSERT: Non deve crashare e non deve succedere nulla
        assertDoesNotThrow(() -> interactionSystem.interactWithWorldObject(mockPlayer));
    }
}