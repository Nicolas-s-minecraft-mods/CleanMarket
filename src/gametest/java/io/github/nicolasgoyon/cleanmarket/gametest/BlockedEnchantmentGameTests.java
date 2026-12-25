package io.github.nicolasgoyon.cleanmarket.gametest;

import io.github.nicolasgoyon.cleanmarket.config.CleanMarketConfig;
import io.github.nicolasgoyon.cleanmarket.enchantment.VillagerOffers;
import io.github.nicolasgoyon.cleanmarket.mixin.AbstractVillagerAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.item.trading.VillagerTrades;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * In-game tests for the blocked enchantments (default config: Mending only). The tests use the template
 * {@code cleanmarket:bench}.
 */
public final class BlockedEnchantmentGameTests {
    private static final int ROLLS = 1000;
    /** The number of offers from each trade of the registry. */
    private static final int TRADE_ROLLS = 200;

    private BlockedEnchantmentGameTests() {
    }

    /**
     * No trade of the registry gives an offer with Mending: the trades of all the professions and of the wandering
     * trader.
     */
    @GameTest(template = "bench", batch = "cleanmarket_enchantments")
    public static void noTradeGivesMending(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = librarian(helper);
        int offers = 0;
        for (VillagerTrade trade : level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE)) {
            LootContext context = tradeContext(level, villager, 7L);
            for (int i = 0; i < TRADE_ROLLS; i++) {
                MerchantOffer offer = trade.getOffer(context);
                if (offer != null) {
                    offers++;
                    helper.assertFalse(hasMending(offer.getResult()), "A trade gives Mending");
                }
            }
        }
        helper.assertTrue(offers > 0, "The trades give no offer: the test proves nothing");
        villager.discard();
        helper.succeed();
    }

    /**
     * 1,000 vanilla book offers with fixed seeds contain Mending. With the filter, the same 1,000 offers are all
     * enchanted books, with no Mending.
     */
    @GameTest(template = "bench", batch = "cleanmarket_enchantments")
    public static void bookOffersHaveNoMending(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager librarian = librarian(helper);
        VillagerTrade trade = level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE)
                .getValueOrThrow(VillagerTrades.LIBRARIAN_1_EMERALD_AND_BOOK_ENCHANTED_BOOK);
        int vanillaMending = 0;
        for (int seed = 1; seed <= ROLLS; seed++) {
            if (hasMending(vanillaOffer(trade, tradeContext(level, librarian, seed)).getResult())) {
                vanillaMending++;
            }
            MerchantOffer after = trade.getOffer(tradeContext(level, librarian, seed));
            helper.assertTrue(after != null, "The filtered trade gives no offer for the seed " + seed);
            helper.assertTrue(after.getResult().is(Items.ENCHANTED_BOOK), "The offer is not an enchanted book");
            helper.assertFalse(hasMending(after.getResult()), "A filtered book offer has Mending, seed " + seed);
        }
        helper.assertTrue(vanillaMending > 0, "The vanilla offers have no Mending: the test proves nothing");
        librarian.discard();
        helper.succeed();
    }

    /**
     * A villager joins the level with a Mending book offer, a Mending pickaxe offer and an offer with no enchantment.
     * The book gets a different enchantment and a vanilla price. The pickaxe loses Mending and gets a different
     * enchantment that a pickaxe supports, at the same price. The other values of the offers stay the same.
     */
    @GameTest(template = "bench", batch = "cleanmarket_enchantments")
    public static void existingMendingOffersAreReplaced(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Holder<Enchantment> mending = enchantment(level, Enchantments.MENDING);
        Holder<Enchantment> efficiency = enchantment(level, Enchantments.EFFICIENCY);
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.enchant(mending, 1);
        pickaxe.enchant(efficiency, 3);
        MerchantOffers offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 40), Optional.of(new ItemCost(Items.BOOK)),
                EnchantmentHelper.createBook(new EnchantmentInstance(mending, 1)), 3, 12, 5, 0.2F, 2));
        offers.add(new MerchantOffer(new ItemCost(Items.PAPER, 24), new ItemStack(Items.EMERALD), 16, 2, 0.05F));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 10), Optional.empty(), pickaxe, 1, 3, 10, 0.2F, 0));

        Villager villager = new Villager(EntityType.VILLAGER, level);
        villager.setVillagerData(villagerData(level, 2));
        villager.setOffers(offers);
        Vec3 position = helper.absoluteVec(new Vec3(2.5, 1, 2.5));
        villager.snapTo(position.x, position.y, position.z);
        level.addFreshEntity(villager);

        MerchantOffers after = villager.getOffers();
        helper.assertTrue(after.size() == 3, "The villager has " + after.size() + " offers, not 3");

        MerchantOffer book = after.get(0);
        ItemEnchantments stored = book.getResult().getOrDefault(DataComponents.STORED_ENCHANTMENTS,
                ItemEnchantments.EMPTY);
        helper.assertTrue(stored.size() == 1, "The book has " + stored.size() + " enchantments");
        Holder<Enchantment> replacement = stored.keySet().iterator().next();
        helper.assertFalse(replacement.is(Enchantments.MENDING), "The book still has Mending");
        helper.assertTrue(replacement.is(EnchantmentTags.TRADEABLE), "The new enchantment is not tradeable");
        helper.assertTrue(stored.getLevel(replacement) == 1, "The level of the new enchantment is not 1");
        int price = book.getItemCostA().count();
        int factor = replacement.is(EnchantmentTags.DOUBLE_TRADE_PRICE) ? 2 : 1;
        helper.assertTrue(book.getItemCostA().itemStack().is(Items.EMERALD), "The book is not sold for emeralds");
        helper.assertTrue(price >= 5 * factor && price <= Math.min(64, 19 * factor), "The book price is " + price);
        helper.assertTrue(book.getCostB().is(Items.BOOK), "The book offer lost its second cost");
        helper.assertTrue(book.getUses() == 3 && book.getMaxUses() == 12 && book.getXp() == 5
                && book.getDemand() == 2, "The book offer lost its uses, experience or demand");

        MerchantOffer paper = after.get(1);
        helper.assertTrue(paper.getItemCostA().count() == 24 && paper.getResult().is(Items.EMERALD),
                "The offer with no enchantment changed");

        MerchantOffer tool = after.get(2);
        ItemEnchantments toolEnchantments = tool.getResult().getOrDefault(DataComponents.ENCHANTMENTS,
                ItemEnchantments.EMPTY);
        helper.assertFalse(toolEnchantments.getLevel(mending) > 0, "The pickaxe still has Mending");
        helper.assertTrue(toolEnchantments.getLevel(efficiency) == 3, "The pickaxe lost Efficiency III");
        helper.assertTrue(toolEnchantments.size() == 2, "The pickaxe did not get a new enchantment");
        for (Holder<Enchantment> enchantment : toolEnchantments.keySet()) {
            helper.assertTrue(tool.getResult().supportsEnchantment(enchantment),
                    "A pickaxe does not support " + enchantment);
        }
        helper.assertTrue(tool.getItemCostA().count() == 10 && tool.getUses() == 1,
                "The pickaxe offer changed its price or its uses");
        helper.assertTrue(VillagerOffers.clean(villager) == 0, "A second clean changes the offers again");
        villager.discard();
        helper.succeed();
    }

    /**
     * A zombie villager with a Mending book offer is cured. The villager gets the offers after it joins the level, and
     * the clean after the conversion removes Mending.
     */
    @GameTest(template = "bench", batch = "cleanmarket_enchantments", timeoutTicks = 100)
    public static void curedZombieVillagerLosesMending(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ZombieVillager zombie = helper.spawn(EntityType.ZOMBIE_VILLAGER, new Vec3(2.5, 1, 2.5));
        zombie.setVillagerData(villagerData(level, 2));
        MerchantOffers offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 40), Optional.of(new ItemCost(Items.BOOK)),
                EnchantmentHelper.createBook(
                        new EnchantmentInstance(enchantment(level, Enchantments.MENDING), 1)), 12, 5, 0.2F));
        zombie.setTradeOffers(offers);
        // A conversion time of 1 tick: the conversion ends at the next tick of the zombie villager.
        TagValueOutput data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        zombie.saveWithoutId(data);
        data.putInt("ConversionTime", 1);
        zombie.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.buildResult()));
        helper.succeedWhen(() -> {
            List<Villager> villagers = level.getEntitiesOfClass(Villager.class, helper.getBounds());
            helper.assertTrue(villagers.size() == 1, "The zombie villager is not cured");
            Villager villager = villagers.get(0);
            MerchantOffers after = villager.getOffers();
            helper.assertTrue(after.size() == 1, "The villager has " + after.size() + " offers, not 1");
            helper.assertTrue(after.get(0).getResult().is(Items.ENCHANTED_BOOK), "The offer is not a book");
            helper.assertFalse(hasMending(after.get(0).getResult()), "The cured villager sells Mending");
            villager.discard();
        });
    }

    /** A wandering trader joins the level with a Mending book offer: the book gets a different enchantment. */
    @GameTest(template = "bench", batch = "cleanmarket_enchantments")
    public static void wanderingTraderLosesMending(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WanderingTrader trader = new WanderingTrader(EntityType.WANDERING_TRADER, level);
        // The trader makes its offers with the filtered trades, then gets a Mending offer.
        MerchantOffers offers = trader.getOffers();
        int count = offers.size();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 30), Optional.of(new ItemCost(Items.BOOK)),
                EnchantmentHelper.createBook(
                        new EnchantmentInstance(enchantment(level, Enchantments.MENDING), 1)), 1, 1, 0.05F));
        Vec3 position = helper.absoluteVec(new Vec3(2.5, 1, 2.5));
        trader.snapTo(position.x, position.y, position.z);
        level.addFreshEntity(trader);
        MerchantOffers after = trader.getOffers();
        helper.assertTrue(after.size() == count + 1, "The trader lost or got offers");
        for (MerchantOffer offer : after) {
            helper.assertFalse(hasMending(offer.getResult()), "The wandering trader sells Mending");
        }
        helper.assertTrue(after.get(count).getResult().is(Items.ENCHANTED_BOOK), "The book offer is not a book");
        trader.discard();
        helper.succeed();
    }

    /** A villager with no offers yet joins the level: the filter does not make its offers. */
    @GameTest(template = "bench", batch = "cleanmarket_enchantments")
    public static void villagerWithNoOffersStaysWithNoOffers(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new Vec3(2.5, 1, 2.5));
        helper.assertTrue(((AbstractVillagerAccessor) villager).cleanmarket$offers() == null,
                "The villager has offers after it joins the level");
        villager.discard();
        helper.succeed();
    }

    /**
     * 1,000 rolls of the fishing table (with a high luck, so that most rolls are treasure) with fixed seeds. The raw
     * loot contains Mending. The loot after the modifiers has the same items, with no Mending.
     */
    @GameTest(template = "bench", batch = "cleanmarket_enchantments")
    // getRandomItemsRaw is deprecated because it does not apply the loot modifiers: the test needs the raw loot.
    @SuppressWarnings("deprecation")
    public static void fishingGivesNoMending(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(new Vec3(2.5, 1, 2.5)))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .withParameter(LootContextParams.THIS_ENTITY, new FishingHook(EntityType.FISHING_BOBBER, level))
                .withLuck(100.0F)
                .create(LootContextParamSets.FISHING);
        int rawMending = 0;
        int enchantedTools = 0;
        for (int seed = 1; seed <= ROLLS; seed++) {
            List<ItemStack> raw = new ArrayList<>();
            Consumer<ItemStack> output = raw::add;
            table.getRandomItemsRaw(new LootContext.Builder(params).withOptionalRandomSeed(seed).create(Optional.empty()),
                    output);
            rawMending += (int) raw.stream().filter(BlockedEnchantmentGameTests::hasMending).count();
            List<ItemStack> loot = table.getRandomItems(params, seed);
            helper.assertTrue(loot.size() == raw.size(), "The modifier changes the number of items, seed " + seed);
            for (int i = 0; i < loot.size(); i++) {
                helper.assertTrue(loot.get(i).getItem() == raw.get(i).getItem()
                        && loot.get(i).getCount() == raw.get(i).getCount(), "The modifier changes an item, seed " + seed);
                helper.assertFalse(hasMending(loot.get(i)), "The fishing loot has Mending, seed " + seed);
                if (hasMending(raw.get(i)) && !raw.get(i).is(Items.ENCHANTED_BOOK)) {
                    // A bow or a fishing rod with Mending keeps its other enchantments at the same levels.
                    enchantedTools++;
                    ItemEnchantments before = raw.get(i).getOrDefault(DataComponents.ENCHANTMENTS,
                            ItemEnchantments.EMPTY);
                    ItemEnchantments after = loot.get(i).getOrDefault(DataComponents.ENCHANTMENTS,
                            ItemEnchantments.EMPTY);
                    for (Holder<Enchantment> enchantment : before.keySet()) {
                        helper.assertTrue(enchantment.is(Enchantments.MENDING)
                                || after.getLevel(enchantment) == before.getLevel(enchantment),
                                "The " + raw.get(i).getItem() + " lost " + enchantment + ", seed " + seed);
                    }
                    helper.assertTrue(after.size() == before.size(),
                            "The " + raw.get(i).getItem() + " did not get a new enchantment, seed " + seed);
                }
            }
        }
        helper.assertTrue(rawMending > 0, "The raw fishing loot has no Mending: the test proves nothing");
        helper.assertTrue(enchantedTools > 0, "The raw fishing loot has no bow or rod with Mending");
        helper.succeed();
    }

    /** The chest loot does not change (inChestLoot = false): the library of a stronghold still gives Mending. */
    @GameTest(template = "bench", batch = "cleanmarket_enchantments")
    public static void chestLootKeepsMending(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.STRONGHOLD_LIBRARY);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(new Vec3(2.5, 1, 2.5)))
                .create(LootContextParamSets.CHEST);
        int mending = 0;
        for (int seed = 1; seed <= ROLLS && mending == 0; seed++) {
            mending += (int) table.getRandomItems(params, seed).stream()
                    .filter(BlockedEnchantmentGameTests::hasMending).count();
        }
        helper.assertTrue(mending > 0, "The chest loot has no Mending");
        helper.succeed();
    }

    private static Villager librarian(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new Vec3(2.5, 1, 2.5));
        villager.setVillagerData(villagerData(helper.getLevel(), 1));
        return villager;
    }

    /** The data of a librarian of the plains. */
    private static VillagerData villagerData(ServerLevel level, int villagerLevel) {
        return new VillagerData(
                level.registryAccess().lookupOrThrow(Registries.VILLAGER_TYPE).getOrThrow(VillagerType.PLAINS),
                level.registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION)
                        .getOrThrow(VillagerProfession.LIBRARIAN),
                villagerLevel);
    }

    /** The context that the game gives to a trade, with a fixed seed. */
    private static LootContext tradeContext(ServerLevel level, Villager villager, long seed) {
        return new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, villager.position())
                .withParameter(LootContextParams.THIS_ENTITY, villager)
                .withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
                .create(LootContextParamSets.VILLAGER_TRADE))
                .withOptionalRandomSeed(seed).create(Optional.empty());
    }

    /** The offer of a trade with no filter. */
    private static MerchantOffer vanillaOffer(VillagerTrade trade, LootContext context) {
        CleanMarketConfig.BLOCKED_IN_TRADES.set(false);
        try {
            return trade.getOffer(context);
        } finally {
            CleanMarketConfig.BLOCKED_IN_TRADES.set(true);
        }
    }

    private static boolean hasMending(ItemStack stack) {
        return hasEnchantment(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY), Enchantments.MENDING)
                || hasEnchantment(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY),
                        Enchantments.MENDING);
    }

    private static boolean hasEnchantment(ItemEnchantments enchantments, ResourceKey<Enchantment> key) {
        return enchantments.keySet().stream().anyMatch(holder -> holder.is(key));
    }

    private static Holder<Enchantment> enchantment(ServerLevel level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
