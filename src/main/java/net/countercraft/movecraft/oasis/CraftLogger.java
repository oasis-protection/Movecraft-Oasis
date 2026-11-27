package net.countercraft.movecraft.oasis;

import com.oasis.api.Cause;
import com.oasis.api.EditLog;
import com.oasis.api.EditLogger;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.craft.PilotedCraft;
import net.countercraft.movecraft.craft.type.CraftType;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;

import java.util.Map;
import java.util.UUID;

/**
 * Log removal at pilot and placement at release. These edits let a rollback reverse the trip.
 */
final class CraftLogger
{
    private static final BlockData AIR = Material.AIR.createBlockData();

    private final EditLogger logger;
    private final Settings settings;

    CraftLogger(EditLogger logger, Settings settings)
    {
        this.logger = logger;
        this.settings = settings;
    }

    void logPilot(PilotedCraft craft)
    {
        log(craft, logger.by(craft.getPilot()), true, settings.logSigns(), craft.getPhaseBlocks());
    }

    void logRelease(PilotedCraft craft)
    {
        log(craft, logger.by(craft.getPilot()), false, settings.logSigns(), craft.getPhaseBlocks());
    }

    void logSunk(Craft craft, UUID pilot, Map<Location, BlockData> phased)
    {
        log(craft, logger.by(pilot), false, false, phased);
    }

    private void log(Craft craft, EditLog edits, boolean piloted, boolean signs, Map<Location, BlockData> phased)
    {
        if (!signs && !settings.logBlocks())
        {
            return;
        }

        World world = craft.getWorld();
        String typeName = craft.getType().getStringProperty(CraftType.NAME);
        for (MovecraftLocation movecraftLocation : craft.getHitBox())
        {
            Location location = movecraftLocation.toBukkit(world);
            Block block = location.getBlock();
            // The live state reads a sign and the block entity data without copying the contents.
            BlockState state = block.getState(false);
            BlockData data = block.getBlockData();

            if (signs && state instanceof Sign sign && isCraftSign(sign, typeName))
            {
                edits.block(Cause.INTERACTION, location, data, data);
            }
            if (!settings.logBlocks())
            {
                continue;
            }

            // Pass the full tile state to retain inventory contents or sign text.
            boolean contents = state instanceof TileState;
            if (piloted)
            {
                if (contents)
                {
                    edits.block(Cause.BREAKING, state, AIR);
                }
                else
                {
                    edits.block(Cause.BREAKING, location, data, AIR);
                }
                continue;
            }
            // Keep the displaced material so rolling back a release can restore it.
            BlockData displaced = phased.get(location);
            BlockData before = displaced == null ? AIR : displaced;
            if (contents)
            {
                edits.block(Cause.PLACING, before, state);
            }
            else
            {
                edits.block(Cause.PLACING, location, before, data);
            }
        }
    }

    private static boolean isCraftSign(Sign sign, String typeName)
    {
        SignSide front = sign.getSide(Side.FRONT);
        String first = line(front, 0);
        return first.equalsIgnoreCase(typeName)
            || first.equalsIgnoreCase("Release")
            || (first.equalsIgnoreCase("Subcraft Rotate") && line(front, 1).equalsIgnoreCase(typeName));
    }

    private static String line(SignSide side, int index)
    {
        return PlainTextComponentSerializer.plainText().serialize(side.line(index));
    }
}
