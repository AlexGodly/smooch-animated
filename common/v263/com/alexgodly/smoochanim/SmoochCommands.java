package com.alexgodly.smoochanim;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/** /kiss <player> [style] [version] and /blowkiss <player>. */
public final class SmoochCommands {
    private SmoochCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("kiss")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> kiss(c, -1))
                        .then(Commands.argument("style", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    for (String k : Arrays.copyOf(Kisses.KEYS, Kisses.COUNT)) {
                                        if (k.startsWith(b.getRemainingLowerCase())) b.suggest(k);
                                    }
                                    return b.buildFuture();
                                })
                                .executes(c -> kiss(c, style(StringArgumentType.getString(c, "style"))))
                                .then(Commands.argument("version", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, Kisses.VARIANTS))
                                        .executes(c -> {
                                            KissHandler.forcedVariant = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "version") - 1;
                                            try {
                                                return kiss(c, style(StringArgumentType.getString(c, "style")));
                                            } finally {
                                                KissHandler.forcedVariant = -1;
                                            }
                                        })))));
        d.register(Commands.literal("blowkiss")
                .executes(c -> {
                    KissHandler.onBlow(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> {
                            KissHandler.blow(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"), SmoochConfig.get());
                            return 1;
                        })));
    }

    private static int style(String name) {
        for (int i = 0; i < Kisses.COUNT; i++) if (Kisses.KEYS[i].equals(name)) return i;
        return -1;
    }

    private static int kiss(CommandContext<CommandSourceStack> c, int style) throws CommandSyntaxException {
        ServerPlayer me = c.getSource().getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(c, "player");
        String problem = KissHandler.kissCommand(me, target, style);
        if (problem != null) {
            c.getSource().sendFailure(Component.translatable(problem, target.getDisplayName()));
            return 0;
        }
        return 1;
    }
}
