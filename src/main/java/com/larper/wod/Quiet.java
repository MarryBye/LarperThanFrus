package com.larper.wod;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.eventhandler.ASMEventHandler;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.IEventListener;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * For those who sit at the table only the engine is left of Minecraft: events about them reach this mod, Forge and FML,
 * but no other mod. Everybody else on the server keeps all mods. Joining, leaving, saving and the change of dimension are
 * never hidden, so other mods keep their data in order.
 */
public final class Quiet {

    private static final Map<IEventListener, Boolean> OURS = new WeakHashMap<>();
    /** For the tests: how many calls of other mods were held back. */
    public static volatile int held;

    public static boolean mutes(Event e) {
        if (Wod.proxy != null && Wod.proxy.mutes(e)) return true;
        if (Host.INSTANCE.session == null) return false;
        if (e instanceof TickEvent.PlayerTickEvent) return seated(((TickEvent.PlayerTickEvent) e).player);
        if (e instanceof TickEvent.WorldTickEvent) return ((TickEvent.WorldTickEvent) e).world.provider.dimensionId == Wod.dim && !((TickEvent.WorldTickEvent) e).world.isRemote;
        return e instanceof LivingEvent && !keeps(e) && seated(((LivingEvent) e).entity);
    }

    /** Events that other mods need to load and save what belongs to a player. */
    public static boolean keeps(Event e) {
        return e instanceof PlayerEvent.SaveToFile || e instanceof PlayerEvent.LoadFromFile || e instanceof PlayerEvent.Clone || e instanceof PlayerEvent.StartTracking || e instanceof PlayerEvent.StopTracking || e instanceof PlayerEvent.NameFormat;
    }

    private static boolean seated(Entity e) {
        return e != null && e.worldObj != null && !e.worldObj.isRemote && Host.INSTANCE.plays(e);
    }

    /** The event with the listeners of other mods left out. */
    public static void post(Event e, IEventListener[] to) {
        for (IEventListener l : to) if (l instanceof EventPriority || ours(l)) l.invoke(e);
        else held++;
    }

    private static synchronized boolean ours(IEventListener l) {
        Boolean b = OURS.get(l);
        if (b == null) OURS.put(l, b = look(l));
        return b;
    }

    private static boolean look(IEventListener l) {
        if (l instanceof ASMEventHandler) try {
            for (java.lang.reflect.Field f : ASMEventHandler.class.getDeclaredFields()) if (ModContainer.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                ModContainer m = (ModContainer) f.get(l);
                return m != null && (m.getModId()
                    .equals(Wod.ID) || m.getModId()
                        .equals("Forge")
                    || m.getModId()
                        .equals("FML"));
            }
        } catch (Exception x) {
            Wod.LOG.error("Whose is " + l, x);
        }
        return false;
    }

    private Quiet() {}
}
