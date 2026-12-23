package io.github.heatwaveqc.tyr.cotn.boss;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Ordered health thresholds and attack rotations read from one encounter resource. */
record BossPlan(List<Phase> phases) {
    static final Codec<BossPlan> CODEC = Phase.CODEC.listOf(1, 16).fieldOf("phases").codec()
            .validate(phases -> {
                if (phases.getFirst().health() != 1) return DataResult.error(() -> "First phase must start at 1");
                for (int i = 1; i < phases.size(); i++) {
                    if (phases.get(i).health() >= phases.get(i - 1).health()) {
                        return DataResult.error(() -> "Phase health fractions must strictly decrease");
                    }
                }
                return DataResult.success(phases);
            }).xmap(BossPlan::new, BossPlan::phases);

    /** Enter once when remaining health reaches this fraction or less. */
    record Phase(double health, List<Attack> rotation) {
        static final Codec<Phase> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(0.001, 1).fieldOf("health").forGetter(Phase::health),
                Attack.CODEC.listOf(1, 32).fieldOf("rotation").forGetter(Phase::rotation)
        ).apply(i, Phase::new));
    }

    /** All circles in one attack warn and resolve together as a single damaging area. */
    record Attack(int warning, int recovery, float damage, List<Circle> circles) {
        static final Codec<Attack> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(5, 1200).fieldOf("warning_ticks").forGetter(Attack::warning),
                Codec.intRange(1, 1200).fieldOf("recovery_ticks").forGetter(Attack::recovery),
                Codec.floatRange(0.01F, 10000).fieldOf("damage").forGetter(Attack::damage),
                Circle.CODEC.listOf(1, 8).fieldOf("circles").forGetter(Attack::circles)
        ).apply(i, Attack::new));
    }

    /** World-axis offsets from the target's feet at the start of the warning. */
    record Circle(double x, double z, double radius) {
        static final Codec<Circle> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(-16, 16).optionalFieldOf("x", 0.0).forGetter(Circle::x),
                Codec.doubleRange(-16, 16).optionalFieldOf("z", 0.0).forGetter(Circle::z),
                Codec.doubleRange(0.5, 8).fieldOf("radius").forGetter(Circle::radius)
        ).apply(i, Circle::new));

        boolean contains(double dx, double dz) {
            return (dx - x) * (dx - x) + (dz - z) * (dz - z) <= radius * radius;
        }
    }
}
