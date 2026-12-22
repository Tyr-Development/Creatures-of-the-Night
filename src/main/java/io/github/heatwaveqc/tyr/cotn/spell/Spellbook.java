package io.github.heatwaveqc.tyr.cotn.spell;

import static io.github.heatwaveqc.tyr.cotn.spell.Spell.*;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Opt-in prepared casting on marked vanilla books. No new registry entries or client networking. */
public final class Spellbook {
    private static final String KEY = "tyr_cotn_spell";

    private Spellbook() {}

    public static void register(IEventBus bus) {
        bus.addListener(Spellbook::use);
        bus.addListener(Workshop::register);
    }

    static boolean marked(ItemStack stack) {
        return stack.is(Items.BOOK) && stack.has(DataComponents.CUSTOM_DATA)
                && stack.get(DataComponents.CUSTOM_DATA).contains(KEY);
    }

    static Spell read(ItemStack stack) {
        if (!marked(stack)) throw new IllegalArgumentException("Hold a prepared spellbook.");
        var tag = stack.get(DataComponents.CUSTOM_DATA).copyTag().get(KEY);
        return CODEC.parse(NbtOps.INSTANCE, tag).result()
                .orElseThrow(() -> new IllegalArgumentException("Unreadable spellbook."));
    }

    static void inscribe(ItemStack stack, Spell spell) {
        if (stack.getCount() != 1 || !(marked(stack) || stack.is(Items.BOOK) && stack.getComponentsPatch().isEmpty())) {
            throw new IllegalArgumentException("Use a single plain book or a prepared spellbook.");
        }
        var data = CODEC.encodeStart(NbtOps.INSTANCE, spell).getOrThrow();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(KEY, data));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(spell.primary().title()).withStyle(ChatFormatting.GOLD));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal(summary(spell.primary())),
                Component.literal(spell.crouching().map(v -> "Sneak: " + v.title()).orElse("Right-click to cast")),
                Component.literal("/cotn for research and editing"))));
    }

    static String summary(Volley v) {
        return "Power " + v.power() + " • Speed " + v.speed() + " • Recovery " + v.cooldown() + " ticks";
    }

    private static void use(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !marked(event.getItemStack())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || player.getCooldowns().isOnCooldown(Items.BOOK)) return;
        Volley v;
        List<Vec3> directions;
        try {
            Spell spell = read(event.getItemStack());
            Aim aim = new Aim(player.getLookAngle(), Vec3.directionFromRotation(0, player.getYRot() + 90),
                    player.isShiftKeyDown(), player.getHealth());
            v = spell.selected(aim.sneaking());
            directions = spell.directions(aim);
        } catch (IllegalArgumentException e) {
            player.displayClientMessage(Component.literal(e.getMessage()), true);
            return;
        }

        boolean fired = false;
        for (Vec3 dir : directions) {
            Arrow bolt = new Arrow(player.level(), player, new ItemStack(Items.ARROW), null);
            bolt.pickup = AbstractArrow.Pickup.DISALLOWED;
            bolt.shoot(dir.x, dir.y, dir.z, v.speed(), 0);
            bolt.setBaseDamage(v.power());
            switch (v.noun()) {
                case FIRE -> bolt.igniteForSeconds(5);
                case ICE -> bolt.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60));
                case LIGHTNING -> bolt.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100));
                case STONE -> bolt.setBaseDamage(v.power() + 1);
            }
            fired |= player.level().addFreshEntity(bolt);
        }
        if (fired) {
            player.getCooldowns().addCooldown(Items.BOOK, v.cooldown());
            player.level().playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL,
                    SoundSource.PLAYERS, 0.7F, 1.3F);
        }
    }
}
