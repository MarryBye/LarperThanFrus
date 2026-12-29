package com.larper.wod;

import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;

public class CommandWod extends CommandBase {

    @Override
    public String getCommandName() {
        return "wod";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/wod start | stop | status";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender s, String[] a) {
        String r;
        if (a.length == 1 && a[0].equals("start")) r = Host.INSTANCE.start();
        else if (a.length == 1 && a[0].equals("stop")) r = Host.INSTANCE.stop();
        else if (a.length == 1 && a[0].equals("status")) r = Host.INSTANCE.status();
        else throw new WrongUsageException(getCommandUsage(s));
        s.addChatMessage(new ChatComponentText(r));
    }

    @Override
    public List addTabCompletionOptions(ICommandSender s, String[] a) {
        return a.length == 1 ? getListOfStringsMatchingLastWord(a, "start", "stop", "status") : null;
    }
}
