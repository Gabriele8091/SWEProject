# Architettura: Domain Model vs Business Logic

## 📐 Diagramma dell'Architettura

```
┌────────────────────────────────────────────────────────────────────────┐
│                      GAME APPLICATION LAYER                            │
├────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  ┌──────────────────────────────────────┐                              │
│  │   PRESENTATION LAYER                 │                              │
│  │  ┌────────────────┐                  │                              │
│  │  │  GamePanel     │ (Rendering)      │                              │
│  │  │  InputHandler  │ (Input)          │                              │
│  │  │  GameLoop      │ (Orchestration)  │                              │
│  │  └────────────────┘                  │                              │
│  └──────────────────────────────────────┘                              │
│           ↓                                                              │
│  ┌────────────────────────────────────────────────────────────────┐    │
│  │         BUSINESS LOGIC / APPLICATION LAYER                    │    │
│  │                                                                │    │
│  │  ┌──────────────────────────────────────────────────────────┐ │    │
│  │  │  World              (gestione mappe e stato globale)      │ │    │
│  │  │  ├─ registerMap()                                         │ │    │
│  │  │  ├─ switchMap()                                           │ │    │
│  │  │  └─ update()                                              │ │    │
│  │  └──────────────────────────────────────────────────────────┘ │    │
│  │                                                                │    │
│  │  ┌──────────────────────────────────────────────────────────┐ │    │
│  │  │  EntityManager      (gestione entità e sistemi)          │ │    │
│  │  │  ├─ createEnemy()                                         │ │    │
│  │  │  ├─ removeEntity()                                        │ │    │
│  │  │  └─ getEntities()                                         │ │    │
│  │  └──────────────────────────────────────────────────────────┘ │    │
│  │                                                                │    │
│  │  ┌──────────────────────────────────────────────────────────┐ │    │
│  │  │  GAME SYSTEMS (Core Logic)                               │ │    │
│  │  │  ┌────────────────┐  ┌────────────────┐  ┌────────────┐ │ │    │
│  │  │  │ AttackSystem   │  │ MovementSystem │  │ Collision  │ │ │    │
│  │  │  │ ├─attack()     │  │ ├─moveEntity() │  │ Manager    │ │ │    │
│  │  │  │ └─takeDamage() │  │ └─canMove()    │  │ ├─check()  │ │ │    │
│  │  │  └────────────────┘  └────────────────┘  │ └─resolve()│ │ │    │
│  │  │                                           └────────────┘ │ │    │
│  │  │  ┌─────────────────────────────────────────────────────┐ │ │    │
│  │  │  │ InteractionSystem  │ TiledMapRenderer                │ │ │    │
│  │  │  │ ├─interact()       │ ├─loadMap()                    │ │ │    │
│  │  │  │ └─openChest()      │ └─render()                     │ │ │    │
│  │  │  └─────────────────────────────────────────────────────┘ │ │    │
│  │  └──────────────────────────────────────────────────────────┘ │    │
│  └────────────────────────────────────────────────────────────────┘    │
│           ↓                                                              │
│  ┌────────────────────────────────────────────────────────────────┐    │
│  │         DOMAIN MODEL / DATA LAYER                             │    │
│  │                                                                │    │
│  │  ┌──────────────────────────────────────────────────────────┐ │    │
│  │  │  ENTITY HIERARCHY                                         │ │    │
│  │  │  ┌─────────────────────────────────────────────────────┐ │ │    │
│  │  │  │ abstract Entity (Observable)                        │ │ │    │
│  │  │  │ - x, y : int                                        │ │ │    │
│  │  │  │ - health, maxHealth : int                           │ │ │    │
│  │  │  │ - speed, mana : int                                 │ │ │    │
│  │  │  │ - isStunned : boolean                               │ │ │    │
│  │  │  │ - dirX, dirY : int                                  │ │ │    │
│  │  │  │ + getX(), setX()                                    │ │ │    │
│  │  │  │ + getHealth(), takeDamage()                         │ │ │    │
│  │  │  │ + update()                                          │ │ │    │
│  │  │  └─────────────────────────────────────────────────────┘ │ │    │
│  │  │            ↓                                              │ │    │
│  │  │  ┌──────────────────────┬──────────────────────┐         │ │    │
│  │  │  │   GameCharacter      │   AbstractEnemy      │         │ │    │
│  │  │  │   (il Player)        │   (Base Nemici)      │         │ │    │
│  │  │  │ - inventory          │ - ai : AIBehavior    │         │ │    │
│  │  │  │ - equipmentSlot      │ - aggressiveness     │         │ │    │
│  │  │  │ + getInventory()     │ + behave()           │         │ │    │
│  │  │  └──────────────────────┴──────────────────────┘         │ │    │
│  │  │            ↓                                              │ │    │
│  │  │  ┌──────────┬──────────┬──────────┐                      │ │    │
│  │  │  │   Bat   │  Zombie  │  Knight  │                      │ │    │
│  │  │  │(Nemici specifici con behavior diversi)               │ │    │
│  │  │  └──────────┴──────────┴──────────┘                      │ │    │
│  │  └──────────────────────────────────────────────────────────┘ │    │
│  │                                                                │    │
│  │  ┌──────────────────────────────────────────────────────────┐ │    │
│  │  │  WORLD OBJECTS HIERARCHY                                 │ │    │
│  │  │  ┌─────────────────────────────────────────────────────┐ │ │    │
│  │  │  │ abstract WorldObject                                │ │ │    │
│  │  │  │ - x, y : int                                        │ │ │    │
│  │  │  │ + getX(), setY(), setPosition()                     │ │ │    │
│  │  │  └─────────────────────────────────────────────────────┘ │ │    │
│  │  │            ↓                                              │ │    │
│  │  │  ┌──────────┬────────┬───────┬──────────┬────────────┐   │ │    │
│  │  │  │  Chest   │  Door  │Stairs │Decoration│TriggerZone│   │ │    │
│  │  │  │(item)    │(target)│(map)  │(visual)  │(transition)   │ │    │
│  │  │  └──────────┴────────┴───────┴──────────┴────────────┘   │ │    │
│  │  └──────────────────────────────────────────────────────────┘ │    │
│  │                                                                │    │
│  │  ┌──────────────────────────────────────────────────────────┐ │    │
│  │  │  ITEM SYSTEM HIERARCHY                                   │ │    │
│  │  │  ┌─────────────────────────────────────────────────────┐ │ │    │
│  │  │  │ abstract Item (Interactive)                         │ │ │    │
│  │  │  │ + use(player) : boolean                             │ │ │    │
│  │  │  │ + interact(player)                                  │ │ │    │
│  │  │  └─────────────────────────────────────────────────────┘ │ │    │
│  │  │            ↓                                              │ │    │
│  │  │  ┌──────────┬──────────┬────────┐                        │ │    │
│  │  │  │ Potion   │ Spell    │ Weapon │                        │ │    │
│  │  │  │(Health,  │(Fireball,│(Sword, │                        │ │    │
│  │  │  │ Mana)    │ Storm)   │ Bow)   │                        │ │    │
│  │  │  └──────────┴──────────┴────────┘                        │ │    │
│  │  └──────────────────────────────────────────────────────────┘ │    │
│  │                                                                │    │
│  │  ┌──────────────────────────────────────────────────────────┐ │    │
│  │  │  MAP & RESOURCES                                         │ │    │
│  │  │  ┌────────────────┐  ┌──────────────────────────────┐   │ │    │
│  │  │  │ Map            │  │ TiledGameIntegration         │   │ │    │
│  │  │  │ - width, height│  │ (carica .tmj files)          │   │ │    │
│  │  │  │ - tileData     │  │ - mapWidth, mapHeight        │   │ │    │
│  │  │  │ - enemies[]    │  │ - tilesets, layers           │   │ │    │
│  │  │  └────────────────┘  └──────────────────────────────┘   │ │    │
│  │  └──────────────────────────────────────────────────────────┘ │    │
│  │                                                                │    │
│  │  ┌──────────────────────────────────────────────────────────┐ │    │
│  │  │  PLAYER INVENTORY                                         │ │    │
│  │  │  ┌─────────────────────────────────────────────────────┐ │ │    │
│  │  │  │ class Inventory                                     │ │ │    │
│  │  │  │ - items : List<Item>                               │ │ │    │
│  │  │  │ - currentlyEquipped : Item                          │ │ │    │
│  │  │  │ + addItem(item)                                     │ │ │    │
│  │  │  │ + removeItem(item)                                  │ │ │    │
│  │  │  │ + equip(item)                                       │ │ │    │
│  │  │  └─────────────────────────────────────────────────────┘ │ │    │
│  │  └──────────────────────────────────────────────────────────┘ │    │
│  └────────────────────────────────────────────────────────────────┘    │
│                                                                          │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 🎯 Separazione Domain Model vs Business Logic

### **DOMAIN MODEL** (Che cosa il sistema rappresenta)

Il Domain Model contiene le **classi che rappresentano il dominio del gioco**:

#### **Entity Hierarchy**
```
Entity (astratta, Observable)
├─ GameCharacter
│  └─ inventory: Inventory
│  └─ equipmentSlot: Item
│
└─ AbstractEnemy (astratta)
   ├─ Bat
   ├─ Zombie
   └─ Knight
```

**Proprietà comuni Entity:**
- Posizione: `x, y`
- Salute: `health, maxHealth`
- Movimento: `speed, dirX, dirY`
- Magia: `mana`
- Combattimento: `range, attackPower`
- Stato: `isStunned, stunDuration`

**Responsabilità Entity:**
- Mantiene lo stato del personaggio
- Implementa `update()` per logica di movimento base (attende movementSystem)
- Notifica observer su cambiamenti

---

#### **World Objects**
```
WorldObject (astratta)
├─ Chest         (contiene Item)
├─ Door          (target mappa)
├─ Stairs        (transizione mappa)
├─ Decoration    (visuale)
└─ TriggerZone   (transizione automatica)
```

**Responsabilità:**
- Rappresentano oggetti statici/semi-statici nel mondo
- Contengono dati (Item nel Chest, target nel Door)
- Implementano `Interactive` per interazioni

---

#### **Item System**
```
Item (astratta, Interactive)
├─ SpecialItem
├─ Potion (astratta)
│  ├─ HealthPotion
│  └─ ManaPotion
├─ Spell (astratta)
│  ├─ Fireball
│  └─ StormStrike
└─ Weapon (astratta)
   ├─ Sword
   └─ Bow
```

**Responsabilità:**
- Rappresentano oggetti equipaggiabili
- Contengono dati (damage, manaCost, restoreAmount)
- Metodi `use()` e `interact()` principalmente dichiarativi

---

#### **Map & Resources**
```
Map
- width, height
- tileData
- enemies[]

TiledGameIntegration
- mapWidth, mapHeight
- layers
- tilesets
- solids[]

Inventory
- items: List<Item>
- currentlyEquipped: Item
```

---

### **BUSINESS LOGIC** (Come il sistema funziona)

La Business Logic contiene **le classi che coordinano le operazioni e i processi**:

#### **Main Game Orchestration**
```
GameLoop (implements Runnable)
├─ update()     → aggiorna la logica
├─ render()     → renderizza
└─ run()        → loop a 60 FPS

World (implements updatable, Observer)
├─ switchMap()           → transizioni fra mappe
├─ registerMap()         → registra nuove mappe
├─ initializeCurrentMap()→ setup mappa
└─ update()              → coordina aggiornamenti entità
```

**Responsabilità:**
- Orchestrano il flusso del gioco
- Gestiscono transizioni di stato globale
- Coordinano i sistemi

---

#### **Game Systems (Core Logic)**

```
AttackSystem
├─ attack(attacker)         → esegue attacco
├─ attackFromPlayer()       → logica attacco player
├─ attackFromEnemy()        → logica attacco nemico
└─ calculateDistance()      → calcoli geometrici

MovementSystem
├─ moveEntity()             → muove entità
├─ canMove()                → verifica collisioni
└─ resolveBlockage()        → gestisce ostruzioni

CollisionManager
├─ checkCollision()         → rileva collisioni
├─ checkSolidTileCollision()→ collisioni terreno
└─ encodePosition()         → ottimizzazione lookup

InteractionSystem
├─ interact()               → gestisce interazioni
├─ openChest()              → apre bauli
└─ triggerDoor()            → attiva porte
```

**Responsabilità:**
- Implementano le **regole del gioco**
- Coordinano il comportamento fra entità
- Eseguono calcoli e verifiche

---

#### **Input & Rendering**
```
InputHandler (KeyListener)
├─ update()              → elabora tastiera
├─ isUp(), isDown(), ... → stato movimento
└─ isAttack(), isUse()   → stato azioni

GamePanel (extends JPanel)
├─ loadSprites()         → carica risorse
├─ paintComponent()      → renderizza frame
├─ drawEntity()          → disegna sprite
└─ drawMap()             → disegna tilemap

TiledMapRenderer
├─ loadMap()             → carica mappa TMJ
├─ render()              → renderizza layer
└─ getTileAt()           → query tile
```

**Responsabilità:**
- Convertono input utente in comandi
- Renderizzano l'output visivo
- Caricano risorse grafiche

---

## 📊 Flusso Dati

```
PRESENTATION LAYER
    ↓
[InputHandler] cattura tastiera
    ↓
[GameLoop.run()] ogni frame
    ↓
BUSINESS LOGIC LAYER
    ↓
[World.update()]
    ├─→ [EntityManager] controlla entità
    │   ├─→ [MovementSystem] muove entità
    │   │   └─→ [CollisionManager] verifica collisioni
    │   ├─→ [AttackSystem] esegue attacchi
    │   └─→ [InteractionSystem] gestisce interazioni
    │
    └─→ Legge input da [InputHandler]
        └─→ Aggiorna stato [DOMAIN MODEL]
    ↓
DOMAIN MODEL LAYER
    ↓
[Entity, WorldObject, Item] aggiornati
    ↓
[GamePanel.repaint()]
    ├─→ Legge state da DOMAIN MODEL
    ├─→ [TiledMapRenderer] disegna mappa
    └─→ Disegna sprite da state
    ↓
DISPLAY
```

---

## 🔄 Dipendenze

```
PRESENTATION → BUSINESS LOGIC → DOMAIN MODEL
   (GUI)         (Regole)        (Stato)

GamePanel ──→ World ──→ Entity
InputHandler ──→ World ──→ GameCharacter
GameLoop ──→ World ──→ Map, Inventory
             ↓
        AttackSystem ──→ AbstractEnemy
        MovementSystem ──→ Entity
        CollisionManager ──→ Entity, WorldObject
```

---

## ✅ Principi di Design

| Aspetto | Domain Model | Business Logic |
|---------|--------------|----------------|
| **Responsabilità** | Rappresentare stato | Coordinare cambiamenti |
| **Cambiamenti** | Rari (struttura gioco) | Frequenti (logica) |
| **Dependencies** | Nessuna (indipendenti) | Dipendono da Domain |
| **Testabilità** | Mock facilmente | Richiedono istanze Entity |
| **Riuso** | Potenziale altro progetto | Specifico di questo gioco |

---

## 💡 Esempi di Separazione

### Esempio 1: Attacco

**DOMAIN (Che cosa):**
```java
abstract class Entity {
    int health;
    int attackPower;
    
    public void takeDamage(int damage) {
        health -= damage;
    }
}
```

**BUSINESS LOGIC (Come & Quando):**
```java
class AttackSystem {
    void attack(Entity attacker) {
        for (Entity target : inRange) {
            int damage = attacker.getAttackPower();
            target.takeDamage(damage);  // Delega al domain
        }
    }
}
```

---

### Esempio 2: Movimento

**DOMAIN (Che cosa):**
```java
abstract class Entity {
    int x, y;
    
    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
}
```

**BUSINESS LOGIC (Come & Quando):**
```java
class MovementSystem {
    void moveEntity(Entity entity, int newX, int newY) {
        if (!collisionManager.checkCollision(newX, newY)) {
            entity.setX(newX);
            entity.setY(newY);
        }
    }
}
```

---

### Esempio 3: Raccolta Item

**DOMAIN (Che cosa):**
```java
class Chest extends WorldObject {
    Item item;
    
    public Item getItem() { return item; }
    public void setItem(Item item) { this.item = item; }
}

class Inventory {
    List<Item> items;
    
    public void addItem(Item item) { items.add(item); }
}
```

**BUSINESS LOGIC (Come & Quando):**
```java
class InteractionSystem {
    void interact(Chest chest, GameCharacter player) {
        Item item = chest.getItem();
        if (item != null) {
            player.getInventory().addItem(item);
            chest.setItem(null);
        }
    }
}
```

---

## 📝 Conclusione

Il progetto segue una **chiara separazione delle responsabilità**:

- **Domain Model**: Le classi rappresentano lo **stato** del gioco (chi fa cosa, dove, con che salute)
- **Business Logic**: Le classi controllano le **regole** (come si muove, come attacca, quando transisce fra mappe)
- **Presentation**: Le classi gestiscono **input/output** (tastiera, schermo)

Questo design rende il codice **modulare, testabile e facile da estendere**.
