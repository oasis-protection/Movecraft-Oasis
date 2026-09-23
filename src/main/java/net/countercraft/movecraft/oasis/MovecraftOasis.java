package net.countercraft.movecraft.oasis;

import com.oasis.api.Oasis;
import com.oasis.api.OasisApi;
import org.bukkit.plugin.java.JavaPlugin;

public final class MovecraftOasis extends JavaPlugin
{
    @Override
    public void onEnable()
    {
        OasisApi api;
        try
        {
            api = Oasis.api(this);
        }
        catch (IllegalStateException e)
        {
            getSLF4JLogger().error("Oasis is not enabled, so Movecraft-Oasis cannot log crafts");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        CraftLogger logger = new CraftLogger(api.logger(), Settings.read(getConfig()));
        getServer().getPluginManager().registerEvents(
            new CraftListener(logger, getSLF4JLogger()), this);
    }
}
