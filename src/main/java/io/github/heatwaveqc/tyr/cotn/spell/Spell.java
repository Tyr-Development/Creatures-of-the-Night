package io.github.heatwaveqc.tyr.cotn.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

/** One prepared working. A bound spell is invoked whole and never inherits the caller's parameters. */
record Spell(Volley primary, Optional<Volley> crouching) {
    enum Realm { ENERGY, MATTER }

    enum Noun implements StringRepresentable {
        FIRE(Realm.ENERGY), LIGHTNING(Realm.ENERGY), ICE(Realm.MATTER), STONE(Realm.MATTER);

        final Realm realm;
        Noun(Realm realm) { this.realm = realm; }
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Bolt, Fan and decomposed spells all create the same payload and issue one to three Moves. */
    record Volley(Noun noun, int power, int speed, List<String> moves) {
        static final List<String> BOLT = List.of("look");
        static final List<String> FAN = List.of("look right -0.25 * +", "look", "look right 0.25 * +");
        static final Codec<Volley> CODEC = RecordCodecBuilder.create(i -> i.group(
                StringRepresentable.fromEnum(Noun::values).fieldOf("noun").forGetter(Volley::noun),
                Codec.intRange(1, 4).fieldOf("power").forGetter(Volley::power),
                Codec.intRange(1, 3).fieldOf("speed").forGetter(Volley::speed),
                Codec.STRING.listOf(1, 3).fieldOf("moves").forGetter(Volley::moves)
        ).apply(i, Volley::new));

        Volley {
            moves = List.copyOf(moves);
            if (power < 1 || power > 4 || speed < 1 || speed > 3 || moves.isEmpty() || moves.size() > 3) {
                throw new IllegalArgumentException("Choose power 1–4, speed 1–3 and one to three Moves.");
            }
            moves.forEach(Aim::check);
        }

        String form() { return moves.equals(BOLT) ? "Bolt" : moves.equals(FAN) ? "Fan" : "Working"; }
        String title() {
            String name = noun.getSerializedName();
            return Character.toUpperCase(name.charAt(0)) + name.substring(1) + " " + form();
        }

        // Temporary recovery price for the prototype, independent of author and research.
        int cooldown() { return 10 + moves.size() * (power * 3 + speed * 2); }
    }

    static final Codec<Spell> CODEC = RecordCodecBuilder.create(i -> i.group(
            Volley.CODEC.fieldOf("primary").forGetter(Spell::primary),
            Volley.CODEC.optionalFieldOf("crouching").forGetter(Spell::crouching)
    ).apply(i, Spell::new));

    Spell(Volley primary) { this(primary, Optional.empty()); }

    Volley selected(boolean sneak) { return sneak ? crouching.orElse(primary) : primary; }

    /** Resolve every Move before spawning anything so a bad vector cannot produce a partial cast. */
    List<Vec3> directions(Aim aim) {
        return selected(aim.sneaking()).moves().stream().map(aim::direction).toList();
    }
}
