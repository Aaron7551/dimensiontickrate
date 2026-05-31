package com.example.dimensiontickrate;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class TickrateCommands {
    private static final DynamicCommandExceptionType UNKNOWN_DIMENSION = new DynamicCommandExceptionType(
            dimension -> Component.translatable("dimensiontickrate.command.invalid_dimension", dimension)
    );

    private TickrateCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        dispatcher.register(Commands.literal("tickrate")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("set")
                        .then(Commands.argument("dimension", ResourceLocationArgument.id())
                                .suggests(TickrateCommands::suggestDimensions)
                                .then(Commands.argument("value", IntegerArgumentType.integer(TickrateManager.MIN_TICKRATE, TickrateManager.MAX_TICKRATE))
                                        .executes(TickrateCommands::setTickrate))))
                .then(Commands.literal("get")
                        .then(Commands.argument("dimension", ResourceLocationArgument.id())
                                .suggests(TickrateCommands::suggestDimensions)
                                .executes(TickrateCommands::getTickrate)))
                .then(Commands.literal("list")
                        .executes(TickrateCommands::listTickrates))
                .then(Commands.literal("reset")
                        .then(Commands.argument("dimension", ResourceLocationArgument.id())
                                .suggests(TickrateCommands::suggestDimensions)
                                .executes(TickrateCommands::resetTickrate))));
    }

    private static int setTickrate(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceKey<Level> dimension = parseExistingDimension(context);
        int value = IntegerArgumentType.getInteger(context, "value");
        TickrateManager.get(context.getSource().getServer()).setTickrate(dimension, value);
        context.getSource().sendSuccess(() -> Component.translatable("dimensiontickrate.command.set", dimension.location().toString(), value), true);
        return value;
    }

    private static int getTickrate(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceKey<Level> dimension = parseExistingDimension(context);
        int value = TickrateManager.get(context.getSource().getServer()).getTickrate(dimension);
        context.getSource().sendSuccess(() -> Component.translatable("dimensiontickrate.command.get", dimension.location().toString(), value), false);
        return value;
    }

    private static int resetTickrate(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceKey<Level> dimension = parseExistingDimension(context);
        TickrateManager.get(context.getSource().getServer()).resetTickrate(dimension);
        context.getSource().sendSuccess(() -> Component.translatable("dimensiontickrate.command.reset", dimension.location().toString()), true);
        return 1;
    }

    private static int listTickrates(CommandContext<CommandSourceStack> context) {
        Map<ResourceKey<Level>, Integer> configured = TickrateManager.get(context.getSource().getServer()).configuredTickrates();
        if (configured.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.translatable("dimensiontickrate.command.list.empty"), false);
            return 0;
        }

        configured.forEach((dimension, value) ->
                context.getSource().sendSuccess(() -> Component.translatable("dimensiontickrate.command.list.entry", dimension.location().toString(), value), false));
        return configured.size();
    }

    private static ResourceKey<Level> parseExistingDimension(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation location = ResourceLocationArgument.getId(context, "dimension");
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, location);
        MinecraftServer server = context.getSource().getServer();
        if (server.getLevel(dimension) == null) {
            throw UNKNOWN_DIMENSION.create(location.toString());
        }
        return dimension;
    }

    private static CompletableFuture<Suggestions> suggestDimensions(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        context.getSource().getServer().levelKeys().forEach(dimension -> builder.suggest(dimension.location().toString()));
        return builder.buildFuture();
    }
}
