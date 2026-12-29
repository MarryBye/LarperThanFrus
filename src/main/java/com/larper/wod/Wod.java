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
    public static boolean voice = true;
    public static SimpleNetworkWrapper net;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        Configuration c = new Configuration(e.getSuggestedConfigurationFile());
        dim = c.getInt("dimensionId", "general", 78, -1000, 1000, "Dimension and provider id of the table");
        voice = c.getBoolean("voice", "client", true, "Voice of the storyteller (speech engine of the system)");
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
