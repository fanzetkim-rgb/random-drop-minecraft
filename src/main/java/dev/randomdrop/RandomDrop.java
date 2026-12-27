package dev.randomdrop;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class RandomDrop implements ModInitializer {
    private static volatile List<ItemStack> pool = List.of();
    private static volatile boolean enabled = true;
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    @Override public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("randomdrop").executes(ctx -> {
                enabled = !enabled;
                ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                    "RandomDrop: " + (enabled ? "ON" : "OFF")), false);
                return 1;
            })));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            enabled = true;
            List<ItemStack> variants = new ArrayList<>();
            var parameters = new CreativeModeTab.ItemDisplayParameters(
                server.overworld().enabledFeatures(), true, server.registryAccess());
            for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
                tab.buildContents(parameters);
                for (ItemStack stack : tab.getDisplayItems()) addUnique(variants, stack);
                for (ItemStack stack : tab.getSearchTabDisplayItems()) addUnique(variants, stack);
            }
            if (variants.isEmpty()) throw new IllegalStateException("RandomDrop creative pool is empty");
            pool = List.copyOf(variants);
            System.out.println("[RandomDrop] Creative variants: " + pool.size());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> pool = List.of());
        LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
            List<ItemStack> current = pool;
            if (!enabled || ACTIVE.get() || current.isEmpty() || drops.isEmpty()) return;
            ACTIVE.set(true);
            try {
                List<ItemStack> replacement = new ArrayList<>();
                for (ItemStack old : drops) {
                    if (old.isEmpty()) continue;
                    ItemStack selected = current.get(ThreadLocalRandom.current().nextInt(current.size()));
                    int remaining = old.getCount();
                    while (remaining > 0) {
                        int n = Math.min(remaining, selected.getMaxStackSize());
                        replacement.add(selected.copyWithCount(n));
                        remaining -= n;
                    }
                }
                drops.clear();
                drops.addAll(replacement);
            } finally { ACTIVE.remove(); }
        });
    }
    private static void addUnique(List<ItemStack> variants, ItemStack stack) {
        if (stack.isEmpty()) return;
        for (ItemStack existing : variants)
            if (ItemStack.isSameItemSameComponents(existing, stack)) return;
        variants.add(stack.copyWithCount(1));
    }
}
