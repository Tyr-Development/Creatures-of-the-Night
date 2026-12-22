package io.github.heatwaveqc.tyr.cotn.spell;

import static io.github.heatwaveqc.tyr.cotn.spell.Spell.*;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;

/** One player's discoveries in a single Realm. Reading and casting never call the authoring methods. */
record Research(Realm realm, EnumSet<Topic> known) {
    enum Topic {
        FIRE, LIGHTNING, STONE, ICE, FAN, POWER, SPEED, CREATE, MOVE, LOGIC;

        String key() { return name().toLowerCase(Locale.ROOT); }
        static Topic of(Noun noun) { return valueOf(noun.name()); }
    }

    static Research read(Realm realm, CompoundTag notes) {
        EnumSet<Topic> topics = EnumSet.noneOf(Topic.class);
        for (Topic topic : Topic.values()) {
            if (notes.getBoolean(key(realm, topic))) topics.add(topic);
        }
        return new Research(realm, topics);
    }

    static String key(Realm realm, Topic topic) { return realm.name() + "/" + topic.key(); }

    int level() {
        if (known.contains(Topic.LOGIC)) return 5;
        if (known.contains(Topic.CREATE) && known.contains(Topic.MOVE)) return 4;
        if (known.contains(Topic.POWER) || known.contains(Topic.SPEED)) return 3;
        return known.isEmpty() ? 1 : 2;
    }

    boolean canStudy(Topic topic) {
        if (known.contains(topic)) return false;
        return switch (topic) {
            case FIRE, LIGHTNING, STONE, ICE -> Noun.valueOf(topic.name()).realm == realm;
            case FAN, POWER, SPEED -> level() >= 2;
            case CREATE, MOVE -> level() >= 3;
            case LOGIC -> level() >= 4;
        };
    }

    private void require(Topic topic) {
        if (!known.contains(topic)) throw new IllegalArgumentException("Research " + realm + " " + topic.key() + " first.");
    }

    Spell compose(Noun noun, boolean fan) {
        if (noun.realm != realm) throw new IllegalArgumentException("Wrong Realm for " + noun);
        require(Topic.of(noun));
        if (fan) require(Topic.FAN);
        return new Spell(new Volley(noun, 2, 2, fan ? Volley.FAN : Volley.BOLT));
    }

    private Volley editable(Spell book) {
        Volley v = book.primary();
        if (realm != v.noun().realm) throw new IllegalArgumentException("Wrong Realm for this book.");
        require(Topic.of(v.noun()));
        if (v.power() != 2) require(Topic.POWER);
        if (v.speed() != 2) require(Topic.SPEED);
        boolean knownFan = v.moves().equals(Volley.FAN) && known.contains(Topic.FAN);
        if (!v.moves().equals(Volley.BOLT) && !knownFan) {
            require(Topic.CREATE);
            require(Topic.MOVE);
            if (!GUIDED.values().containsAll(v.moves())) require(Topic.LOGIC);
        }
        if (book.crouching().isPresent()) require(Topic.LOGIC);
        return v;
    }

    Spell tune(Spell book, Topic control, int value) {
        Volley v = editable(book);
        require(control);
        Volley next = switch (control) {
            case POWER -> new Volley(v.noun(), value, v.speed(), v.moves());
            case SPEED -> new Volley(v.noun(), v.power(), value, v.moves());
            default -> throw new IllegalArgumentException("Choose power or speed.");
        };
        return new Spell(next, book.crouching());
    }

    private static final Map<String, String> GUIDED = Map.of(
            "forward", "look", "left", "look right -0.25 * +", "right", "look right 0.25 * +",
            "loft", "look up 0.5 * +", "back", "look -1 *");

    Spell build(Noun noun, List<String> directions) {
        require(Topic.CREATE);
        require(Topic.MOVE);
        Volley base = compose(noun, false).primary();
        List<String> moves = directions.stream().map(name -> {
            if (!GUIDED.containsKey(name)) throw new IllegalArgumentException("Choose forward, left, right, loft or back.");
            return GUIDED.get(name);
        }).toList();
        return new Spell(new Volley(noun, base.power(), base.speed(), moves));
    }

    Spell program(Spell book, String source) {
        require(Topic.LOGIC);
        Volley v = editable(book);
        if (source.length() > 230) throw new IllegalArgumentException("Program too long.");
        List<String> moves = Arrays.stream(source.split(";", -1)).map(String::trim).toList();
        return new Spell(new Volley(v.noun(), v.power(), v.speed(), moves), book.crouching());
    }

    Spell bind(Spell book, Spell other) {
        require(Topic.LOGIC);
        Volley v = editable(book);
        if (other.crouching().isPresent()) throw new IllegalArgumentException("Bind a single working, not a pair.");
        return new Spell(v, Optional.of(other.primary()));
    }
}
