package com.alexgodly.smoochanim;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;


/** /kiss <player> [style] [version] and /blowkiss <player>. */
public final class SmoochCommands {
    private SmoochCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        var player = Commands.argument("player", EntityArgument.player()).executes(c -> kiss(c, -1));
        // each kiss is its own word, so this works whatever argument types the game supports
        for (int i = 0; i < Kisses.COUNT; i++) {
            final int style = i;
            player.then(Commands.literal(Kisses.KEYS[i])
                    .executes(c -> kiss(c, style))
                    .then(Commands.argument("version", IntegerArgumentType.integer(1, Kisses.VARIANTS))
                            .executes(c -> {
                                KissHandler.forcedVariant = IntegerArgumentType.getInteger(c, "version") - 1;
                                try {
                                    return kiss(c, style);
                                } finally {
                                    KissHandler.forcedVariant = -1;
                                }
                            })));
        }
        d.register(Commands.literal("kiss").then(player));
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
