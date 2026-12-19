package de.spearmace;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class SpearMaceCombo implements ClientModInitializer {

    // Einstellungen
    private static final double SPEAR_HIT_RANGE = 6.0;  // Spieler in dieser Entfernung zaehlen als "vom Speer getroffen"
    private static final double MACE_REACH = 3.0;       // Mace-Reichweite
    private static final int MIN_DELAY_TICKS = 3;       // kurze Pause nach dem Wechsel
    private static final int TIMEOUT_TICKS = 80;        // danach wird der Combo-Versuch abgebrochen
    private static final boolean WAIT_FOR_COOLDOWN = true; // true = erst bei vollem Mace-Cooldown schlagen

    private boolean waiting = false;
    private int ticks = 0;
    private Player target = null;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null || mc.gameMode == null) {
            waiting = false;
            return;
        }

        if (!waiting) {
            if (!me.isUsingItem() || !isSpear(me.getMainHandItem())) return;

            Player hit = findHurtPlayer(mc, me);
            if (hit == null) return;

            int maceSlot = findMaceSlot(me);
            if (maceSlot < 0) return;

            me.getInventory().setSelectedSlot(maceSlot);
            target = hit;
            ticks = 0;
            waiting = true;
            return;
        }

        ticks++;
        if (ticks > TIMEOUT_TICKS || target == null || target.isRemoved() || !target.isAlive()
                || !me.getMainHandItem().is(Items.MACE)) {
            waiting = false;
            return;
        }
        if (ticks < MIN_DELAY_TICKS) return;
        if (WAIT_FOR_COOLDOWN && me.getAttackStrengthScale(0.5f) < 1.0f) return;
        if (me.distanceTo(target) > MACE_REACH) return;

        mc.gameMode.attack(me, target);
        me.swing(InteractionHand.MAIN_HAND);
        waiting = false;
    }

    private static Player findHurtPlayer(Minecraft mc, LocalPlayer me) {
        Player best = null;
        double bestDist = SPEAR_HIT_RANGE;
        for (Player other : mc.level.players()) {
            if (other == me || other.hurtTime <= 0) continue;
            double d = me.distanceTo(other);
            if (d <= bestDist) {
                bestDist = d;
                best = other;
            }
        }
        return best;
    }

    private static int findMaceSlot(LocalPlayer me) {
        for (int i = 0; i < 9; i++) {
            if (me.getInventory().getItem(i).is(Items.MACE)) return i;
        }
        return -1;
    }

    private static boolean isSpear(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_spear");
    }
}
