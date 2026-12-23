package io.github.heatwaveqc.tyr.cotn.boss;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.heatwaveqc.tyr.cotn.boss.BossEncounter.Cast;
import io.github.heatwaveqc.tyr.cotn.boss.BossPlan.Attack;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class BossEncounterTest {
    private static BossPlan eclipse() throws IOException {
        try (var reader = new InputStreamReader(BossEncounterTest.class.getResourceAsStream(
                "/data/tyr_creatures_of_the_night/cotn_boss/eclipse.json"), StandardCharsets.UTF_8)) {
            return BossPlan.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
        }
    }

    private static Cast aim(Attack attack) {
        return new Cast(attack, 10, 64, 20);
    }

    @Test void thresholdDuringWarningPreservesFootprintAndRecoveryEvenAfterHealing() throws IOException {
        var fight = new BossEncounter(eclipse());
        var warning = fight.tick(10, 1, BossEncounterTest::aim);
        assertFalse(warning.strike());
        assertEquals(4, warning.cast().attack().damage());
        for (int time = 11; time < 50; time++) {
            var pulse = fight.tick(time, time == 17 ? 0.5 : 0.9, a -> fail("retargeted"));
            if (time % 5 == 0) {
                assertFalse(pulse.strike());
                assertSame(warning.cast(), pulse.cast());
            } else assertNull(pulse);
        }
        var strike = fight.tick(50, 0.9, a -> fail());
        assertTrue(strike.strike());
        assertSame(warning.cast(), strike.cast());
        assertNull(fight.tick(50, 0.9, a -> fail()));
        for (int time = 51; time < 85; time++) assertNull(fight.tick(time, 1, a -> fail()));
        assertEquals(6, fight.tick(85, 1, BossEncounterTest::aim).cast().attack().damage());
    }

    @Test void idleDoesNotConsumeRotationAndInstancesAreIndependent() throws IOException {
        var plan = eclipse();
        var first = new BossEncounter(plan);
        var second = new BossEncounter(plan);
        assertNull(first.tick(0, 1, a -> null));
        assertEquals(4, first.tick(1, 1, BossEncounterTest::aim).cast().attack().damage());
        assertEquals(6, second.tick(1, 0.2, BossEncounterTest::aim).cast().attack().damage());
        for (int time = 2; time <= 141; time++) {
            var pulse = first.tick(time, 1, BossEncounterTest::aim);
            if (time == 76) assertEquals(5, pulse.cast().attack().damage());
            if (time == 136) assertEquals(4, pulse.cast().attack().damage());
        }
    }

    @Test void missedTicksRequireAFullNewWarning() throws IOException {
        var fight = new BossEncounter(eclipse());
        fight.tick(0, 1, BossEncounterTest::aim);
        var next = fight.tick(40, 1, a -> new Cast(a, 0, 9, 0));
        assertFalse(next.strike());
        assertEquals(9, next.cast().y());
        for (int t = 41; t < 40 + next.cast().attack().warning(); t++) {
            var pulse = fight.tick(t, 1, a -> fail());
            if (pulse != null) assertFalse(pulse.strike());
        }
    }

    @Test void circlesUseOneUnionAtTheLockedHeight() throws IOException {
        var line = aim(eclipse().phases().getFirst().rotation().get(1));
        assertTrue(line.hits(11.5, 64, 20)); // two circles cover the same player
        assertTrue(line.hits(5, 66, 20));
        assertFalse(line.hits(4.99, 64, 20));
        assertFalse(line.hits(10, 64, 22.01));
        assertFalse(line.hits(10, 66.01, 20));
        var cross = aim(eclipse().phases().getLast().rotation().getFirst());
        assertTrue(cross.hits(10, 64, 24));
        assertFalse(cross.hits(13, 64, 23)); // diagonal escape
    }

    @Test void invalidPlansFailAtReadTime() throws IOException {
        var json = BossPlan.CODEC.encodeStart(JsonOps.INSTANCE, eclipse()).getOrThrow().getAsJsonObject();
        var phases = json.getAsJsonArray("phases");
        var second = phases.get(1).getAsJsonObject();
        second.addProperty("health", 1.0);
        assertTrue(BossPlan.CODEC.parse(JsonOps.INSTANCE, json).isError());
        second.addProperty("health", 0.25);
        var attack = second.getAsJsonArray("rotation").get(0).getAsJsonObject();
        attack.addProperty("warning_ticks", 0);
        assertTrue(BossPlan.CODEC.parse(JsonOps.INSTANCE, json).isError());
        attack.addProperty("warning_ticks", 20);
        assertTrue(BossPlan.CODEC.parse(JsonOps.INSTANCE, json).isSuccess());
        attack.add("circles", JsonParser.parseString("[]"));
        assertTrue(BossPlan.CODEC.parse(JsonOps.INSTANCE, json).isError());
    }
}
