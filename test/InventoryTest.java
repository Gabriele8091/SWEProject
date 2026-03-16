import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InventoryAndItemsTest {

    private GameCharacter player;
    private Inventory inventory;

    @BeforeEach
    void setUp() {
        // Arrange: Prepariamo un giocatore fittizio e il suo inventario prima di ogni test
        // Passiamo null ai sistemi per ora, dato che testiamo solo la logica dell'inventario
        player = new GameCharacter(0, 0, new InputHandler(), null, null, null, null);
        inventory = player.getInventory();
    }

    @Test
    void testAddItemAndCapacityLimit() {
        // Arrange
        Sword sword1 = new Sword();
        Sword sword2 = new Sword();
        HealthPotion potion1 = new HealthPotion();
        ManaPotion potion2 = new ManaPotion();
        Bow extraBow = new Bow(); // Il quinto elemento

        // Act
        inventory.addItem(sword1);
        inventory.addItem(sword2);
        inventory.addItem(potion1);
        inventory.addItem(potion2);
        inventory.addItem(extraBow); // Non dovrebbe entrare (MAX_SIZE = 4)

        // Assert
        assertTrue(inventory.isFull(), "L'inventario dovrebbe essere pieno dopo 4 oggetti");
        assertEquals(4, inventory.getItems().size(), "L'inventario non deve superare i 4 elementi");
        assertFalse(inventory.getItems().contains(extraBow), "Il quinto elemento non deve essere presente");
    }

    @Test
    void testEquipAndSwitchItem() {
        // Arrange
        Sword sword = new Sword();
        Bow bow = new Bow();
        inventory.addItem(sword);
        inventory.addItem(bow);

        // Assert iniziale (il primo aggiunto è equipaggiato di default)
        assertEquals(sword, inventory.getCurrentlyEquipped(), "La spada dovrebbe essere equipaggiata di default");

        // Act
        inventory.switchEquippedItem();

        // Assert dopo lo switch
        assertEquals(bow, inventory.getCurrentlyEquipped(), "Dopo lo switch, l'arco dovrebbe essere equipaggiato");
    }

    @Test
    void testHealthPotionUsageAndRemoval() {
        // Arrange
        HealthPotion potion = new HealthPotion();
        inventory.addItem(potion);

        // Danneggiamo il player per testare la cura (Max HP = 100)
        player.takeDamage(80);
        assertEquals(20, player.getHealth(), "La salute iniziale deve essere 20");

        // Act: Usiamo la pozione equipaggiata (cura di 50)
        inventory.useEquippedItem(player);

        // Assert
        assertEquals(70, player.getHealth(), "La salute deve essere 70 dopo aver usato la pozione");
        assertFalse(inventory.getItems().contains(potion), "La pozione deve essere rimossa dall'inventario dopo l'uso");
        assertNull(inventory.getCurrentlyEquipped(), "Non ci dovrebbero essere oggetti equipaggiati");
    }

    @Test
    void testBowAmmoConsumption() {
        // Arrange
        Bow bow = new Bow(); // Ammo di default = 20
        inventory.addItem(bow);
        int initialAmmo = bow.getAmmoCapacity();

        // Act
        inventory.useEquippedItem(player); // Usare l'arco consuma 1 freccia

        // Assert
        assertEquals(initialAmmo - 1, bow.getAmmoCapacity(), "Le munizioni devono diminuire di 1");
        assertTrue(inventory.getItems().contains(bow), "L'arco non deve sparire dall'inventario dopo l'uso");
    }
}