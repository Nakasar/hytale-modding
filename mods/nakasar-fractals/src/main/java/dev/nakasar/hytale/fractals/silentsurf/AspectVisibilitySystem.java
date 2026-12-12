package dev.nakasar.hytale.fractals.silentsurf;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityVisibilityFilter;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Aspects de la Fantasmagorie (GW2) : chacun n'est visible que de son joueur. Depuis Hytale 8.0 (serveur 0.8), le
 * suivi des entités consulte des filtres de visibilité ({@link EntityVisibilityFilter}, comme le
 * {@code HiddenPlayersFilter} vanilla des joueurs cachés) : ce filtre cache l'Aspect privé à tous les autres joueurs,
 * leur client ne le reçoit jamais. Ses coups, eux, ne comptent que de son joueur ({@link Kanaxai#filter}).
 * (En 0.7, c'était un système du groupe FIND_VISIBLE_ENTITIES_GROUP qui retirait l'Aspect des entités vues.)
 */
public final class AspectVisibilitySystem extends EntityVisibilityFilter {

    /** Aspect privé -> son joueur. */
    private static final Map<Ref<EntityStore>, UUID> OWNERS = new ConcurrentHashMap<>();

    static void hide(Ref<EntityStore> aspect, UUID owner) {
        OWNERS.put(aspect, owner);
    }

    static void forget(Ref<EntityStore> aspect) {
        OWNERS.remove(aspect);
    }

    static UUID owner(Ref<EntityStore> aspect) {
        return OWNERS.get(aspect);
    }

    public static void clearAll() {
        OWNERS.clear();
    }

    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @Override
    public boolean appliesTo(ArchetypeChunk<EntityStore> viewerChunk, int viewerIndex, CommandBuffer<EntityStore> buffer) {
        if (OWNERS.isEmpty()) {
            return false;
        }
        // Aspect d'une instance fermée en pleine Fantasmagorie : sa Ref n'est plus valide, on l'oublie.
        OWNERS.keySet().removeIf(ref -> !ref.isValid());
        return !OWNERS.isEmpty() && viewerChunk.getComponent(viewerIndex, PlayerRef.getComponentType()) != null;
    }

    @Override
    public boolean isHidden(ArchetypeChunk<EntityStore> viewerChunk, int viewerIndex, Ref<EntityStore> target,
                            CommandBuffer<EntityStore> buffer) {
        UUID owner = OWNERS.get(target);
        if (owner == null) {
            return false;
        }
        PlayerRef viewer = viewerChunk.getComponent(viewerIndex, PlayerRef.getComponentType());
        return viewer == null || !owner.equals(viewer.getUuid());
    }
}
