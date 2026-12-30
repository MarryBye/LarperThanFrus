package com.larper.wod;

import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.JsonObject;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

@Mod(modid = Wod.ID, version = Tags.VERSION, name = "WoD Tabletop: Before Dawn", acceptedMinecraftVersions = "[1.7.10]")
public class Wod {

    public static final String ID = "wodtabletop";
    public static final Logger LOG = LogManager.getLogger(ID);

    /** What the server side may ask of the client. */
    public static class Proxy {

        public void init() {}

        public void receive(String kind, JsonObject o) {}

        /** Whether an event on the thread of the client is none of the business of other mods. */
        public boolean mutes(Event e) {
            return false;
        }
    }

    @SidedProxy(clientSide = "com.larper.wod.client.WodClient", serverSide = "com.larper.wod.Wod$Proxy")
    public static Proxy proxy;

    public static int dim = 78;
    /** How much light the table gets: 3 everything, 0 the plain picture. */
    public static int light = 3;
    /** Loudness in per cent: the storyteller and the others who speak, music, weather, everything else. */
    public static final int[] VOLUME = { 100, 100, 100, 100, 100 };
    private static final String[] VOLUMES = { "volumeVoice", "volumeMusic", "volumeWeather", "volumeSounds", "volumeSteps" };
    private static Configuration config;
    public static SimpleNetworkWrapper net;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        Configuration c = new Configuration(e.getSuggestedConfigurationFile());
        dim = c.getInt("dimensionId", "general", 78, -1000, 1000, "Dimension and provider id of the table");
        for (int i = 0; i < VOLUME.length; i++) VOLUME[i] = c.getInt(VOLUMES[i], "client", 100, 0, 100, "Loudness at the table, per cent");
        light = c.getInt("light", "client", 3, 0, 3, "Light at the table: 3 everything, 2 without mirrors, 1 shadows only, 0 plain");
        config = c;
        if (c.hasChanged()) c.save();
        DimensionManager.registerProviderType(dim, Nowhere.class, false);
        DimensionManager.registerDimension(dim, dim);
        net = NetworkRegistry.INSTANCE.newSimpleChannel(ID);
        net.registerMessage(Msg.ToServer.class, Msg.class, 0, Side.SERVER);
        net.registerMessage(Msg.ToClient.class, Msg.class, 1, Side.CLIENT);
        MinecraftForge.EVENT_BUS.register(Host.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(Host.INSTANCE);
    }

    /** The sound is as the player left it, next time too. */
    public static void keepSound() {
        if (config == null) return;
        for (int i = 0; i < VOLUME.length; i++) config.get("client", VOLUMES[i], 100)
            .set(VOLUME[i]);
        config.get("client", "light", 3)
            .set(light);
        config.save();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent e) {
        Host.INSTANCE.reset();
        e.registerServerCommand(new CommandWod());
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent e) {
        Host.INSTANCE.reset();
    }
}
