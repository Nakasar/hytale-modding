package dev.nakasar.hytale.vampires.boss;

import com.hypixel.hytale.builtin.portals.resources.PortalWorld;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.modules.entity.component.HealthRegenState;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.components.NPCComponent;

import java.util.Set;

/**
 * Aucun PNJ du mod ne se régénère hors combat ou invulnérable (consigne permanente de Kevin, 25 octobre 2026, voir
 * AGENTS.md). La vie des PNJ vanilla remonte de 5 % toutes les 0,5 s après 15 s sans dégâts (Server/Entity/Stats/
 * Health.json, condition {@code RegenHealth}), donc justement hors combat ou sous le composant {@code Invulnerable} des
 * élites protégées : on coupe {@link HealthRegenState} à chaque tick, avant la régénération, pour les rôles
 * {@value #PREFIX}* partout (sauf ceux de Peuples d'Orbis, {@value #PEUPLES_PREFIX}*, réglés par ce mod) et pour tous les PNJ (vanilla compris) des mondes du mod (fragment du Comté, îles de
 * contrat, Tour de l'alchimiste : portails {@value #PREFIX}*). Les soins voulus (seigneurs, rouages) passent par le Java et ne valent qu'en combat
 * ({@link RecentDamage}).
 */
public final class NoRegenSystem extends EntityTickingSystem<EntityStore> {

    public static final String PREFIX = "Nakasar_";

    /** Rôles du mod Peuples d'Orbis, laissés à son propre {@code VillageNoRegenSystem}. */
    static final String PEUPLES_PREFIX = "Nakasar_Peuples_";

    private static final Query<EntityStore> QUERY = Query.and(NPCComponent.getComponentType(), HealthRegenState.getComponentType());

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static final Set<Dependency<EntityStore>> DEPENDENCIES = Set.of(
            new SystemDependency(Order.BEFORE, NPCPlugin.NPCEntityRegenerateStatsSystem.class));

    @Override
    public Query<EntityStore> getQuery() {
        return QUERY;
    }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return DEPENDENCIES;
    }

    @Override
    public boolean isParallel(int archetypeChunkSize, int taskCount) {
        return false;
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        HealthRegenState regen = chunk.getComponent(index, HealthRegenState.getComponentType());
        if (regen == null || !regen.isRegenEnabled()) {
            return;
        }
        NPCComponent npc = chunk.getComponent(index, NPCComponent.getComponentType());
        String role = npc == null ? null : npc.getRoleName();
        if (role != null && role.startsWith(PEUPLES_PREFIX) && !isModWorld(store)) {
            return; // le mod Peuples d'Orbis règle lui-même ses PNJ (amicaux : régénération vanilla, hostiles : aucune)
        }
        if ((role != null && role.startsWith(PREFIX)) || isModWorld(store)) {
            regen.setRegenEnabled(false);
        }
    }

    /** Vrai dans un monde ouvert par un portail du mod. */
    static boolean isModWorld(Store<EntityStore> store) {
        PortalWorld portal = store.getResource(PortalWorld.getResourceType());
        return portal != null && portal.exists() && portal.getPortalType() != null
                && portal.getPortalType().getId().startsWith(PREFIX);
    }
}
