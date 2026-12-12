package dev.nakasar.hytale.fractals;

import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.world.World;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Tâches différées sur le thread d'un monde. Hytale 8.0 (serveur 0.8) a retiré {@code World.scheduleAfter} : on passe
 * par l'ordonnanceur du serveur, puis {@link World#execute} remet la tâche sur le thread du monde, comme le faisait
 * l'ancienne méthode. Un monde fermé entre-temps (instance terminée) n'accepte plus de tâches : elle est abandonnée.
 */
public final class WorldTasks {

    private WorldTasks() {
    }

    public static ScheduledFuture<?> after(World world, Runnable task, long delay, TimeUnit unit) {
        return HytaleServer.get().getTaskScheduler().schedule(() -> {
            try {
                world.execute(task);
            } catch (RuntimeException closed) {
                // Le monde ne prend plus de tâches (fermé ou en arrêt) : comme l'ancien scheduleAfter, on ignore.
            }
        }, delay, unit);
    }
}
