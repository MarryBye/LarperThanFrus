package com.larper.wod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.google.gson.JsonObject;
import com.larper.wod.game.Hero;
import com.larper.wod.game.Session;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Between Minecraft and the campaign: takes everybody who is online to the table and brings them back. */
public final class Host {

    static final class Mail {

        final UUID from;
        final Msg msg;

        Mail(UUID from, Msg msg) {
            this.from = from;
            this.msg = msg;
        }
    }

    public static final Host INSTANCE = new Host();
    final Queue<Mail> inbox = new ConcurrentLinkedQueue<>();
    /** Ticks since a player who does not belong to the table was seen in its dimension or logged in with an open return ticket. */
    private final Map<UUID, Integer> homeward = new HashMap<>();
    public Session session;
    /** Development only, see tools/play.js. */
    private static final boolean TEST = System.getProperty("wod.autotest") != null;
    private static final int SPEED = TEST ? Integer.getInteger("wod.speed", 1) : 1;

    void reset() {
        session = null;
        inbox.clear();
        homeward.clear();
    }

    private static List<EntityPlayerMP> online() {
        List<EntityPlayerMP> l = new ArrayList<>();
        for (Object o : MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) l.add((EntityPlayerMP) o);
        return l;
    }

    private static EntityPlayerMP player(UUID id) {
        for (EntityPlayerMP p : online()) if (p.getUniqueID()
            .equals(id)) return p;
        return null;
    }

    public boolean plays(Entity e) {
        return session != null && e instanceof EntityPlayerMP && session.heroes.containsKey(e.getUniqueID());
    }

    String start() {
        if (session != null) return "Кампания уже идёт: ход " + session.turn + " из " + Session.TURNS + ".";
        Session s = new Session((to, kind, o) -> {
            EntityPlayerMP p = player(to);
            if (p != null) Wod.net.sendTo(new Msg(kind, o), p);
        }, System.nanoTime());
        int seat = 0;
        for (EntityPlayerMP p : online()) {
            if (p.isDead || p.getHealth() <= 0 || Home.exists(p)) continue;
            try {
                p.mountEntity(null);
                if (p.isPlayerSleeping()) p.wakeUpPlayer(true, true, false);
                p.closeScreen();
                Home.save(p);
                Home.teleport(p, Wod.dim, 2.5 + seat % 6 * 2, 64, 2.5 + seat / 6 % 6 * 2, 0, 0);
                p.setGameType(WorldSettings.GameType.ADVENTURE);
                p.capabilities.disableDamage = true;
                p.capabilities.allowFlying = true;
                p.sendPlayerAbilities();
                s.join(p.getUniqueID(), p.getCommandSenderName());
                Wod.net.sendTo(new Msg("start", new JsonObject()), p);
                seat++;
            } catch (Exception e) {
                Wod.LOG.error("Could not take " + p.getCommandSenderName() + " to the table", e);
                if (Home.exists(p)) homeward.put(p.getUniqueID(), 0);
            }
        }
        if (seat == 0) return "Некого звать к столу.";
        session = s;
        inbox.clear();
        Wod.LOG.info("Campaign starts: " + seat + " players, patron " + s.patron);
        return "За стол садятся: " + seat + ".";
    }

    String stop() {
        if (session == null) return "Кампания не идёт.";
        finish();
        return "Кампания прервана, все возвращены домой.";
    }

    String status() {
        return session == null ? "Кампания не идёт." : "Ход " + session.turn + " из " + Session.TURNS + ", игроков: " + session.heroes.size() + ", фаза " + session.phase + ".";
    }

    private void finish() {
        Session s = session;
        session = null;
        if (s == null) return;
        Wod.LOG.info("Campaign is over: " + (s.ending.isEmpty() ? "interrupted" : s.ending));
        for (Hero h : s.heroes.values()) {
            EntityPlayerMP p = player(h.id);
            if (p != null) sendHome(p);
        }
    }

    private void sendHome(EntityPlayerMP p) {
        homeward.remove(p.getUniqueID());
        Wod.net.sendTo(new Msg("home", new JsonObject()), p);
        try {
            Home.restore(p);
            Wod.LOG.info(p.getCommandSenderName() + " is back home in dimension " + p.dimension);
        } catch (Exception e) {
            Wod.LOG.error("Could not bring " + p.getCommandSenderName() + " home", e);
        }
    }

    /** One player gets up from the table, the others play on. */
    private void quit(EntityPlayerMP p) {
        if (session != null) {
            session.leave(p.getUniqueID());
            if (session.heroes.isEmpty()) session = null;
        }
        sendHome(p);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        for (Mail m; (m = inbox.poll()) != null;) {
            if (session == null || !session.heroes.containsKey(m.from)) continue;
            try {
                if (m.msg.kind.equals("quit")) {
                    EntityPlayerMP p = player(m.from);
                    if (p != null) quit(p);
                } else if (m.msg.kind.equals("jump")) {
                    if (TEST) session.jump(m.msg.json().get("to").getAsString());
                } else session.act(m.from, m.msg.json());
            } catch (Exception x) {
                Wod.LOG.warn("Bad command from " + m.from + ": " + m.msg.body, x);
            }
        }
        if (session != null) {
            try {
                for (int i = 0; i < SPEED && session.ticks != session.over; i++) session.tick();
            } catch (Exception x) {
                Wod.LOG.error("The campaign broke, everybody goes home", x);
                finish();
            }
            if (session != null && session.over >= 0 && session.ticks >= session.over) finish();
        }
        for (EntityPlayerMP p : online()) {
            boolean in = plays(p);
            // a player who has just logged in gets a second to receive the world first
            if (!in && (homeward.containsKey(p.getUniqueID()) || p.dimension == Wod.dim)) {
                if (homeward.merge(p.getUniqueID(), 1, Integer::sum) > 20) sendHome(p);
            } else if (in && p.dimension != Wod.dim) Home.teleport(p, Wod.dim, 8.5, 64, 8.5, 0, 0);
            else if (in && p.posY < 60) p.playerNetServerHandler.setPlayerLocation(8.5, 64, 8.5, 0, 0);
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP && Home.exists((EntityPlayerMP) e.player)) homeward.put(e.player.getUniqueID(), 0);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        homeward.remove(e.player.getUniqueID());
        if (!plays(e.player)) return;
        session.leave(e.player.getUniqueID());
        if (session.heroes.isEmpty()) {
            Wod.LOG.info("The last player has left the table");
            session = null;
        }
    }

    // nothing of Minecraft may touch those who play

    private void deny(Event e, Entity who) {
        if (plays(who)) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttack(LivingAttackEvent e) {
        deny(e, e.entity);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onHurt(LivingHurtEvent e) {
        deny(e, e.entity);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDeath(LivingDeathEvent e) {
        if (!plays(e.entity)) return;
        e.setCanceled(true);
        e.entityLiving.setHealth(e.entityLiving.getMaxHealth());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent e) {
        deny(e, e.entityPlayer);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPickup(EntityItemPickupEvent e) {
        deny(e, e.entityPlayer);
    }

    /** The screen of Minecraft is gone, so a toss can only come from outside; the item stays with its owner. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onToss(ItemTossEvent e) {
        if (plays(e.player) && e.player.inventory.addItemStackToInventory(e.entityItem.getEntityItem())) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onCommand(CommandEvent e) {
        if (e.sender instanceof EntityPlayerMP && plays((EntityPlayerMP) e.sender) && !e.command.getCommandName()
            .equals("wod")) e.setCanceled(true);
    }
}
