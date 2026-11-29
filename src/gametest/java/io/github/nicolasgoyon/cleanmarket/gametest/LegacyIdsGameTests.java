package io.github.nicolasgoyon.cleanmarket.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.nicolasgoyon.cleanmarket.CleanMarket;
import io.github.nicolasgoyon.cleanmarket.enchantment.BlockedEnchantmentsLootModifier;
import io.github.nicolasgoyon.cleanmarket.registry.LegacyIds;
import io.github.nicolasgoyon.cleanmarket.registry.ModLootModifiers;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** In-game tests for the ids of the saved worlds (see {@link LegacyIds}). */
@GameTestHolder(CleanMarket.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LegacyIdsGameTests {
    private static final ResourceLocation LEGACY_TYPE =
            ResourceLocation.fromNamespaceAndPath(LegacyIds.NAMESPACE, "blocked_enchantments");

    private LegacyIdsGameTests() {
    }

    /** The id {@code markethold:blocked_enchantments} gives the loot modifier type of the mod. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void legacyIdGivesTheLootModifierType(GameTestHelper helper) {
        helper.assertTrue(
                NeoForgeRegistries.GLOBAL_LOOT_MODIFIER_SERIALIZERS.get(LEGACY_TYPE)
                        == ModLootModifiers.BLOCKED_ENCHANTMENTS.get(),
                "The id markethold:blocked_enchantments must give the loot modifier type");
        helper.succeed();
    }

    /** A loot modifier file of a data pack with the type {@code markethold:blocked_enchantments} loads. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void lootModifierFileWithTheLegacyTypeLoads(GameTestHelper helper) {
        IGlobalLootModifier modifier = IGlobalLootModifier.DIRECT_CODEC
                .parse(
                        JsonOps.INSTANCE,
                        JsonParser.parseString("{\"type\": \"" + LEGACY_TYPE + "\", \"conditions\": []}"))
                .getOrThrow();
        helper.assertTrue(
                modifier instanceof BlockedEnchantmentsLootModifier,
                "The file must give the loot modifier of the blocked enchantments");
        helper.succeed();
    }
}
