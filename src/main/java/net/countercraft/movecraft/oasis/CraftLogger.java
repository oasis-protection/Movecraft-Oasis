package net.countercraft.movecraft.oasis;

import com.oasis.api.Cause;
import com.oasis.api.EditLogger;
import com.oasis.api.EditRecord;
import net.countercraft.movecraft.MovecraftLocation;
import net.countercraft.movecraft.craft.Craft;
import net.countercraft.movecraft.craft.PilotedCraft;
import net.countercraft.movecraft.craft.type.CraftType;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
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
import org.bukkit.structure.Structure;
import org.bukkit.structure.StructureManager;
import org.bukkit.util.BlockVector;
import org.slf4j.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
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
    private static final String AIR = Material.AIR.createBlockData().getAsString();

    private final EditLogger logger;
    private final Settings settings;
    private final int dataVersion;
    private final Logger log;
    private final StructureManager structures;

    CraftLogger(EditLogger logger, Settings settings, int dataVersion, Logger log)
    {
        this.logger = logger;
        this.settings = settings;
        this.dataVersion = dataVersion;
        this.log = log;
        this.structures = Bukkit.getStructureManager();
    }

    /** The pilot takes the craft: its blocks are logged as broken, and the pilot sign as used. */
    void logPilot(PilotedCraft craft)
    {
        log(craft, craft.getPilot().getUniqueId(), Cause.BREAKING, settings.logSigns(),
            craft.getPhaseBlocks());
    }

    /** The pilot lets the craft go: its blocks are logged as placed, and the release sign as used. */
    void logRelease(PilotedCraft craft)
    {
        log(craft, craft.getPilot().getUniqueId(), Cause.PLACING, settings.logSigns(),
            craft.getPhaseBlocks());
    }

    /** A sunk craft comes to rest: its blocks are logged as placed by the pilot who lost it. */
    void logSunk(Craft craft, UUID pilot, Map<Location, BlockData> phased)
    {
        log(craft, pilot, Cause.PLACING, false, phased);
    }

    private void log(Craft craft, UUID actor, Cause cause, boolean signs,
                     Map<Location, BlockData> phased)
    {
        if (!signs && !settings.logBlocks())
        {
            return;
        }

        World world = craft.getWorld();
        String worldName = world.getName();
        String typeName = craft.getType().getStringProperty(CraftType.NAME);
        for (MovecraftLocation movecraftLocation : craft.getHitBox())
        {
            Location location = movecraftLocation.toBukkit(world);
            Block block = location.getBlock();
            // A snapshot copies chest contents. The live state is enough to read a sign and to
            // know that a block has contents.
            BlockState state = block.getState(false);
            String data = block.getBlockData().getAsString();
            int x = movecraftLocation.getX();
            int y = movecraftLocation.getY();
            int z = movecraftLocation.getZ();

            if (signs && state instanceof Sign sign && isCraftSign(sign, typeName))
            {
                logger.log(EditRecord.block(actor, worldName, x, y, z, Cause.INTERACTION, data, data, dataVersion));
            }
            if (!settings.logBlocks())
            {
                continue;
            }

            byte[] contents = state instanceof TileState ? contents(block) : EditRecord.NONE;
            EditRecord record;
            if (cause == Cause.BREAKING)
            {
                record = EditRecord.block(actor, worldName, x, y, z, cause, data, AIR, dataVersion)
                    .withNbt(contents, EditRecord.NONE);
            }
            else
            {
                // A craft that stops in water sits where water was. Movecraft keeps that water
                // as a phase block, so a rollback of the release puts the water back.
                BlockData displaced = phased.get(location);
                String before = displaced == null ? AIR : displaced.getAsString();
                record = EditRecord.block(actor, worldName, x, y, z, cause, before, data, dataVersion)
                    .withNbt(EditRecord.NONE, contents);
            }
            logger.log(record);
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

    /** The block and its contents as the Structure API writes them, which is what Oasis restores from. */
    private byte[] contents(Block block)
    {
        Structure structure = structures.createStructure();
        structure.fill(block.getLocation(), new BlockVector(1, 1, 1), false);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try
        {
            structures.saveStructure(out, structure);
        }
        catch (IOException e)
        {
            log.warn("Could not store block contents in world {} at {}, {}, {}",
                block.getWorld().getName(), block.getX(), block.getY(), block.getZ(), e);
            return EditRecord.NONE;
        }
        return out.toByteArray();
    }
}
