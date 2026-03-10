 class AttackSystem {
    private final EntityManager entityManager;
    private ProjectileSystem projectileSystem;

    public AttackSystem(EntityManager entityManager, ProjectileSystem projectileSystem) {
        this.entityManager = entityManager;
        this.projectileSystem = projectileSystem;
    }

    /** Costruttore senza ProjectileSystem (usare setProjectileSystem() dopo). */
    public AttackSystem(EntityManager entityManager) {
        this(entityManager, null);
    }

    public void setProjectileSystem(ProjectileSystem ps) {
        this.projectileSystem = ps;
    }

    /**
     * Executes an attack from the attacker entity.
     * @param attacker The entity performing the attack
     */
    public void attack(Entity attacker) {
        if (attacker instanceof GameCharacter player) {
            attackFromPlayer(player);
        } else if (attacker instanceof AbstractEnemy enemy) {
            attackFromEnemy(enemy);
            attacker.startAttackAnim(); // nemici: sempre animazione d'attacco
        }
    }

    private void attackFromPlayer(GameCharacter player) {
        Item equipped = player.getInventory().getCurrentlyEquipped();
        if (equipped == null) return;

        // ── SPELL ────────────────────────────────────────────────────────────
        if (equipped instanceof Spell spell ) {
            // Cerca il nemico più vicino nel raggio
            Entity target = null;
            int minDist = Integer.MAX_VALUE;
            for (Entity entity : entityManager.getEntities()) {
                if (entity instanceof AbstractEnemy) {
                    int d = calculateDistance(player, entity);
                    if (d <= spell.getRange() && d < minDist) {
                        minDist = d;
                        target = entity;
                    }
                }
            }
            // Nessun nemico nel raggio: non fare nulla (no mana, no animazione)
            if (target == null) return;
            // Mana insufficiente: non fare nulla
            if (!spell.canCast(player)) return;

            // Direzione normalizzata verso il bersaglio
            float dx = target.getX() - player.getX();
            float dy = target.getY() - player.getY();
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len == 0) len = 1;
            float ndx = dx / len;
            float ndy = dy / len;

            // Consuma mana, infliggi danno, spawna animazione proiettile
            spell.consumeMana(player);
            target.takeDamage(spell.getDamage());
            if (projectileSystem != null) {
                projectileSystem.spawnProjectile(spell, player, ndx, ndy);
            }
            return;
        }
        if (equipped instanceof Bow bow) {
            // Cerca il nemico più vicino nel raggio
            Entity target = null;
            int minDist = Integer.MAX_VALUE;
            for (Entity entity : entityManager.getEntities()) {
                if (entity instanceof AbstractEnemy) {
                    int d = calculateDistance(player, entity);
                    if (d <= bow.getRange() && d < minDist) {
                        minDist = d;
                        target = entity;
                    }
                }
            }
            // Nessun nemico nel raggio: non fare nulla (no mana, no animazione)
            if (target == null) return;
            // Mana insufficiente: non fare nulla
            if (bow.getAmmoCapacity() <= 0) return;

            // Direzione normalizzata verso il bersaglio
            float dx = target.getX() - player.getX();
            float dy = target.getY() - player.getY();
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len == 0) len = 1;
            float ndx = dx / len;
            float ndy = dy / len;

            // Consuma mana, infliggi danno, spawna animazione proiettile
            bow.decreaseAmmo(1);
            target.takeDamage(bow.getDamage());
            if (projectileSystem != null) {
                projectileSystem.spawnProjectile(bow.createArrow(), player, ndx, ndy);
            }
            return;
        }

        // ── MELEE / BOW: danno diretto + animazione d'attacco ────────────────
        player.startAttackAnim();
        int range       = player.getRange();
        int attackPower = 0;
        if (equipped instanceof Weapon w) attackPower = w.getDamage();

        for (Entity entity : entityManager.getEntities()) {
            if (entity instanceof AbstractEnemy) {
                int distance = calculateDistance(player, entity);
                if (distance <= range)
                    entity.takeDamage(attackPower);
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
