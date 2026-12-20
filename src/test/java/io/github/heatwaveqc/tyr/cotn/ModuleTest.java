package io.github.heatwaveqc.tyr.cotn;

import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforgespi.language.IModInfo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleTest {
    private static IModInfo module() {
        return ModList.get().getModContainerById(CreaturesOfTheNight.ID).orElseThrow().getModInfo();
    }

    @Test
    void loaderFindsTheDeclaredEntryPoint() {
        assertEquals("tyr_creatures_of_the_night", CreaturesOfTheNight.class.getAnnotation(Mod.class).value());
        assertEquals("Tyr: Creatures of the Night", module().getDisplayName());
    }

    @Test
    void standaloneDependenciesMatchTheLoadedPlatform() {
        for (String id : new String[]{"minecraft", "neoforge"}) {
            var dependency = module().getDependencies().stream()
                    .filter(dep -> dep.getModId().equals(id)).findFirst().orElseThrow();
            assertEquals(IModInfo.DependencyType.REQUIRED, dependency.getType());
            assertEquals(IModInfo.DependencySide.BOTH, dependency.getSide());
            var loaded = ModList.get().getModContainerById(id).orElseThrow().getModInfo();
            assertTrue(dependency.getVersionRange().containsVersion(loaded.getVersion()), id);
        }
    }
}
