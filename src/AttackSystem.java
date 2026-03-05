 class AttackSystem {
    private final EntityManager entityManager;

    public AttackSystem(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * Executes an attack from the attacker entity.
     * @param attacker The entity performing the attack
     */
    public void attack(Entity attacker) {
        if(attacker instanceof GameCharacter player){
            attackFromPlayer(player);
        } else if(attacker instanceof AbstractEnemy enemy){
            attackFromEnemy(enemy);
        }
        // Avvia l'animazione d'attacco sull'attaccante
        attacker.startAttackAnim();
    }

    /**
     * Handles attack from the player character.
     * Attacks all enemies within range.
     */
    private void attackFromPlayer(GameCharacter player) {
        Item equipped = player.getInventory().getCurrentlyEquipped();
        if (equipped == null) {
            return; // No weapon/spell equipped
        }

        int range = player.getRange();
        int attackPower = 0;

        // Get attack power based on equipped item
        if (equipped instanceof Bow bow) {
            attackPower = bow.getDamage();
        } else if (equipped instanceof Spell spell) {
            attackPower = spell.getDamage();
        } else if (equipped instanceof Weapon weapon) {
            // Sword or other melee weapons
            attackPower = weapon.getDamage();
        }

        // Attack all enemies in range, consuming resources for each hit
        for (Entity entity : entityManager.getEntities()) {
            if (entity instanceof AbstractEnemy) {
                int distance = calculateDistance(player, entity);
                if (distance <= range) {
                    // Check if we can attack this enemy
                    boolean canHit = false;

                    if (equipped instanceof Bow bow) {
                        if (bow.hasAmmo()) {
                            canHit = true;
                        }
                    } else if (equipped instanceof Spell spell) {
                        if (player.getMana() >= spell.getManaCost()) {
                            canHit = true;
                        }
                    } else {
                        // Melee weapons don't consume resources
                        canHit = true;
                    }

                    if (canHit) {
                        // Deal damage
                        entity.takeDamage(attackPower);

                        // Consume resources for this hit
                        if (equipped instanceof Bow bow) {
                            bow.use(player);
                        } else if (equipped instanceof Spell spell) {
                            spell.use(player);
                        }
                    }
                }
            }
        }
    }

    /**
     * Handles attack from an enemy.
     * Attacks the player if within range.
     */
    private void attackFromEnemy(AbstractEnemy enemy) {
        GameCharacter player = entityManager.getGameCharacter();
        if(player != null){
            int distance = calculateDistance(enemy, player);
            if(distance <= enemy.getRange()){
                player.takeDamage(enemy.getAttackPower());
            }
        }
    }

    /**
     * Calculates Manhattan distance between two entities.
     */
    private int calculateDistance(Entity entity1, Entity entity2) {
        return Math.abs(entity1.getX() - entity2.getX()) +
               Math.abs(entity1.getY() - entity2.getY());
    }
}

class MovementSystem {
    private final CollisionManager collisionManager;
    private final EntityManager entityManager;

    public MovementSystem(CollisionManager collisionManager, EntityManager entityManager) {
        this.entityManager = entityManager;
        this.collisionManager = collisionManager;
    }

    /**
     * Moves an entity to a new position if there's no collision.
     *
     * @param entity The entity to move
     * @param newX   New X coordinate
     * @param newY   New Y coordinate
     */
    public void moveEntity(Entity entity, int newX, int newY) {
        if (!collisionManager.checkCollision(newX, newY)) {
            entity.setX(newX);
            entity.setY(newY);
        }
    }

    /**
     * Calculates Manhattan distance between two entities.
     */
    private int getDistance(Entity entity, Entity target) {
        return Math.abs(entity.getX() - target.getX()) + Math.abs(entity.getY() - target.getY());
    }

    /**
     * Gets the distance from the entity to the player.
     *
     * @param entity The entity to calculate distance from
     * @return Distance to player, or Integer.MAX_VALUE if player doesn't exist
     */
    public int getDistanceFromPlayer(Entity entity) {
        GameCharacter player = entityManager.getGameCharacter();
        System.out.println("[DEBUG] MovementSystem.getDistanceFromPlayer() - Player: " + (player != null ? "TROVATO pos(" + player.getX() + "," + player.getY() + ")" : "NULL") +
                          ", Entity: " + entity.getClass().getSimpleName() + " pos(" + entity.getX() + "," + entity.getY() + ")");
        if (player != null) {
            int distance = getDistance(entity, player);
            System.out.println("[DEBUG] -> Distanza calcolata: " + distance);
            return distance;
        }
        System.out.println("[DEBUG] -> Player NULL! Ritorno Integer.MAX_VALUE");
        return Integer.MAX_VALUE;
    }

    /**
     * Gets the player's X coordinate.
     *
     * @param entity The entity requesting the information (not used but kept for consistency)
     * @return Player's X coordinate, or the entity's own X if player doesn't exist
     */
    public int getXfromPlayer(Entity entity) {
        GameCharacter player = entityManager.getGameCharacter();
        if (player != null) {
            return player.getX();
        }
        return entity.getX(); // Return entity's own position if no player
    }

    /**
     * Gets the player's Y coordinate.
     *
     * @param entity The entity requesting the information (not used but kept for consistency)
     * @return Player's Y coordinate, or the entity's own Y if player doesn't exist
     */
    public int getYfromPlayer(Entity entity) {
        GameCharacter player = entityManager.getGameCharacter();
        if (player != null) {
            return player.getY();
        }
        return entity.getY(); // Return entity's own position if no player
    }
}

final class InteractionSystem {
    private static final double INTERACTION_RANGE = 1.5;
    private final worldObjectManager worldObjectManager;

    public InteractionSystem(final worldObjectManager worldObjectManager) {
        this.worldObjectManager = worldObjectManager;
    }

    /**
     * Handles interaction between the player and world objects.
     * Checks all world objects and interacts with those within range.
     * @param player The player character attempting to interact
     */
    public void interactWithWorldObject(final GameCharacter player) {
        if (player == null || worldObjectManager == null) {
            System.out.println("[DEBUG] InteractionSystem: player o worldObjectManager è null!");
            return;
        }

        System.out.println("[DEBUG] InteractionSystem: Controllo interazioni per player in (" + player.getX() + ", " + player.getY() + ")");
        System.out.println("[DEBUG] InteractionSystem: Numero oggetti nel mondo: " + worldObjectManager.getWorldObjects().size());

        for (final WorldObject worldObject : worldObjectManager.getWorldObjects()) {
            final int distance = distanceGameCharacterObject(player, worldObject);
            System.out.println("[DEBUG] Oggetto: " + worldObject.getClass().getSimpleName() +
                             " pos: (" + worldObject.getX() + ", " + worldObject.getY() +
                             ") distanza: " + distance);

            if (worldObject instanceof Interactive && distance <= INTERACTION_RANGE) {
                System.out.println("[DEBUG] -> Oggetto in range! Tipo: " + worldObject.getClass().getSimpleName());

                // Skip chest interaction if inventory is full
                if (worldObject instanceof Chest && player.getInventory().isFull()) {
                    System.out.println("[DEBUG] -> Inventario pieno! Interazione saltata.");
                    continue;
                }

                System.out.println("[DEBUG] -> Chiamando interact() su " + worldObject.getClass().getSimpleName());
                ((Interactive) worldObject).interact(player);
            }
        }
    }

    /**
     * Calculates distance between player and world object.
     */
    private int distanceGameCharacterObject(final GameCharacter player, final WorldObject worldObject) {
        final int dx = player.getX() - worldObject.getX();
        final int dy = player.getY() - worldObject.getY();
        return (int) Math.sqrt(dx * dx + dy * dy);
    }
}
