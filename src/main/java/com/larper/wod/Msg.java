package com.larper.wod;

import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** The only packet: a kind and a json object. */
public class Msg implements IMessage {

    public String kind = "", body = "{}";

    public Msg() {}

    public Msg(String kind, JsonObject o) {
        this.kind = kind;
        body = o.toString();
    }

    @Override
    public void fromBytes(ByteBuf b) {
        kind = read(b);
        body = read(b);
    }

    private static String read(ByteBuf b) {
        int n = b.readInt();
        if (n < 0 || n > b.readableBytes()) throw new IllegalArgumentException("Bad length " + n);
        byte[] a = new byte[n];
        b.readBytes(a);
        return new String(a, StandardCharsets.UTF_8);
    }

    @Override
    public void toBytes(ByteBuf b) {
        for (String s : new String[] { kind, body }) {
            byte[] a = s.getBytes(StandardCharsets.UTF_8);
            b.writeInt(a.length);
            b.writeBytes(a);
        }
    }

    JsonObject json() {
        return new JsonParser().parse(body)
            .getAsJsonObject();
    }

    public static class ToServer implements IMessageHandler<Msg, IMessage> {

        @Override
        public IMessage onMessage(Msg m, MessageContext c) {
            if (m.body.length() < 2000) Host.INSTANCE.inbox.add(new Host.Mail(c.getServerHandler().playerEntity.getUniqueID(), m));
            return null;
        }
    }

    public static class ToClient implements IMessageHandler<Msg, IMessage> {

        @Override
        public IMessage onMessage(Msg m, MessageContext c) {
            Wod.proxy.receive(m.kind, m.json());
            return null;
        }
    }
}
