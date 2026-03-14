import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

class ProjectileSystem implements updatable {
    private final CollisionManager collisionManager;
    private static final int TILE_SIZE = 16;

    private final List<Projectile> activeProjectiles = new ArrayList<>();
    private ProjectileAnimationSystem projectileAnimSystem;

    public ProjectileSystem(CollisionManager collisionManager, EntityManager entityManager) {
        this.collisionManager = collisionManager;
    }

    public ProjectileSystem(CollisionManager collisionManager) {
        this.collisionManager = collisionManager;
    }

    public void setProjectileAnimationSystem(ProjectileAnimationSystem pas) {
        this.projectileAnimSystem = pas;
    }

    /** Spawna usando lastDir del caster come direzione (fallback). */

    /** Spawna con direzione esplicita normalizzata (ndx, ndy). */
    public void spawnProjectile(Projectile projectile, GameCharacter caster, float ndx, float ndy) {
        // Imposta i campi di volo direttamente sull'istanza del proiettile
        projectile.dirX         = ndx;
        projectile.dirY         = ndy;
        projectile.flightSpeed  = projectile.getSpeed() * 2.5f;
        projectile.maxDist      = projectile.getRange() * TILE_SIZE;
        projectile.traveledDist = 0;
        projectile.caster = caster;

        // Posizione di partenza: centro cella logica del caster, un tile avanti nella direzione di tiro
        float startX = (caster.getX() + 0.5f + ndx) * TILE_SIZE;
        float startY = (caster.getY() + 0.5f + ndy) * TILE_SIZE;
        projectile.visualX = startX;
        projectile.visualY = startY;

        activeProjectiles.add(projectile);
        System.out.println("[ProjectileSystem] Lanciato: " + projectile.getClass().getSimpleName()
                + " dir=(" + String.format("%.2f", ndx) + "," + String.format("%.2f", ndy) + ")");
    }

    @Override
    public void update() {
        Iterator<Projectile> it = activeProjectiles.iterator();
        while (it.hasNext()) {
            Projectile p = it.next();
            p.updateFlight();

            int tileX = (int) (p.visualX / TILE_SIZE);
            int tileY = (int) (p.visualY / TILE_SIZE);
            if (collisionManager.checkCollision(tileX, tileY) || p.isExpired()||collisionManager.checkEntityHit(p.visualX, p.visualY, 16, p.caster)) {
                it.remove();
                if (projectileAnimSystem != null) projectileAnimSystem.remove(p);
        }
    }
    }

    /** Restituisce snapshot thread-safe per il rendering. */
    public List<Projectile> getActiveProjectiles() {
        return new ArrayList<>(activeProjectiles);
    }
}
