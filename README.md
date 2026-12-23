# Tyr: Creatures of the Night

By heatwaveqc, ChatGPT, and the Creatures of the Night contributors.

Standalone NeoForge module for Minecraft 1.21.1. The initial build registers the module with NeoForge. Factions, transformations and settlement simulation are still design work tracked in [TMM #842](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/842) and [CotN #4](https://github.com/heatwaveqc/Creatures-of-the-Night/issues/4). No pack or external transformation provider is required.

## Spellcraft prototype

[Try the five levels of spell construction](docs/SPELLCRAFT.md) with a prepared Fire Bolt book. This experiment uses vanilla items and requires no Progression installation. It adds no automatic chest spawns.

## Boss encounters

[Run the Eclipse encounter](docs/BOSS-ENCOUNTERS.md) on a chosen mob or author a new attack rotation in a datapack. Test encounters require operator access and never start automatically.

## Verification

Use JDK 21 and Gradle 9.2.1. ModDevGradle 2.0.148 resolves NeoForge 21.1.265 and its default Mojang mappings. The first run needs network access for tools, dependencies and test assets.

```sh
gradle --no-daemon --rerun-tasks check jar
```

The NeoForge JUnit environment loads the module and checks its native identity and required platform dependencies without starting a client or server. Reports are in `build/test-results/test/`. The local development JAR is `build/libs/tyr_creatures_of_the_night-<mod_version>.jar`. See [gradle.properties](gradle.properties) for its version.

[Module CI](.github/workflows/module-ci.yml) runs full validation and checks the archive, native metadata, notices and test results. It retains evidence without publishing the JAR. [Infrastructure issue #1](https://github.com/heatwaveqc/Creatures-of-the-Night/issues/1) tracks protection, queue and release onboarding.

## License

See [LICENSE](LICENSE) and [source and dependency notices](THIRD_PARTY_NOTICES.md).
