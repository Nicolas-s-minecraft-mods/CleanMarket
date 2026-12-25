package io.github.nicolasgoyon.cleanmarket.enchantment;

import io.github.nicolasgoyon.cleanmarket.config.CleanMarketConfig;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * The filter of the new offers: a villager trade never gives an offer with a blocked enchantment on its result. When
 * an offer has a blocked enchantment, the trade makes the offer again, up to {@code rerollAttempts} times. When all the
 * attempts fail, the trade gives no offer: the villager then takes an offer from a different trade.
 *
 * <p>The filter reads the config at each call.
 */
public final class FilteredTrades {
    private FilteredTrades() {
    }

    /**
     * Makes an offer with no blocked enchantment.
     *
     * @param trade makes one offer of the trade, or null when the trade gives no offer
     * @return the offer, or null when the trade gives no offer with no blocked enchantment
     */
    @Nullable
    public static MerchantOffer getOffer(Supplier<MerchantOffer> trade) {
        MerchantOffer offer = trade.get();
        if (!CleanMarketConfig.SPEC.isLoaded() || !CleanMarketConfig.BLOCKED_IN_TRADES.get()) {
            return offer;
        }
        EnchantmentFilter filter = BlockedEnchantments.filter();
        int rerolls = CleanMarketConfig.BLOCKED_REROLL_ATTEMPTS.get();
        for (int attempt = 0; offer != null && BlockedEnchantments.hasBlocked(offer.getResult(), filter); attempt++) {
            if (attempt >= rerolls) {
                return null;
            }
            offer = trade.get();
        }
        return offer;
    }
}
