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
 * Turns a craft into Oasis rows. A pilot removes every block of the craft where it stands, and
 * a release places every block where the craft stopped, so the history reads like a player who
 * broke the craft in one place and built it in another. A rollback of the pilot then moves the
 * craft back.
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

    /** The pilot takes the craft: its blocks are logged as broken, and the pilot sign as used. */
    void logPilot(PilotedCraft craft)
    {
        log(craft, logger.by(craft.getPilot()), true, settings.logSigns(), craft.getPhaseBlocks());
    }

    /** The pilot lets the craft go: its blocks are logged as placed, and the release sign as used. */
    void logRelease(PilotedCraft craft)
    {
        log(craft, logger.by(craft.getPilot()), false, settings.logSigns(), craft.getPhaseBlocks());
    }

    /** A sunk craft comes to rest: its blocks are logged as placed by the pilot who lost it. */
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

            // A block with contents goes in as its state, so the row keeps a chest's items and a
            // sign's text and a rollback brings them back.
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
            // A craft that stops in water sits where water was. Movecraft keeps that water as a
            // phase block, so a rollback of the release puts the water back.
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

    /** True for the sign the pilot clicks: the craft type, a subcraft rotate sign, or a release sign. */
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
