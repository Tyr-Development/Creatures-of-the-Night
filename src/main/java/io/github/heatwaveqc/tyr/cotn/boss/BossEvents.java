package io.github.heatwaveqc.tyr.cotn.boss;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.heatwaveqc.tyr.cotn.CreaturesOfTheNight;
import io.github.heatwaveqc.tyr.cotn.boss.BossEncounter.Cast;
import java.io.IOException;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Operator-controlled encounter overlay. The mob retains its own AI, attributes and loot. */
public final class BossEvents {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CreaturesOfTheNight.ID);
    private static final Supplier<AttachmentType<Optional<BossEncounter>>> ACTIVE = TYPES.register("encounter",
            () -> AttachmentType.<Optional<BossEncounter>>builder(Optional::empty).build());

    private BossEvents() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        TYPES.register(modBus);
        gameBus.addListener(BossEvents::commands);
        gameBus.addListener(BossEvents::tick);
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cotn").then(Commands.literal("boss")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("start").then(Commands.argument("mob", EntityArgument.entity())
                        .then(Commands.argument("plan", ResourceLocationArgument.id())
                                .executes(c -> start(c.getSource(), EntityArgument.getEntity(c, "mob"),
                                        ResourceLocationArgument.getId(c, "plan"))))))
                .then(Commands.literal("stop").then(Commands.argument("mob", EntityArgument.entity())
                        .executes(c -> stop(c.getSource(), EntityArgument.getEntity(c, "mob")))))));
    }

    private static int start(CommandSourceStack source, Entity entity, ResourceLocation id) {
        if (!(entity instanceof Mob mob) || !mob.isAlive() || mob.hasData(ACTIVE)) {
            source.sendFailure(Component.literal("Select one living mob without an active encounter."));
            return 0;
        }
        var file = id.withPath("cotn_boss/" + id.getPath() + ".json");
        BossPlan plan;
        try (var reader = source.getServer().getResourceManager().openAsReader(file)) {
            plan = BossPlan.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .getOrThrow(IllegalArgumentException::new);
        } catch (IOException | JsonParseException | IllegalArgumentException e) {
            source.sendFailure(Component.literal("Cannot load " + file + ": " + e.getMessage()));
            return 0;
        }
        mob.setData(ACTIVE, Optional.of(new BossEncounter(plan)));
        source.sendSuccess(() -> Component.literal("Started " + id + " on " + mob.getUUID()), true);
        return 1;
    }

    private static int stop(CommandSourceStack source, Entity entity) {
        if (!(entity instanceof Mob mob) || mob.removeData(ACTIVE) == null) {
            source.sendFailure(Component.literal("No active encounter on this mob."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Stopped encounter on " + mob.getUUID()), true);
        return 1;
    }

    private static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)
                || !mob.hasData(ACTIVE) || !mob.isAlive()) return;
        var encounter = mob.getData(ACTIVE).orElse(null);
        if (encounter == null) return;
        var pulse = encounter.tick(level.getGameTime(), mob.getHealth() / (double) mob.getMaxHealth(),
                attack -> level.players().stream().filter(BossEvents::eligible)
                        .filter(player -> mob.distanceToSqr(player) <= 24 * 24 && mob.hasLineOfSight(player))
                        .min(Comparator.comparingDouble(player -> mob.distanceToSqr(player)))
                        .map(p -> new Cast(attack, p.getX(), p.getY(), p.getZ())).orElse(null));
        if (pulse == null) return;
        Cast cast = pulse.cast();
        show(level, cast, pulse.strike());
        if (pulse.strike()) {
            for (ServerPlayer player : level.players()) {
                if (eligible(player) && cast.hits(player.getX(), player.getY(), player.getZ())) {
                    player.hurt(level.damageSources().mobAttack(mob), cast.attack().damage());
                }
            }
        }
    }

    private static void show(ServerLevel level, Cast cast, boolean strike) {
        for (var circle : cast.attack().circles()) {
            double x = cast.x() + circle.x();
            double z = cast.z() + circle.z();
            if (strike) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, cast.y() + 0.3, z,
                        18, circle.radius() / 2, 0.3, circle.radius() / 2, 0.02);
            } else {
                int points = Math.max(12, (int) Math.ceil(circle.radius() * 8));
                for (int i = 0; i < points; i++) {
                    double angle = i * Math.TAU / points;
                    level.sendParticles(ParticleTypes.FLAME, x + circle.radius() * Math.cos(angle),
                            cast.y() + 0.15, z + circle.radius() * Math.sin(angle), 1, 0, 0, 0, 0);
                }
            }
        }
    }
}
