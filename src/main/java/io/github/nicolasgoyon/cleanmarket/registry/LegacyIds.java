package io.github.nicolasgoyon.cleanmarket.registry;

import io.github.nicolasgoyon.cleanmarket.CleanMarket;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The ids of the saved worlds of the mod id {@value #NAMESPACE}. The aliases and the methods of this class read these
 * ids as the ids of the mod. Thus such a world opens with the mod and keeps its options.
 *
 * <ul>
 *   <li>The registry of the loot modifier types reads {@code markethold:<path>} as {@code cleanmarket:<path>}.
 *   <li>The config file {@code markethold-server.toml} gives the values of the file {@code cleanmarket-server.toml}.
 * </ul>
 */
public final class LegacyIds {
    /** The namespace of the ids of the saved worlds. */
    public static final String NAMESPACE = "markethold";

    private LegacyIds() {
    }

    /**
     * Adds an alias {@code markethold:<path>} for each entry of a register. Call this method before the registration
     * of the register on the mod event bus.
     *
     * @param register the register
     */
    public static void addAliases(DeferredRegister<?> register) {
        for (DeferredHolder<?, ?> entry : register.getEntries()) {
            register.addAlias(ResourceLocation.fromNamespaceAndPath(NAMESPACE, entry.getId().getPath()), entry.getId());
        }
    }

    /**
     * Copies the config file {@code markethold-<type>.toml} of a folder to {@code cleanmarket-<type>.toml}. The method
     * does nothing when the file of the mod exists or when the folder has no file {@code markethold-<type>.toml}.
     *
     * @param folder the folder of the config files
     * @param type the type of the config, for example {@code server}
     * @return true if the method copied the file
     * @throws UncheckedIOException if the copy fails
     */
    public static boolean copyConfigFile(Path folder, String type) {
        Path source = folder.resolve(NAMESPACE + "-" + type + ".toml");
        Path target = folder.resolve(CleanMarket.MOD_ID + "-" + type + ".toml");
        if (!Files.isRegularFile(source) || Files.exists(target)) {
            return false;
        }
        try {
            Files.copy(source, target);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot copy the config file " + source, e);
        }
        return true;
    }
}
