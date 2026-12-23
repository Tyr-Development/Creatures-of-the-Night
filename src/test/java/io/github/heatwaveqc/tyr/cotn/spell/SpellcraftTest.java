package io.github.heatwaveqc.tyr.cotn.spell;

import static io.github.heatwaveqc.tyr.cotn.spell.Research.Topic;
import static io.github.heatwaveqc.tyr.cotn.spell.Spell.*;
import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SpellcraftTest {
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);
    private static final Vec3 RIGHT = new Vec3(-1, 0, 0);
    private static final Aim AIM = new Aim(FORWARD, RIGHT, false, 20);
    private final CompoundTag notes = new CompoundTag();
    private final ItemStack book = new ItemStack(Items.BOOK);

    private Research energy() { return Research.read(Realm.ENERGY, notes); }
    private void study(String topic, net.minecraft.world.item.Item item) {
        Workshop.study(notes, new ItemStack(item), "study energy " + topic, false);
    }
    private Spell write(String action) {
        Spell result = Workshop.design(notes, book, ItemStack.EMPTY, action);
        Spellbook.inscribe(book, result);
        return Spellbook.read(book);
    }
    private void architect() {
        study("fire", Items.FIRE_CHARGE);
        study("power", Items.BLAZE_POWDER);
        study("create", Items.AMETHYST_SHARD);
        study("move", Items.PISTON);
    }

    @Test void primerIsRealLootAndUsesTheSameProgramAsAComposedBolt() throws Exception {
        var ops = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(JsonOps.INSTANCE);
        String path = "/data/tyr_creatures_of_the_night/loot_table/spellcraft/primer.json";
        try (var in = getClass().getResourceAsStream(path)) {
            assertNotNull(in);
            var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            LootTable.DIRECT_CODEC.parse(ops, json).getOrThrow();
            var entry = json.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
            assertEquals("minecraft:book", entry.get("name").getAsString());
            SetComponentsFunction.CODEC.codec().parse(ops, entry.getAsJsonArray("functions").get(0)).getOrThrow().run(book, null);
        }
        Spell found = Spellbook.read(book);
        assertEquals(1, book.getMaxStackSize());
        assertEquals(List.of(FORWARD), found.directions(AIM));
        assertEquals(1, energy().level());
        assertThrows(IllegalArgumentException.class, () -> write("bolt fire"));
        assertThrows(IllegalArgumentException.class, () -> write("tune power 4"));
        study("fire", Items.FIRE_CHARGE);
        assertEquals(2, energy().level());
        assertEquals(found, write("bolt fire"));
        assertThrows(IllegalArgumentException.class, () -> write("fan fire"));
        assertThrows(IllegalArgumentException.class, () -> write("bolt lightning"));
        assertThrows(IllegalArgumentException.class, () -> write("bolt stone"));
        study("lightning", Items.LIGHTNING_ROD);
        study("fan", Items.FEATHER);
        assertEquals(3, write("fan lightning").directions(AIM).size());
        assertEquals(2, energy().level());
    }

    @Test void separateControlsAndPrimitivesGateActualEdits() {
        study("fire", Items.FIRE_CHARGE);
        Spell simple = write("bolt fire");
        assertThrows(IllegalArgumentException.class, () -> write("tune speed 3"));
        study("power", Items.BLAZE_POWDER);
        assertEquals(3, energy().level());
        assertThrows(IllegalArgumentException.class, () -> write("tune speed 3"));
        assertThrows(IllegalArgumentException.class, () -> write("tune power 5"));
        assertEquals(simple, Spellbook.read(book));
        Spell strong = write("tune power 4");
        assertTrue(strong.primary().cooldown() > simple.primary().cooldown());
        study("speed", Items.SUGAR);
        assertEquals(3, write("tune speed 3").primary().speed());
        study("move", Items.PISTON);
        assertThrows(IllegalArgumentException.class, () -> write("create fire move loft"));
        study("create", Items.AMETHYST_SHARD);
        assertEquals(4, energy().level());
        assertEquals(simple, write("create fire move forward"));
        var fork = write("create fire move left right").directions(AIM);
        assertTrue(fork.getFirst().x > 0 && fork.getLast().x < 0);
        assertThrows(IllegalArgumentException.class, () -> write("program right"));
        assertThrows(IllegalArgumentException.class, () -> write("create stone move loft"));
    }

    @Test void researchConsumesOneCorrectSampleExactlyOnceAndSurvivesCopy() {
        ItemStack sample = new ItemStack(Items.FIRE_CHARGE, 2);
        assertThrows(IllegalArgumentException.class, () -> Workshop.study(notes, sample, "study matter fire", false));
        assertThrows(IllegalArgumentException.class, () -> Workshop.study(notes, sample, "study energy lightning", false));
        assertThrows(IllegalArgumentException.class, () -> study("logic", Items.COMPARATOR));
        assertEquals(2, sample.getCount());
        Workshop.study(notes, sample, "study energy fire", false);
        assertThrows(IllegalArgumentException.class, () -> Workshop.study(notes, sample, "study energy fire", false));
        assertEquals(1, sample.getCount());
        assertEquals(energy(), Research.read(Realm.ENERGY, notes.copy()));
        assertEquals(1, Research.read(Realm.MATTER, notes).level());
    }

    @Test void computedAimUsesTheCurrentBearerAndAllMovesMustBeValid() {
        architect();
        study("logic", Items.COMPARATOR);
        assertEquals(5, energy().level());
        write("bolt fire");
        Spell smart = write("program health 10 < up look select ; look right 0.3 * +");
        var weak = new Aim(FORWARD, RIGHT, false, 4);
        assertEquals(FORWARD, smart.directions(AIM).getFirst());
        assertEquals(1, smart.directions(weak).getFirst().y);
        assertTrue(smart.directions(AIM).getLast().x < 0);
        assertEquals(1, smart.directions(AIM).getLast().length(), 1e-9);
        for (String bad : List.of("look +", "look health +", "health", "look 33 *", "look 0.2 select",
                "look;right;up;look", "look;", "NaN", "look look", "look " + "1 * ".repeat(17))) {
            assertThrows(IllegalArgumentException.class, () -> write("program " + bad), bad);
            assertEquals(smart, Spellbook.read(book));
        }
        Spell zero = write("program look; look 0 *");
        assertThrows(IllegalArgumentException.class, () -> zero.directions(AIM));
    }

    @Test void anOpaqueMatterWorkingRemainsIntactAcrossTransferAndEditing() {
        architect();
        study("logic", Items.COMPARATOR);
        write("bolt fire");
        var donor = new ItemStack(Items.BOOK);
        var matter = new Spell(new Volley(Noun.ICE, 4, 3, List.of("up")));
        Spellbook.inscribe(donor, matter);
        Spell bound = Workshop.design(notes, book, donor, "bind");
        Spellbook.inscribe(book, bound);
        assertEquals(matter.primary(), write("tune power 1").selected(true));
        var provider = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        ItemStack transferred = ItemStack.parseOptional(provider, (CompoundTag) book.save(provider));
        var borrowed = Spellbook.read(transferred);
        assertEquals(1, borrowed.selected(false).power());
        assertEquals(matter.primary(), borrowed.selected(true));
        assertEquals(List.of(new Vec3(0, 1, 0)), borrowed.directions(new Aim(FORWARD, RIGHT, true, 20)));
        assertFalse(Research.read(Realm.MATTER, notes).known().contains(Topic.ICE));
        assertThrows(IllegalArgumentException.class, () -> Workshop.design(notes, donor, book, "tune power 3"));
        assertThrows(IllegalArgumentException.class, () -> Workshop.design(notes, book, transferred, "bind"));
        var novice = new CompoundTag();
        assertThrows(IllegalArgumentException.class, () -> Workshop.design(novice, transferred, donor, "program up"));
        assertFalse(novice.contains(Research.key(Realm.ENERGY, Topic.FIRE)));
    }

    @Test void plainInventoryAndInvalidBooksAreNotCastable() {
        assertFalse(Spellbook.marked(book));
        var bolt = new Spell(new Volley(Noun.FIRE, 2, 2, Volley.BOLT));
        assertThrows(IllegalArgumentException.class, () -> Spellbook.inscribe(new ItemStack(Items.BOOK, 2), bolt));
        assertThrows(IllegalArgumentException.class, () -> Spellbook.inscribe(new ItemStack(Items.DIAMOND), bolt));
        assertThrows(IllegalArgumentException.class, () -> Spellbook.read(book));
        CompoundTag broken = (CompoundTag) CODEC.encodeStart(NbtOps.INSTANCE, bolt).getOrThrow();
        broken.getCompound("primary").putInt("power", 99);
        assertTrue(CODEC.parse(NbtOps.INSTANCE, broken).result().isEmpty());
        assertFalse(book.has(DataComponents.CUSTOM_DATA));
    }

    @Test void workshopAndBossCommandsShareTheRootOnTheNeoForgeGameBus() {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        NeoForge.EVENT_BUS.post(new RegisterCommandsEvent(dispatcher, Commands.CommandSelection.DEDICATED,
                Commands.createValidationContext(registries)));
        var root = dispatcher.getRoot().getChild("cotn");
        assertNotNull(root.getCommand());
        assertNotNull(root.getChild("action").getCommand());
        var boss = root.getChild("boss");
        assertNotNull(boss.getChild("start").getChild("mob").getChild("plan").getCommand());
        assertNotNull(boss.getChild("stop").getChild("mob").getCommand());
    }

    @Test void knowingOneControlDoesNotGrantTheRestOfABorrowedDesign() {
        study("fire", Items.FIRE_CHARGE);
        study("power", Items.BLAZE_POWDER);
        var borrowed = new Spell(new Volley(Noun.FIRE, 2, 3, List.of("sneak up look select")));
        Spellbook.inscribe(book, borrowed);
        assertThrows(IllegalArgumentException.class, () -> write("tune power 3"));
        study("speed", Items.SUGAR);
        assertThrows(IllegalArgumentException.class, () -> write("tune power 3"));
        study("create", Items.AMETHYST_SHARD);
        study("move", Items.PISTON);
        assertThrows(IllegalArgumentException.class, () -> write("tune power 3"));
        assertEquals(borrowed, Spellbook.read(book));
        study("logic", Items.COMPARATOR);
        assertEquals(borrowed.primary().moves(), write("tune power 3").primary().moves());
    }

    @Test void aGuidedReconstructionCanReproduceFanWithoutGrantingItsShortcut() {
        architect();
        assertEquals(Volley.FAN, write("create fire move left forward right").primary().moves());
        assertEquals(4, write("tune power 4").primary().power());
        assertThrows(IllegalArgumentException.class, () -> write("fan fire"));
    }
}
