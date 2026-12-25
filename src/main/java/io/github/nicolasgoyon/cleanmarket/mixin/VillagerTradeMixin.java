package io.github.nicolasgoyon.cleanmarket.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.nicolasgoyon.cleanmarket.enchantment.FilteredTrades;
import javax.annotation.Nullable;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Applies {@link FilteredTrades} to each trade of the registry {@code minecraft:villager_trade}: the trades of the
 * villagers and of the wandering trader, also the trades of data packs and of other mods.
 */
// Mixin calls this method.
@SuppressWarnings("UnusedMethod")
@Mixin(VillagerTrade.class)
public abstract class VillagerTradeMixin {
    @WrapMethod(method = "getOffer")
    @Nullable
    private MerchantOffer cleanmarket$filterOffer(LootContext context, Operation<MerchantOffer> original) {
        return FilteredTrades.getOffer(() -> original.call(context));
    }
}
