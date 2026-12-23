package io.github.heatwaveqc.tyr.cotn;

import io.github.heatwaveqc.tyr.cotn.boss.BossEvents;
import io.github.heatwaveqc.tyr.cotn.spell.Spellbook;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/** Common NeoForge entry point for the standalone module. */
@Mod(CreaturesOfTheNight.ID)
public final class CreaturesOfTheNight {
    public static final String ID = "tyr_creatures_of_the_night";

    public CreaturesOfTheNight(IEventBus modBus) {
        BossEvents.register(modBus, NeoForge.EVENT_BUS);
        Spellbook.register(NeoForge.EVENT_BUS);
    }
}
