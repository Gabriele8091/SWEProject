 class AttackSystem {
    private final EntityManager entityManager;
    private ProjectileSystem projectileSystem;

    AttackSystem(EntityManager entityManager, ProjectileSystem projectileSystem) {
        this.entityManager    = entityManager;
        this.projectileSystem = projectileSystem;
    }

    AttackSystem(EntityManager entityManager) { this(entityManager, null); }

    public void setProjectileSystem(ProjectileSystem ps) { projectileSystem = ps; }

    public void attack(Entity attacker) {
        if (attacker instanceof GameCharacter player) {
            attackFromPlayer(player);
        } else if (attacker instanceof AbstractEnemy enemy) {
            attackFromEnemy(enemy);
            attacker.startAttackAnim();
        }
    }

    private void attackFromPlayer(GameCharacter player) {
        Item equipped = player.getInventory().getCurrentlyEquipped();
        if (equipped == null) return;

        if (equipped instanceof Spell spell) {
            Entity target = closestEnemy(player, spell.getRange());
            if (target == null || !spell.canCast(player)) return;
            float[] dir = normalizedDir(player, target);
            spell.consumeMana(player);
            target.takeDamage(spell.getDamage());
            if (projectileSystem != null) projectileSystem.spawnProjectile(spell, player, dir[0], dir[1]);
            return;
        }

        if (equipped instanceof Bow bow) {
            Entity target = closestEnemy(player, bow.getRange());
            if (target == null || !bow.hasAmmo()) return;
            float[] dir = normalizedDir(player, target);
            bow.decreaseAmmo(1);
            target.takeDamage(bow.getDamage());
            if (projectileSystem != null) projectileSystem.spawnProjectile(bow.createArrow(), player, dir[0], dir[1]);
            return;
        }

        if (equipped instanceof Weapon w) {
            player.startAttackAnim();
            for (Entity e : entityManager.getEntities())
                if (e instanceof AbstractEnemy && dist(player, e) <= player.getRange())
                    e.takeDamage(w.getDamage());
        }
    }

    private void attackFromEnemy(AbstractEnemy enemy) {
        GameCharacter player = entityManager.getGameCharacter();
        if (player != null && dist(enemy, player) <= enemy.getRange())
            player.takeDamage(enemy.getAttackPower());
    }

    private Entity closestEnemy(GameCharacter player, int range) {
        Entity target = null;
        int minDist = Integer.MAX_VALUE;
        for (Entity e : entityManager.getEntities()) {
            if (e instanceof AbstractEnemy) {
                int d = dist(player, e);
                if (d <= range && d < minDist) { minDist = d; target = e; }
            }
        }
        return target;
    }

    private float[] normalizedDir(Entity from, Entity to) {
        float dx = to.getX() - from.getX();
        float dy = to.getY() - from.getY();
        float len = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));
        return new float[]{dx / len, dy / len};
    }

    private int dist(Entity a, Entity b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY());
    }
}

class MovementSystem {
    private final CollisionManager collisionManager;
    private final EntityManager entityManager;

    MovementSystem(CollisionManager collisionManager, EntityManager entityManager) {
        this.collisionManager = collisionManager;
        this.entityManager    = entityManager;
    }

    public void moveEntity(Entity entity, int newX, int newY) {
        if (!collisionManager.checkCollision(newX, newY)) {
            entity.setX(newX);
            entity.setY(newY);
        }
    }

    public int getDistanceFromPlayer(Entity entity) {
        GameCharacter player = entityManager.getGameCharacter();
        if (player == null) return Integer.MAX_VALUE;
        return Math.abs(entity.getX() - player.getX()) + Math.abs(entity.getY() - player.getY());
    }

    public int getXfromPlayer(Entity entity) {
        GameCharacter player = entityManager.getGameCharacter();
        return player != null ? player.getX() : entity.getX();
    }

    public int getYfromPlayer(Entity entity) {
        GameCharacter player = entityManager.getGameCharacter();
        return player != null ? player.getY() : entity.getY();
    }
}

final class InteractionSystem {
    private static final double INTERACTION_RANGE = 1.5;
    private final worldObjectManager worldObjectManager;

    InteractionSystem(worldObjectManager worldObjectManager) {
        this.worldObjectManager = worldObjectManager;
    }

    public void interactWithWorldObject(GameCharacter player) {
        if (player == null || worldObjectManager == null) return;
        for (WorldObject obj : worldObjectManager.getWorldObjects()) {
            if (!(obj instanceof Interactive)) continue;
            if (dist(player, obj) > INTERACTION_RANGE) continue;
            if (obj instanceof Chest && player.getInventory().isFull()) continue;
            ((Interactive) obj).interact(player);
        }
    }

    private double dist(GameCharacter player, WorldObject obj) {
        int dx = player.getX() - obj.getX();
        int dy = player.getY() - obj.getY();
        return Math.sqrt(dx * dx + dy * dy);
    }
}
