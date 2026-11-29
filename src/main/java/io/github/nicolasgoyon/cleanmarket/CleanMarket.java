package io.github.nicolasgoyon.cleanmarket;

import com.mojang.logging.LogUtils;
import io.github.nicolasgoyon.cleanmarket.config.CleanMarketConfig;
import io.github.nicolasgoyon.cleanmarket.enchantment.BlockedEnchantmentIds;
import io.github.nicolasgoyon.cleanmarket.enchantment.VillagerOffers;
import io.github.nicolasgoyon.cleanmarket.registry.LegacyIds;
import io.github.nicolasgoyon.cleanmarket.registry.ModLootModifiers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/** The Clean Market mod: balance of the trades and of the loot, with a list of blocked enchantments. */
@Mod(CleanMarket.MOD_ID)
public final class CleanMarket {
    /** The id of the mod. */
    public static final String MOD_ID = "cleanmarket";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CleanMarket(IEventBus modEventBus, ModContainer container) {
        LegacyIds.copyConfigFile(FMLPaths.CONFIGDIR.get(), "server");
        LegacyIds.copyConfigFile(FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()), "server");
        container.registerConfig(ModConfig.Type.SERVER, CleanMarketConfig.SPEC);
        ModLootModifiers.register(modEventBus);
        modEventBus.addListener(BlockedEnchantmentIds::onConfigLoad);
        modEventBus.addListener(BlockedEnchantmentIds::onConfigReload);
        // Lowest priority: the filter also wraps the trade listings that other mods add.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, VillagerOffers::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, VillagerOffers::onWandererTrades);
        NeoForge.EVENT_BUS.addListener(VillagerOffers::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(VillagerOffers::onConversion);
        LOGGER.debug("{} {} starts", MOD_ID, container.getModInfo().getVersion());
    }
}
