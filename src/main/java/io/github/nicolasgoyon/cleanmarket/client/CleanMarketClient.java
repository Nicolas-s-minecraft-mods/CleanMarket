package io.github.nicolasgoyon.cleanmarket.client;

import io.github.nicolasgoyon.cleanmarket.CleanMarket;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client entry point of Clean Market. The game loads this class only on the client. */
@Mod(value = CleanMarket.MOD_ID, dist = Dist.CLIENT)
public final class CleanMarketClient {
    public CleanMarketClient(IEventBus modEventBus, ModContainer container) {
        // Config screen in the mod list. Server values are editable only in a world.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
