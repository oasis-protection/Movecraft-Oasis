package net.countercraft.movecraft.oasis;

import com.oasis.api.Oasis;
import com.oasis.api.OasisApi;
import org.bukkit.plugin.java.JavaPlugin;

public final class MovecraftOasis extends JavaPlugin
{
    /** The data version comes from the unsafe values; there is no other way to read it. */
    @SuppressWarnings("deprecation")
    @Override
    public void onEnable()
    {
        OasisApi api;
        try
        {
            api = Oasis.api();
        }
        catch (IllegalStateException e)
        {
            getSLF4JLogger().error("Oasis is not enabled, so Movecraft-Oasis cannot log crafts");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        Settings settings = Settings.read(getConfig());
        int dataVersion = getServer().getUnsafe().getDataVersion();
        CraftLogger logger = new CraftLogger(api.logger(), settings, dataVersion, getSLF4JLogger());
        getServer().getPluginManager().registerEvents(
            new CraftListener(logger, getSLF4JLogger()), this);
    }
}
