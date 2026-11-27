package net.countercraft.movecraft.oasis;

import org.bukkit.configuration.file.FileConfiguration;

record Settings(boolean logSigns, boolean logBlocks)
{
    static Settings read(FileConfiguration config)
    {
        return new Settings(config.getBoolean("log-signs", true), config.getBoolean("log-blocks", true));
    }
}
