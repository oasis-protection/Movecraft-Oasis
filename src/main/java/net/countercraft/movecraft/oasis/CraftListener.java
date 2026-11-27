package net.countercraft.movecraft.oasis;

import com.oasis.api.Actor;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.craft.PilotedCraft;
import net.countercraft.movecraft.craft.SinkingCraft;
import net.countercraft.movecraft.craft.type.CraftType;
import net.countercraft.movecraft.events.CraftDetectEvent;
import net.countercraft.movecraft.events.CraftReleaseEvent;
import net.countercraft.movecraft.events.CraftSinkEvent;
import net.countercraft.movecraft.events.CraftTranslateEvent;
import net.countercraft.movecraft.util.hitboxes.HitBox;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Movecraft replaces a sinking craft without firing release. The replacement shares the hit box,
 * so keep the pilot by hit-box identity until the first translation gives us the wreck UUID.
 */
final class CraftListener implements Listener
{
    private final CraftLogger logger;
    private final Logger log;
    private final Map<HitBox, Sinking> pending = new IdentityHashMap<>();
    private final Map<UUID, Sinking> sinking = new HashMap<>();

    CraftListener(CraftLogger logger, Logger log)
    {
        this.logger = logger;
        this.log = log;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDetect(CraftDetectEvent event)
    {
        if (event.getCraft() instanceof PilotedCraft craft)
        {
            logger.logPilot(craft);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSink(CraftSinkEvent event)
    {
        if (event.getCraft() instanceof PilotedCraft craft)
        {
            pending.put(craft.getHitBox(), new Sinking(
                craft.getPilot().getUniqueId(), craft.getPhaseBlocks()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onTranslate(CraftTranslateEvent event)
    {
        if (event.getCraft() instanceof SinkingCraft craft)
        {
            Sinking state = pending.remove(event.getOldHitBox());
            if (state != null)
            {
                sinking.put(craft.getUUID(), state);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRelease(CraftReleaseEvent event)
    {
        Craft craft = event.getCraft();
        if (craft instanceof PilotedCraft piloted)
        {
            logger.logRelease(piloted);
        }
        else if (craft instanceof SinkingCraft)
        {
            Sinking state = sinking.remove(craft.getUUID());
            if (state != null)
            {
                logger.logSunk(craft, state.pilot(), craft.getPhaseBlocks());
                return;
            }

            state = pending.remove(craft.getHitBox());
            if (state != null)
            {
                logger.logSunk(craft, state.pilot(), state.phaseBlocks());
                return;
            }

            HitBox hitBox = craft.getHitBox();
            String type = craft.getType().getStringProperty(CraftType.NAME);
            log.warn("Could not find the pilot for sinking craft type {} at {}, {}, {}",
                type, hitBox.getMinX(), hitBox.getMinY(), hitBox.getMinZ());
            logger.logSunk(craft, Actor.ENVIRONMENT.id(), craft.getPhaseBlocks());
        }
    }

    private record Sinking(UUID pilot, Map<Location, BlockData> phaseBlocks)
    {
    }
}
