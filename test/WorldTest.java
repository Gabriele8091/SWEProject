import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;

class WorldSystemTest {

    private World world;
    private EntityManager mockEntityManager;
    private CollisionManager mockCollisionManager;
    private worldObjectManager mockObjManager;
    private GameCharacter mockPlayer;
    private List<Map> fakeMaps;
    private AttackSystem attackSystem;
    private MovementSystem movementSystem;

    @BeforeEach
    void setUp() {
        mockEntityManager    = mock(EntityManager.class);
        mockCollisionManager = mock(CollisionManager.class);
        mockObjManager       = mock(worldObjectManager.class);
        mockPlayer           = mock(GameCharacter.class);
        when(mockObjManager.getWorldObjects()).thenReturn(new ArrayList<>());

        attackSystem   = new AttackSystem(mockEntityManager);
        movementSystem = new MovementSystem(mockCollisionManager, mockEntityManager);

        fakeMaps = new ArrayList<>();
        Map map1 = mock(Map.class);
        Map map2 = mock(Map.class);

        when(map1.getEnemySpawns()).thenReturn(new ArrayList<>());
        when(map1.getEnemies()).thenReturn(new ArrayList<>());
        when(map1.getEnemyTypes()).thenReturn(new ArrayList<>());
        when(map1.getWorldObjects()).thenReturn(new ArrayList<>());
        when(map1.getSolidTilePositions()).thenReturn(new ArrayList<>());
        when(map1.getTriggerZones()).thenReturn(new ArrayList<>());
        when(map1.getGameCharacterStartPosition()).thenReturn(new int[]{0, 0});
        when(map1.getWidth()).thenReturn(10);
        when(map1.getHeight()).thenReturn(10);

        when(map2.getEnemySpawns()).thenReturn(new ArrayList<>());
        when(map2.getEnemies()).thenReturn(new ArrayList<>());
        when(map2.getEnemyTypes()).thenReturn(new ArrayList<>());
        when(map2.getWorldObjects()).thenReturn(new ArrayList<>());
        when(map2.getSolidTilePositions()).thenReturn(new ArrayList<>());
        when(map2.getTriggerZones()).thenReturn(new ArrayList<>());
        when(map2.getGameCharacterStartPosition()).thenReturn(new int[]{0, 0});
        when(map2.getWidth()).thenReturn(10);
        when(map2.getHeight()).thenReturn(10);

        fakeMaps.add(map1);
        fakeMaps.add(map2);

        when(mockEntityManager.getGameCharacter()).thenReturn(mockPlayer);
        List<Entity> entities = new ArrayList<>();
        entities.add(mockPlayer);
        when(mockEntityManager.getEntities()).thenReturn(entities);

        world = new World(fakeMaps, mockCollisionManager, mockEntityManager, mock(InputHandler.class), attackSystem, mockObjManager, movementSystem);
        world.registerMap("Map1", map1);
        world.registerMap("Map2", map2);
    }

    @Test
    void testTriggerZoneDetection() {
        TriggerZone zone = new TriggerZone(10, 10, "Map2");
        when(mockPlayer.getX()).thenReturn(10);
        when(mockPlayer.getY()).thenReturn(10);
        assertTrue(zone.isPlayerInZone(mockPlayer), "Il player dovrebbe essere rilevato nella zona");
    }

    @Test
    void testWorldPreparesMapSwitchOnNotification() {
        TriggerZone zone = new TriggerZone(5, 5, "Map2");
        world.update(zone);
        world.update();
        assertEquals("Map2", world.getCurrentMap() == null ? null : world.getCurrentMap() == fakeMaps.get(1) ? "Map2" : "Map1",
                "Dopo la notifica deve essere selezionata la mappa target o la successiva");
    }

    @Test
    void testMapSwitchOnlyWhenEnemiesAreDead() {
        List<Entity> entitiesWithEnemy = new ArrayList<>();
        entitiesWithEnemy.add(mockPlayer);
        entitiesWithEnemy.add(mock(AbstractEnemy.class));
        when(mockEntityManager.getEntities()).thenReturn(entitiesWithEnemy);

        TriggerZone zone = new TriggerZone(5, 5, "Map2");
        world.update(zone);
        world.update();

        assertSame(fakeMaps.get(0), world.getCurrentMap(),
                "Il cambio mappa non deve avvenire se ci sono nemici vivi");
    }

    @Test
    void testChestInteractionAddsItemToInventory() {
        Item mockItem = mock(Item.class);
        Chest chest = new Chest(mockItem);
        Inventory mockInventory = mock(Inventory.class);
        when(mockPlayer.getInventory()).thenReturn(mockInventory);

        chest.interact(mockPlayer);

        verify(mockItem, times(1)).interact(mockPlayer);
        assertNull(chest.getItem(), "Il chest dovrebbe essere vuoto dopo l'interazione");
    }
}