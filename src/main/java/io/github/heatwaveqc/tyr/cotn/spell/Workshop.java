package io.github.heatwaveqc.tyr.cotn.spell;

import io.github.heatwaveqc.tyr.cotn.spell.Research.Topic;
import static io.github.heatwaveqc.tyr.cotn.spell.Spell.*;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Server-side workshop. Chat buttons suggest commands so players can review edits before applying them. */
final class Workshop {
    private static final String NOTES = "tyr_cotn_research";

    private Workshop() {}

    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cotn")
                .executes(c -> run(c.getSource().getPlayerOrException(), ""))
                .then(Commands.argument("action", StringArgumentType.greedyString())
                        .executes(c -> run(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "action")))));
    }

    private static int run(ServerPlayer player, String action) {
        try {
            CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            CompoundTag notes = persisted.getCompound(NOTES);
            ItemStack held = player.getMainHandItem();
            String input = action.trim().toLowerCase(Locale.ROOT);
            if (!input.isEmpty()) {
                if (player.isSpectator()) throw new IllegalArgumentException("Spectators can only inspect.");
                if (input.startsWith("study ")) {
                    Spellbook.read(held);
                    Topic topic = study(notes, player.getOffhandItem(), input, player.isCreative());
                    persisted.put(NOTES, notes);
                    player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
                    player.sendSystemMessage(Component.literal("Researched " + topic.key() + "."));
                } else {
                    Spell result = design(notes, held, player.getOffhandItem(), input);
                    Spellbook.inscribe(held, result);
                    player.sendSystemMessage(Component.literal("Inscribed " + result.primary().title() + "."));
                }
            }
            show(player, notes, held);
            return 1;
        } catch (IllegalArgumentException e) {
            player.sendSystemMessage(Component.literal(e.getMessage()).withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    static Topic study(CompoundTag notes, ItemStack sample, String input, boolean creative) {
        String[] words = input.split("\\s+");
        if (words.length != 3) throw new IllegalArgumentException("Use /cotn study <realm> <topic>");
        Realm realm = parse(Realm.class, words[1]);
        Topic topic = parse(Topic.class, words[2]);
        if (!Research.read(realm, notes).canStudy(topic)) {
            throw new IllegalArgumentException("That topic is not available. See /cotn for current research.");
        }
        Item required = sampleFor(topic);
        if (!sample.is(required)) throw new IllegalArgumentException("Hold " + required.getDescription().getString() + " in your off hand.");
        if (!creative) sample.shrink(1);
        notes.putBoolean(Research.key(realm, topic), true);
        return topic;
    }

    private static Item sampleFor(Topic topic) {
        return switch (topic) {
            case FIRE -> Items.FIRE_CHARGE;
            case LIGHTNING -> Items.LIGHTNING_ROD;
            case STONE -> Items.STONE;
            case ICE -> Items.ICE;
            case FAN -> Items.FEATHER;
            case POWER -> Items.BLAZE_POWDER;
            case SPEED -> Items.SUGAR;
            case CREATE -> Items.AMETHYST_SHARD;
            case MOVE -> Items.PISTON;
            case LOGIC -> Items.COMPARATOR;
        };
    }

    static Spell design(CompoundTag notes, ItemStack held, ItemStack other, String input) {
        String[] words = input.split("\\s+");
        String op = words[0];
        if ((op.equals("bolt") || op.equals("fan")) && words.length == 2) {
            Noun noun = parse(Noun.class, words[1]);
            return Research.read(noun.realm, notes).compose(noun, op.equals("fan"));
        }
        if (op.equals("create") && words.length >= 4 && words[2].equals("move")) {
            Noun noun = parse(Noun.class, words[1]);
            return Research.read(noun.realm, notes).build(noun, Arrays.asList(words).subList(3, words.length));
        }
        Spell book = Spellbook.read(held);
        Research research = Research.read(book.primary().noun().realm, notes);
        if (op.equals("tune") && words.length == 3) {
            try {
                return research.tune(book, parse(Topic.class, words[1]), Integer.parseInt(words[2]));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Choose a whole number.");
            }
        }
        if (input.startsWith("program ")) return research.program(book, input.substring(8));
        if (input.equals("bind")) return research.bind(book, Spellbook.read(other));
        throw new IllegalArgumentException("Use /cotn for the spell workshop.");
    }

    private static <T extends Enum<T>> T parse(Class<T> type, String word) {
        try {
            return Enum.valueOf(type, word.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown " + type.getSimpleName() + ". See /cotn.");
        }
    }

    private static MutableComponent button(Component title, String input) {
        return Component.literal(" [").append(title).append("]").withStyle(style -> style
                .withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/cotn " + input)));
    }

    private static MutableComponent button(String title, String input) {
        return button(Component.literal(title), input);
    }

    private static void show(ServerPlayer player, CompoundTag notes, ItemStack held) {
        player.sendSystemMessage(Component.literal("Spell workshop • Click to draft, Enter to apply to held book").withStyle(ChatFormatting.GOLD));
        boolean prepared = Spellbook.marked(held);
        if (prepared) {
            Spell book = Spellbook.read(held);
            Volley v = book.primary();
            Research r = Research.read(v.noun().realm, notes);
            String noun = v.noun().getSerializedName();
            player.sendSystemMessage(Component.literal(v.title() + " • " + Spellbook.summary(v)));
            book.crouching().ifPresent(c -> player.sendSystemMessage(Component.literal("Sneaking calls " + c.title() + " • " + Spellbook.summary(c))));
            MutableComponent edit = Component.literal("Right-click to cast.");
            if (r.known().contains(Topic.POWER)) edit.append(button("Power 1–4", "tune power " + v.power()));
            if (r.known().contains(Topic.SPEED)) edit.append(button("Speed 1–3", "tune speed " + v.speed()));
            player.sendSystemMessage(edit);
            player.sendSystemMessage(Component.literal("Create " + noun + " → Move " + String.join(" ; ", v.moves()))
                    .withStyle(r.level() >= 4 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
            if (r.level() >= 4) player.sendSystemMessage(Component.literal("Rebuild at defaults")
                    .append(button("Loft", "create " + noun + " move loft"))
                    .append(button("Fork", "create " + noun + " move left right")));
            if (r.level() >= 5) player.sendSystemMessage(Component.literal("Program")
                    .append(button("Edit", "program " + String.join(" ; ", v.moves())))
                    .append(button("Conditional", "program sneak look up 0.5 * + look select"))
                    .append(button("Bind offhand", "bind")));
            player.sendSystemMessage(Component.literal("Study uses one offhand sample. Composing replaces the held spell."));
        } else {
            player.sendSystemMessage(Component.literal("Hold a prepared book to study or a single plain book to inscribe."));
        }
        for (Realm realm : Realm.values()) {
            Research r = Research.read(realm, notes);
            MutableComponent row = Component.literal(realm + " " + r.level()).withStyle(ChatFormatting.GOLD);
            for (Noun noun : Noun.values()) {
                if (noun.realm != realm || !r.known().contains(Topic.of(noun))) continue;
                String name = noun.getSerializedName();
                row.append(button(name + " Bolt", "bolt " + name));
                if (r.known().contains(Topic.FAN)) row.append(button(name + " Fan", "fan " + name));
            }
            player.sendSystemMessage(row);
            if (!prepared) continue;
            MutableComponent study = Component.empty();
            for (Topic topic : Topic.values()) {
                if (r.canStudy(topic)) study.append(button(Component.literal(topic.key() + " / ")
                        .append(sampleFor(topic).getDescription()), "study " + realm.name().toLowerCase(Locale.ROOT) + " " + topic.key()));
            }
            if (!study.getSiblings().isEmpty()) player.sendSystemMessage(study);
        }
    }
}
