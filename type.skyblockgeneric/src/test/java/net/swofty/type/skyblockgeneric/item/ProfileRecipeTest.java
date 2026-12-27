package net.swofty.type.skyblockgeneric.item;

import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.entity.damage.DamageType;
import net.minestom.server.event.EventFilter;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.entity.EntityDamageEvent;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerHandAnimationEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.tag.Tag;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUIEquipmentSets;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUILoadoutEdit;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUIPowerStoneLearning;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUISkyBlockProfile;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUIWardrobe;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionItemAbilityBlockLeftUse;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionItemAbilityBlockRightUse;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionItemAbilityLeftUse;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionItemAbilityRightUse;
import net.swofty.type.skyblockgeneric.item.components.AbilityComponent;
import net.swofty.type.skyblockgeneric.item.components.ConstantStatisticsComponent;
import net.swofty.type.skyblockgeneric.item.handlers.ability.AbilityRegistry;
import net.swofty.type.skyblockgeneric.item.handlers.ability.RegisteredAbility;
import net.swofty.type.skyblockgeneric.item.handlers.ability.RegisteredPassiveAbility;
import net.swofty.type.skyblockgeneric.item.handlers.anvilcombine.AnvilCombineRegistry;
import net.swofty.type.skyblockgeneric.enchantment.EnchantmentType;
import net.swofty.type.skyblockgeneric.enchantment.SkyBlockEnchantment;
import net.minestom.server.event.item.PlayerBeginItemUseEvent;
import net.minestom.server.item.ItemAnimation;
import net.minestom.server.item.ItemStack;
import net.swofty.type.skyblockgeneric.event.actions.item.ActionUseShortBow;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeUniqueTrackedID;
import net.swofty.type.skyblockgeneric.SkyBlockGenericLoader;
import net.swofty.type.skyblockgeneric.collection.CollectionCategories;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.generic.data.datapoints.DatapointInteger;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointInventory;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointWardrobe;
import net.swofty.type.skyblockgeneric.entity.mob.mobs.minionMobs.MobMinionZombie;
import net.swofty.type.skyblockgeneric.item.crafting.ShapedRecipe;
import net.swofty.type.skyblockgeneric.item.crafting.ShapelessRecipe;
import net.swofty.type.skyblockgeneric.item.crafting.SkyBlockRecipe;
import net.swofty.type.skyblockgeneric.item.handlers.interactable.InteractableRegistry;
import net.swofty.type.skyblockgeneric.npc.NPCHandlerRegistry;
import net.swofty.type.skyblockgeneric.item.components.ItemRequirementsComponent;
import net.swofty.type.skyblockgeneric.item.components.AnvilCombinableComponent;
import net.swofty.type.skyblockgeneric.item.set.ArmorSetEffectDispatcher;
import net.swofty.type.skyblockgeneric.item.set.ArmorSetRegistry;
import net.swofty.type.skyblockgeneric.slayer.SlayerRegistry;
import net.swofty.type.skyblockgeneric.slayer.SlayerType;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.skyblock.statistics.ItemStatistics;
import net.swofty.commons.text.Text;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointPetData;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.type.skyblockgeneric.fishing.catches.CatchPayload;
import net.swofty.type.skyblockgeneric.hunting.AttributeRegistry;
import net.swofty.type.skyblockgeneric.item.handlers.pet.PetAbilityRegistry;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.item.updater.NonPlayerItemUpdater;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abilities.jade_dragon.ApexPredatorAbility;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointLoadouts;
import net.swofty.type.skyblockgeneric.loadout.LoadoutManager;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointSkills;
import net.swofty.type.skyblockgeneric.data.SkyBlockDomain;
import net.swofty.type.skyblockgeneric.user.statistics.AccessoryPower;
import net.swofty.type.skyblockgeneric.user.statistics.StatisticSourceType;
import net.swofty.type.skyblockgeneric.user.statistics.TemporaryStatistic;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.commands.WarpCommand;
import net.swofty.type.skyblockgeneric.warps.TravelScrollIslands;
import net.swofty.type.skyblockgeneric.fishing.ship.FishingShipService;
import net.swofty.type.generic.data.HypixelDataHandler;
import net.swofty.type.generic.data.datapoints.DatapointStringList;
import net.minestom.server.command.builder.CommandContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;
import net.swofty.commons.ServerType;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.HypixelTypeLoader;

import static org.junit.jupiter.api.Assertions.*;

class ProfileRecipeTest {
    private static HypixelTypeLoader previousLoader;
    @BeforeAll static void initialize() throws Exception {
        MinecraftServer.init();
        previousLoader = HypixelConst.getTypeLoader();
        HypixelConst.setTypeLoader((HypixelTypeLoader) java.lang.reflect.Proxy.newProxyInstance(
                HypixelTypeLoader.class.getClassLoader(), new Class<?>[]{HypixelTypeLoader.class},
                (_, method, _) -> method.getName().equals("getType") ? ServerType.SKYBLOCK_HUB : null));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        for (var file : YamlFileUtils.getYamlFiles(Path.of("configuration/skyblock/items").toFile())) {
            for (var entry : (List<Map<String, Object>>) YamlFileUtils.loadYaml(file).get("items")) {
                ItemConfigParser.parseItem(entry).register();
            }
        }
        ShapedRecipe.CACHED_RECIPES.clear();
        ShapelessRecipe.CACHED_RECIPES.clear();
        SkyBlockGenericLoader.initializeItemRecipes();
        SlayerRegistry.loadAll();
    }
    @AfterAll static void stop() { HypixelConst.setTypeLoader(previousLoader); MinecraftServer.stopCleanly(); }

    @Test void recipeBookAndCraftingFollowTheCurrentProfileCollection() {
        var player = new TestPlayer();
        var first = player.data;
        for (var category : CollectionCategories.getCategories()) {
            for (var collection : category.getCollections()) player.getCollection().set(collection.type(), Integer.MAX_VALUE);
        }
        var unlocked = new ArrayList<>(SkyBlockRecipe.getMissionDisplay(new ArrayList<>(), player));
        var firstRecipes = all().stream().filter(recipe -> recipe.getCanCraft().apply(player).allowed()).toList();
        assertTrue(firstRecipes.size() > 100);

        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        var newProfile = SkyBlockRecipe.getMissionDisplay(new ArrayList<>(), player);
        assertNotEquals(unlocked, newProfile);
        assertTrue(firstRecipes.stream().anyMatch(recipe -> !recipe.getCanCraft().apply(player).allowed()));

        player.data = first;
        assertEquals(unlocked, SkyBlockRecipe.getMissionDisplay(new ArrayList<>(), player));
        for (var recipe : firstRecipes) assertTrue(recipe.getCanCraft().apply(player).allowed());
        assertEquals(all().size(), all().stream().distinct().count(), "Duplicate recipes distort the recipe book");
    }

    @Test void effectsAreRestoredFromTheCurrentProfileWithoutAddingBits() {
        var player = new TestPlayer();
        player.data.get(SkyBlockDataHandler.Data.BOOSTER_COOKIE_EXPIRATION_DATE)
                .deserializeValue(Long.toString(System.currentTimeMillis() + 60000));
        player.data.get(SkyBlockDataHandler.Data.GOD_POTION_EXPIRATION_DATE)
                .deserializeValue(Long.toString(System.currentTimeMillis() + 60000));
        player.data.get(SkyBlockDataHandler.Data.BITS).deserializeValue("4800");
        InteractableRegistry.reapplyPersistentBuffs(player);
        assertFalse(player.getStatistics().getDisplayableActiveEffects().isEmpty());
        assertFalse(player.getActiveEffects().isEmpty());
        assertEquals(4800, player.getBits());
        var original = player.data;

        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        player.getStatistics().resetProfileStatistics();
        player.clearEffects();
        InteractableRegistry.reapplyPersistentBuffs(player);
        assertTrue(player.getStatistics().getDisplayableActiveEffects().isEmpty());
        assertTrue(player.getActiveEffects().isEmpty());
        assertFalse(player.isBoosterCookieActive());
        assertEquals(0, player.getBits());

        player.data = original;
        InteractableRegistry.reapplyPersistentBuffs(player);
        assertFalse(player.getStatistics().getDisplayableActiveEffects().isEmpty());
        assertEquals(4800, player.getBits());
    }

    @Test void maxedCollectionsCannotOverflowAndRelockRecipes() {
        var player = new TestPlayer();
        player.getCollection().set(ItemType.COAL, Integer.MAX_VALUE);
        player.getCollection().increase(ItemType.COAL, 20);
        assertEquals(Integer.MAX_VALUE, player.getCollection().get(ItemType.COAL));
    }

    @Test void skillRequirementAndLoreUseTheSameXpThreshold() {
        var player = new TestPlayer();
        var bow = new SkyBlockItem(ItemType.ARTISANAL_SHORTBOW);
        var requirements = bow.getComponent(ItemRequirementsComponent.class);
        player.getSkills().getSkills().put(SkillCategories.COMBAT, 674d);
        assertFalse(requirements.ensureCanUse(player));
        assertTrue(player.messages.getLast().contains("Combat 4"));
        assertTrue(bow.getLoreText(player).stream().anyMatch(line -> line.plain().contains("Combat 4")));
        assertTrue(bow.getLoreText().stream().anyMatch(line -> line.plain().contains("Combat 4")));
        player.getSkills().getSkills().put(SkillCategories.COMBAT, 675d);
        assertTrue(requirements.canUse(player));
        assertFalse(bow.getLoreText(player).stream().anyMatch(line -> line.plain().contains("Combat 4")));
    }

    @Test void shortbowBeginChecksRequirementsBeforeFiring() {
        var player = new TestPlayer();
        var bow = new SkyBlockItem(ItemType.ARTISANAL_SHORTBOW).getItemStack();
        player.setItemInMainHand(bow);
        var event = new PlayerBeginItemUseEvent(player, PlayerHand.MAIN, bow, ItemAnimation.BOW, 20);
        new ActionUseShortBow().onBegin(event);
        assertTrue(event.isCancelled());
        assertEquals(1, player.messages.size());
        assertTrue(player.messages.getFirst().contains("Combat 4"));
    }

    @Test void fullArmorSetEffectUsesOnlyPiecesUsableByTheCurrentProfile() {
        var type = ItemType.WISE_DRAGON_BOOTS;
        var original = ConfigurableSkyBlockItem.getFromID(type.name());
        var restricted = original.clone();
        restricted.addComponent(new ItemRequirementsComponent(List.of(new ItemRequirementsComponent.Requirement(
                ItemRequirementsComponent.Type.SKILL, "COMBAT", 4, null))), true);
        restricted.register();
        try {
            var player = new TestPlayer();
            var helmet = new SkyBlockItem(ItemType.WISE_DRAGON_HELMET);
            player.setHelmet(helmet.getItemStack());
            player.setChestplate(new SkyBlockItem(ItemType.WISE_DRAGON_CHESTPLATE).getItemStack());
            player.setLeggings(new SkyBlockItem(ItemType.WISE_DRAGON_LEGGINGS).getItemStack());
            player.setBoots(new SkyBlockItem(type).getItemStack());

            assertEquals(90, ArmorSetEffectDispatcher.modifyManaCost(player, 90));
            assertNull(player.getArmorSet());
            assertTrue(helmet.getLoreText(player).contains(Text.key("items.lore.armor_bonus", "Full Set Bonus", "Wise Blood", 3, 4)));

            player.getSkills().getSkills().put(SkillCategories.COMBAT, 675d);
            assertEquals(60, ArmorSetEffectDispatcher.modifyManaCost(player, 90));
            assertEquals(ArmorSetRegistry.WISE_DRAGON, player.getArmorSet());
            assertTrue(helmet.getLoreText(player).contains(Text.key("items.lore.armor_bonus", "Full Set Bonus", "Wise Blood", 4, 4)));

            player.setBoots(ItemStack.AIR);
            assertEquals(90, ArmorSetEffectDispatcher.modifyManaCost(player, 90));
        } finally {
            original.register();
        }
    }

    @Test void tieredArmorStatsFollowEquippedPiecesWithoutRetainingOldBonuses() {
        var player = new TestPlayer();
        player.setHelmet(new SkyBlockItem(ItemType.SNORKELING_HELMET).getItemStack());
        assertEquals(0, player.getStatistics().allArmorStatistics(null, null).getOverall(ItemStatistic.RESPIRATION));
        player.setChestplate(new SkyBlockItem(ItemType.SNORKELING_CHESTPLATE).getItemStack());
        assertEquals(2, player.getStatistics().allArmorStatistics(null, null).getOverall(ItemStatistic.RESPIRATION));
        player.setLeggings(new SkyBlockItem(ItemType.SNORKELING_LEGGINGS).getItemStack());
        assertEquals(5, player.getStatistics().allArmorStatistics(null, null).getOverall(ItemStatistic.RESPIRATION));
        player.setBoots(new SkyBlockItem(ItemType.SNORKELING_BOOTS).getItemStack());
        assertEquals(10, player.getStatistics().allArmorStatistics(null, null).getOverall(ItemStatistic.RESPIRATION));

        player.setHelmet(ItemStack.AIR);
        assertEquals(5, player.getStatistics().allArmorStatistics(null, null).getOverall(ItemStatistic.RESPIRATION));
        player.setBoots(ItemStack.AIR);
        assertEquals(2, player.getStatistics().allArmorStatistics(null, null).getOverall(ItemStatistic.RESPIRATION));
        player.setLeggings(ItemStack.AIR);
        assertEquals(0, player.getStatistics().allArmorStatistics(null, null).getOverall(ItemStatistic.RESPIRATION));
    }

    @Test void shortbowRequirementsShowOnlyOncePerClick() {
        var player = new TestPlayer();
        var bow = new SkyBlockItem(ItemType.ARTISANAL_SHORTBOW).getItemStack();
        player.setItemInMainHand(bow);
        var use = new PlayerUseItemEvent(player, PlayerHand.MAIN, bow, 20);
        new ActionItemAbilityRightUse().run(use);
        new ActionUseShortBow().onRightClick(use);
        assertTrue(use.isCancelled());
        assertEquals(1, player.messages.size());
        var swing = new PlayerHandAnimationEvent(player, PlayerHand.MAIN);
        new ActionItemAbilityLeftUse().run(swing);
        new ActionUseShortBow().onSwing(swing);
        assertEquals(2, player.messages.size());
    }

    @Test void passiveAbilityRequirementsFollowTheActiveProfile() {
        var player = new TestPlayer();
        var weapon = new SkyBlockItem(ItemType.HYPERION);
        weapon.getAttributeHandler().addWitherScroll(ItemType.IMPLOSION_SCROLL);
        weapon.getAttributeHandler().addWitherScroll(ItemType.SHADOW_WARP_SCROLL);
        weapon.getAttributeHandler().addWitherScroll(ItemType.WITHER_SHIELD_SCROLL);
        player.setItemInMainHand(weapon.getItemStack());
        var event = new PlayerHandAnimationEvent(player, PlayerHand.MAIN);
        var condition = RegisteredPassiveAbility.Action.<PlayerHandAnimationEvent>createDefaultCondition("WITHER_IMPACT");
        assertFalse(condition.test(event));
        var profile = player.data.toProfileDocument();
        profile.put("catacombs", "{\"level\":50,\"completedFloors\":[7]}");
        player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
        assertTrue(condition.test(event));
        assertTrue(player.messages.isEmpty());
    }

    @Test void constantStatRequirementsApplyInInventoryAndBag() {
        var player = new TestPlayer();
        var stats = player.getStatistics();
        var before = stats.allStatistics().getOverall(ItemStatistic.DAMAGE);
        var original = ConfigurableSkyBlockItem.getFromID("ARTISANAL_SHORTBOW");
        var config = original.clone();
        config.addComponent(new ConstantStatisticsComponent(), true);
        try {
            config.register();
            var item = new SkyBlockItem(ItemType.ARTISANAL_SHORTBOW);
            player.getInventory().setItemStack(12, item.getItemStack());
            stats.updateAccessoryStatistics();
            assertEquals(before, stats.allStatistics().getOverall(ItemStatistic.DAMAGE));
            player.getInventory().setItemStack(12, net.minestom.server.item.ItemStack.AIR);
            player.getAccessoryBag().getAccessoryMap().put(0, item);
            stats.updateAccessoryStatistics();
            assertEquals(before, stats.allStatistics().getOverall(ItemStatistic.DAMAGE));
            player.getSkills().getSkills().put(SkillCategories.COMBAT, 675d);
            stats.updateAccessoryStatistics();
            assertEquals(before + 40, stats.allStatistics().getOverall(ItemStatistic.DAMAGE));
        } finally {
            original.register();
        }
    }

    @Test void blockAbilitiesCheckRequirementsBeforeUsingCooldownOrActing() {
        var player = new TestPlayer();
        var original = ConfigurableSkyBlockItem.getFromID("ATOMSPLIT_KATANA");
        var config = original.clone();
        var clicks = List.of(RegisteredAbility.AbilityActivation.LEFT_CLICK_BLOCK,
                RegisteredAbility.AbilityActivation.RIGHT_CLICK_BLOCK);
        var ids = clicks.stream().map(click -> "TEST_" + click).toList();
        var triggered = new ArrayList<RegisteredAbility.AbilityActivation>();
        try {
            for (var click : clicks) {
                AbilityRegistry.register(new RegisteredAbility("TEST_" + click, "Test", (_, _) -> "", click, 40,
                        new RegisteredAbility.NoAbilityCost(), (_, _, _, _) -> triggered.add(click)));
            }
            config.addComponent(new AbilityComponent(ids), true);
            config.register();
            var weapon = new SkyBlockItem(ItemType.ATOMSPLIT_KATANA);
            player.setItemInMainHand(weapon.getItemStack());
            var instance = MinecraftServer.getInstanceManager().createInstanceContainer();
            try {
                var pos = new BlockVec(0, 1, 0);
                new ActionItemAbilityBlockLeftUse().run(new PlayerBlockBreakEvent(player, instance,
                        Block.STONE, Block.AIR, pos, BlockFace.TOP));
                new ActionItemAbilityBlockRightUse().run(new PlayerBlockInteractEvent(player, PlayerHand.MAIN,
                        instance, Block.STONE, pos, Vec.ZERO, BlockFace.TOP));
                assertTrue(triggered.isEmpty());
                assertTrue(player.getAbilityHandler().canUseAbility(weapon, 40));
                assertEquals(2, player.messages.stream().filter(line -> line.contains("Enderman Slayer 6")).count());
            } finally {
                MinecraftServer.getInstanceManager().unregisterInstance(instance);
            }
        } finally {
            original.register();
            ids.forEach(AbilityRegistry.getRegisteredAbilities()::remove);
        }
    }

    @Test void catacombsLevelRequirementUsesTheSavedProfileLevel() {
        var player = new TestPlayer();
        var sword = new SkyBlockItem(ItemType.CONJURING_SWORD);
        var requirements = sword.getComponent(ItemRequirementsComponent.class);
        assertFalse(requirements.canUse(player));
        var profile = player.data.toProfileDocument();
        profile.put("catacombs", "{\"level\":12,\"completedFloors\":[7]}");
        player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
        assertFalse(requirements.canUse(player));
        assertTrue(sword.getLoreText(player).stream().anyMatch(line -> line.plain().contains("Catacombs level 13")));
        profile.put("catacombs", "{\"level\":13,\"completedFloors\":[]}");
        player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
        assertTrue(requirements.canUse(player));
        assertFalse(new ItemRequirementsComponent.Requirement(ItemRequirementsComponent.Type.DUNGEON_SKILL,
                "OTHER", 13, "").isMet(player));
    }

    @Test void vitalityRegeneratesFromItsMaximumAndDoesNotOverspend() {
        var player = new TestPlayer();
        float max = player.getMaxVitality();
        assertEquals(100f, max);

        assertTrue(player.trySpendVitality(60f));
        assertFalse(player.trySpendVitality(50f));
        assertEquals(40f, player.getVitality());

        player.regenerateVitality();
        assertEquals(45f, player.getVitality());

        player.restoreVitality(80f);
        assertEquals(max, player.getVitality());
    }

    @Test void vitalityPoolFollowsTheStatAndResetsBetweenProfiles() {
        var player = new TestPlayer();
        var originalProfile = player.data;
        var vitalityBonus = ItemStatistics.builder()
                .withBase(ItemStatistic.VITALITY, 100d).build();
        player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                .withStatistics(vitalityBonus).withExpirationInMs(60_000).withDisplayName("Test vitality").build());
        assertEquals(200f, player.getVitality());
        assertTrue(player.trySpendVitality(50f));
        player.regenerateVitality();
        assertEquals(160f, player.getVitality());

        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        player.getStatistics().resetProfileStatistics();
        player.resetVitality();
        assertEquals(100f, player.getVitality());
        player.data = originalProfile;
        assertEquals(100f, player.getVitality());
    }

    @Test void witherImpactTeleportsAndCountsAcceptedHitsAroundTheDestination() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        var hit = new ImplosionTarget(true);
        var immune = new ImplosionTarget(false);
        var outOfRange = new ImplosionTarget(true);
        try {
            player.setInstance(world, new Pos(8.5, 65, 2.5)).join();
            assertTrue(player.trySpendVitality(60f));
            hit.setInstance(world, new Pos(8.5, 65, 17.5)).join();
            immune.setInstance(world, new Pos(8.5, 65, 10.5)).join();
            outOfRange.setInstance(world, new Pos(8.5, 65, 6)).join();

            assertTrue(AbilityRegistry.getAbility("WITHER_IMPACT").getAction()
                    .execute(player, new SkyBlockItem(ItemType.HYPERION), null, null));

            var destination = new Pos(8.5, 65, 12.5);
            assertEquals(destination, player.getPosition());
            assertEquals(40f, player.getVitality());
            assertEquals(0f, player.getAdditionalHearts());
            assertNotNull(hit.received);
            assertEquals(DamageType.MAGIC, hit.received.getType());
            assertSame(player, hit.received.getAttacker());
            assertEquals(destination, hit.received.getSourcePosition());
            assertNotNull(immune.received);
            assertNull(outOfRange.received);
            assertTrue(player.messages.stream().anyMatch(line -> line.contains("Your Implosion hit 1 ")),
                    () -> "Only accepted damage counts as a hit: " + player.messages);
        } finally {
            hit.remove();
            immune.remove();
            outOfRange.remove();
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void witherImpactRightClickRequiresAndChargesThreeHundredManaOnce() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            var origin = new Pos(8.5, 65, 2.5);
            player.setInstance(world, origin).join();
            var profile = player.data.toProfileDocument();
            profile.put("catacombs", "{\"level\":25,\"completedFloors\":[7]}");
            player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
            var blade = new SkyBlockItem(ItemType.HYPERION);
            blade.getAttributeHandler().addWitherScroll(ItemType.IMPLOSION_SCROLL);
            blade.getAttributeHandler().addWitherScroll(ItemType.SHADOW_WARP_SCROLL);
            blade.getAttributeHandler().addWitherScroll(ItemType.WITHER_SHIELD_SCROLL);
            var sword = blade.getItemStack();
            player.setItemInMainHand(sword);
            var rightClick = new ActionItemAbilityRightUse();

            player.setMana(299);
            rightClick.run(new PlayerUseItemEvent(player, PlayerHand.MAIN, sword, 20));
            assertEquals(299f, player.getMana());
            assertEquals(origin, player.getPosition());
            assertEquals(100f, player.getVitality());

            player.setMana(600);
            rightClick.run(new PlayerUseItemEvent(player, PlayerHand.MAIN, sword, 20));
            var destination = new Pos(8.5, 65, 12.5);
            assertEquals(destination, player.getPosition());
            assertEquals(300f, player.getMana());
            assertEquals(50f, player.getVitality());
            assertEquals(3, AbilityRegistry.getAbility("WITHER_IMPACT").getCooldownTicks());
        } finally {
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void ultimateWiseUsesTheCastingItemForWitherImpactCostAndLore() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            var origin = new Pos(8.5, 65, 2.5);
            player.setInstance(world, origin).join();
            var profile = player.data.toProfileDocument();
            profile.put("catacombs", "{\"level\":25,\"completedFloors\":[7]}");
            player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
            var blade = new SkyBlockItem(ItemType.HYPERION);
            blade.getAttributeHandler().addWitherScroll(ItemType.IMPLOSION_SCROLL);
            blade.getAttributeHandler().addWitherScroll(ItemType.SHADOW_WARP_SCROLL);
            blade.getAttributeHandler().addWitherScroll(ItemType.WITHER_SHIELD_SCROLL);
            player.setItemInMainHand(blade.getItemStack());
            var enchanted = blade.getItemStack().withTag(Tag.String("enchantments"), "ULTIMATE_WISE:5");
            var rightClick = new ActionItemAbilityRightUse();

            player.setMana(150);
            rightClick.run(new PlayerUseItemEvent(player, PlayerHand.OFF, enchanted, 20));
            assertEquals(origin, player.getPosition());
            assertEquals(150f, player.getMana());
            player.getSkills().getSkills().put(SkillCategories.ENCHANTING, 522_425d);

            player.setMana(149);
            rightClick.run(new PlayerUseItemEvent(player, PlayerHand.OFF, enchanted, 20));
            assertEquals(origin, player.getPosition());
            assertEquals(149f, player.getMana());

            player.setMana(150);
            rightClick.run(new PlayerUseItemEvent(player, PlayerHand.OFF, enchanted, 20));
            assertEquals(0f, player.getMana());
            assertEquals(new Pos(8.5, 65, 12.5), player.getPosition());

            var lore = new ItemLore(enchanted);
            lore.updateLore(null);
            assertTrue(lore.getStack().get(DataComponents.LORE).stream()
                    .map(PlainTextComponentSerializer.plainText()::serialize)
                    .anyMatch("Mana Cost: 150"::equals));
        } finally {
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void ultimateWiseBooksCombineForFreeAndApplyOnlyToEligibleItems() {
        var player = new TestPlayer();
        var handler = AnvilCombineRegistry.getHandler("ENCHANTED_BOOK");
        var type = EnchantmentType.ULTIMATE_WISE;
        var left = new SkyBlockItem(ItemType.ENCHANTED_BOOK);
        var right = new SkyBlockItem(ItemType.ENCHANTED_BOOK);
        left.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(type, 4));
        right.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(type, 4));
        assertTrue(handler.validateFunction().canApply(player, left, right));
        assertEquals(0, handler.costFunction().getCost(left, right, player));
        handler.combineFunction().apply(left, right);
        assertEquals(5, left.getAttributeHandler().getEnchantment(type).level());
        assertEquals(4, right.getAttributeHandler().getEnchantment(type).level());
        var lore = new ItemLore(left.getItemStack());
        lore.updateLore(player);
        var lines = lore.getStack().get(DataComponents.LORE).stream()
                .map(PlainTextComponentSerializer.plainText()::serialize).toList();
        assertTrue(lines.contains("Ultimate Wise V"));
        assertTrue(lines.contains("Apply Cost: 250 Exp Levels"));
        assertTrue(lines.contains("Requires Enchanting Level 20"));
        assertFalse(handler.validateFunction().canApply(player, left, right));
        assertFalse(handler.validateFunction().canApply(player, left, new SkyBlockItem(left.getItemStack())));

        var blade = new SkyBlockItem(ItemType.HYPERION);
        assertFalse(handler.validateFunction().canApply(player, blade, left));
        player.getSkills().getSkills().put(SkillCategories.ENCHANTING, 522_425d);
        assertFalse(handler.validateFunction().canApply(player, new SkyBlockItem(ItemType.WISE_DRAGON_CHESTPLATE), left));
        assertTrue(handler.validateFunction().canApply(player, blade, left));
        assertEquals(250, handler.costFunction().getCost(blade, left, player));
        handler.combineFunction().apply(blade, left);
        assertEquals(5, new SkyBlockItem(blade.getItemStack()).getAttributeHandler().getEnchantment(type).level());
        assertFalse(handler.validateFunction().canApply(player, blade, right));
        assertNull(type.getEnchFromTable());
    }

    @Test void ultimateWiseScalesTheManaComponentButNotSoulflow() {
        var player = new TestPlayer();
        player.getSkills().getSkills().put(SkillCategories.ENCHANTING, 522_425d);
        var soulflow = player.data.get(SkyBlockDataHandler.Data.SOULFLOW, DatapointInteger.class);
        var cost = new RegisteredAbility.AbilityManaSoulflowCost(200, 2);
        var ability = new RegisteredAbility("TEST_CAST", "Test Cast", (_, _) -> "",
                RegisteredAbility.AbilityActivation.RIGHT_CLICK, 0, cost, (_, _, _, _) -> true);

        for (int level = 1; level <= 5; level++) {
            var item = new SkyBlockItem(ItemType.VOIDEDGE_KATANA);
            item.getAttributeHandler().addEnchantment(new SkyBlockEnchantment(EnchantmentType.ULTIMATE_WISE, level));
            int discountedMana = 200 - 20 * level;
            player.setMana(discountedMana);
            soulflow.setValue(1);
            assertFalse(ability.execute(player, item));
            assertEquals(discountedMana, player.getMana());
            assertEquals(1, soulflow.getValue());

            soulflow.setValue(3);
            assertTrue(ability.execute(player, item));
            assertEquals(0, player.getMana());
            assertEquals(1, soulflow.getValue());
            assertEquals("<8>Soulflow Cost: <3>2\n<8>Mana Cost: <3>" + discountedMana, cost.getLoreDisplay(item));
        }
    }

    @Test void witherBladeWithNoScrollDoesNotCastOrAdvertiseWitherImpact() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            var origin = new Pos(8.5, 65, 2.5);
            player.setInstance(world, origin).join();
            var profile = player.data.toProfileDocument();
            profile.put("catacombs", "{\"level\":25,\"completedFloors\":[7]}");
            player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
            var blade = new SkyBlockItem(ItemType.HYPERION);
            var sword = blade.getItemStack();
            player.setItemInMainHand(sword);
            player.setMana(600);
            new ActionItemAbilityRightUse().run(new PlayerUseItemEvent(player, PlayerHand.MAIN, sword, 20));
            assertEquals(600f, player.getMana());
            assertEquals(origin, player.getPosition());
            assertEquals(100f, player.getVitality());
            assertTrue(abilityNamesInLore(sword).isEmpty());

            blade.getAttributeHandler().addWitherScroll(ItemType.IMPLOSION_SCROLL);
            blade.getAttributeHandler().addWitherScroll(ItemType.SHADOW_WARP_SCROLL);
            blade.getAttributeHandler().addWitherScroll(ItemType.WITHER_SHIELD_SCROLL);
            for (var type : List.of(ItemType.NECRON_BLADE, ItemType.HYPERION, ItemType.ASTRAEA,
                    ItemType.SCYLLA, ItemType.VALKYRIE)) {
                var alternate = new SkyBlockItem(type);
                blade.getAttributeHandler().getWitherScrolls().forEach(alternate.getAttributeHandler()::addWitherScroll);
                assertEquals(List.of("Wither Impact"), abilityNamesInLore(alternate.getItemStack()), type.name());
            }
        } finally {
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void partialWitherBladeCastsImplosionAndShieldWithoutTeleportingOrSharingCooldown() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        var target = new ImplosionTarget(true);
        try {
            var origin = new Pos(8.5, 65, 2.5);
            player.setInstance(world, origin).join();
            target.setInstance(world, origin.add(0, 0, 4)).join();
            var profile = player.data.toProfileDocument();
            profile.put("catacombs", "{\"level\":25,\"completedFloors\":[7]}");
            player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
            var blade = new SkyBlockItem(ItemType.ASTRAEA);
            blade.getAttributeHandler().addWitherScroll(ItemType.IMPLOSION_SCROLL);
            var rightClick = new ActionItemAbilityRightUse();

            player.setMana(1200);
            rightClick.run(new PlayerUseItemEvent(player, PlayerHand.MAIN, blade.getItemStack(), 20));
            assertNotNull(target.received);
            assertEquals(origin, target.received.getSourcePosition());
            assertEquals(900f, player.getMana());
            assertEquals(100f, player.getVitality());
            target.received = null;

            blade.getAttributeHandler().addWitherScroll(ItemType.WITHER_SHIELD_SCROLL);
            ItemStack sword = blade.getItemStack();
            assertEquals(List.of("Implosion", "Wither Shield"), abilityNamesInLore(sword));
            rightClick.run(new PlayerUseItemEvent(player, PlayerHand.MAIN, sword, 20));
            assertNull(target.received, "Implosion is still on cooldown");
            assertEquals(origin, player.getPosition());
            assertEquals(50f, player.getVitality());
            assertEquals(1000f, player.getAdditionalHearts());
            assertEquals(750f, player.getMana());
            rightClick.run(new PlayerUseItemEvent(player, PlayerHand.MAIN, sword, 20));
            assertEquals(750f, player.getMana());
            assertNull(target.received);
        } finally {
            target.remove();
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void shadowWarpPullsAtADistanceAndDetonatesWithoutAnotherManaDebit() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        var target = new ImplosionTarget(true);
        try {
            var origin = new Pos(8.5, 65, 2.5);
            var center = origin.add(0, 0, 10);
            player.setInstance(world, origin).join();
            target.setInstance(world, center.add(2, 0, 0)).join();
            var profile = player.data.toProfileDocument();
            profile.put("catacombs", "{\"level\":25,\"completedFloors\":[7]}");
            player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
            var blade = new SkyBlockItem(ItemType.VALKYRIE);
            blade.getAttributeHandler().addWitherScroll(ItemType.SHADOW_WARP_SCROLL);
            var click = new PlayerUseItemEvent(player, PlayerHand.MAIN, blade.getItemStack(), 20);
            var rightClick = new ActionItemAbilityRightUse();

            player.setMana(600);
            rightClick.run(click);
            assertEquals(300f, player.getMana());
            assertEquals(origin, player.getPosition());
            assertTrue(target.getVelocity().x() < 0);
            assertNull(target.received);

            rightClick.run(click);
            assertEquals(300f, player.getMana());
            assertNotNull(target.received);
            assertEquals(center, target.received.getSourcePosition());
            assertEquals(200, AbilityRegistry.getAbility("SHADOW_WARP").getCooldownTicks());
            target.received = null;
            rightClick.run(click);
            assertEquals(300f, player.getMana());
            assertNull(target.received);
        } finally {
            target.remove();
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    private static List<String> abilityNamesInLore(ItemStack stack) {
        var lore = new ItemLore(stack);
        lore.updateLore(null);
        return lore.getStack().get(DataComponents.LORE).stream()
                .filter(TranslatableComponent.class::isInstance)
                .map(TranslatableComponent.class::cast)
                .filter(line -> line.key().equals("items.lore.ability_label"))
                .map(line -> PlainTextComponentSerializer.plainText().serialize((Component) line.arguments().getFirst().value()))
                .toList();
    }

    @Test void witherScrollsPersistOnTheBladeAndRejectDuplicateOrInvalidInputs() {
        var player = new TestPlayer();
        var original = new SkyBlockItem(ItemType.HYPERION);
        String identity = UUID.randomUUID().toString();
        ((ItemAttributeUniqueTrackedID) original.getAttribute("unique-tracked-id")).setValue(identity);
        original.getAttributeHandler().setRecombobulated(true);
        var preview = new SkyBlockItem(original.getItemStack());
        var scrolls = List.of("IMPLOSION_SCROLL", "SHADOW_WARP_SCROLL", "WITHER_SHIELD_SCROLL");

        for (String id : scrolls) {
            var type = ItemType.get(id);
            assertNotNull(type, id);
            assertEquals(Rarity.EPIC, type.rarity);
            var scroll = new SkyBlockItem(type);
            var component = scroll.getComponent(AnvilCombinableComponent.class);
            assertNotNull(component, id);
            for (var blade : List.of(ItemType.NECRON_BLADE, ItemType.HYPERION, ItemType.ASTRAEA,
                    ItemType.SCYLLA, ItemType.VALKYRIE)) {
                assertTrue(component.canApply(player, new SkyBlockItem(blade), scroll), blade.name());
            }
            assertFalse(component.canApply(player, new SkyBlockItem(ItemType.DIAMOND_SWORD), scroll));
            assertFalse(component.canApply(player, preview, new SkyBlockItem(type, 2)));
            assertTrue(component.canApply(player, preview, scroll));
            component.apply(preview, scroll);
            assertFalse(component.canApply(player, preview, scroll));
        }

        var fromStack = new SkyBlockItem(preview.getItemStack());
        var reloaded = new SkyBlockItem(UnderstandableSkyBlockItem.deserialize(fromStack.toUnderstandable().serialize()));
        assertEquals(identity, reloaded.getAttributeHandler().getUniqueTrackedID());
        assertTrue(reloaded.getAttributeHandler().isRecombobulated());
        for (String id : scrolls) {
            var scroll = new SkyBlockItem(ItemType.get(id));
            var component = scroll.getComponent(AnvilCombinableComponent.class);
            assertTrue(component.canApply(player, original, scroll), "Preview must not modify its input");
            assertFalse(component.canApply(player, reloaded, scroll), "Reloaded blade already has " + id);
        }
    }

    @Test void witherScrollsStayUnstackableWhenRendered() {
        var player = new TestPlayer();
        for (var type : List.of(ItemType.IMPLOSION_SCROLL, ItemType.SHADOW_WARP_SCROLL, ItemType.WITHER_SHIELD_SCROLL)) {
            var scroll = new SkyBlockItem(type);
            var raw = scroll.getItemStack();
            assertEquals(1, raw.maxStackSize());
            assertEquals(1, new NonPlayerItemUpdater(scroll).getUpdatedItem().build().maxStackSize());
            assertEquals(1, PlayerItemUpdater.playerUpdate(player, raw).build().maxStackSize());
            for (int slot = 0; slot < 36; slot++) player.getInventory().setItemStack(slot, raw);
            assertFalse(player.canFitItem(raw));
            player.getInventory().setItemStack(35, ItemStack.AIR);
            assertTrue(player.canFitItem(raw));
        }
    }

    @Test void witherImpactStopsBeforeAHeadHeightObstruction() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            player.setInstance(world, new Pos(8.5, 65, 2.5, 0, 0)).join();
            world.setBlock(8, 66, 6, Block.STONE);

            assertTrue(AbilityRegistry.getAbility("WITHER_IMPACT").getAction()
                    .execute(player, new SkyBlockItem(ItemType.HYPERION), null, null));

            assertEquals(new Pos(8.5, 65, 5.5), player.getPosition());
        } finally {
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void witherShieldUsesCatacombsAbsorbsAcceptedDamageAndRefundsUnusedVitality() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        var cancelDamage = EventNode.type("cancel-shield-test-damage", EventFilter.ENTITY)
                .addListener(EntityDamageEvent.class, event -> {
                    if (event.getEntity() == player) event.setCancelled(true);
                });
        try {
            player.setInstance(world, new Pos(8.5, 65, 2.5)).join();
            player.joined = 0;
            player.health = 60;
            var profile = player.data.toProfileDocument();
            profile.put("catacombs", "{\"level\":25,\"completedFloors\":[]}");
            player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
            player.setAdditionalHearts(80);

            var ability = AbilityRegistry.getAbility("WITHER_IMPACT");
            var sword = new SkyBlockItem(ItemType.HYPERION);
            assertTrue(ability.getAction().execute(player, sword, null, null));
            assertEquals(50f, player.getVitality());
            assertEquals(1080f, player.getAdditionalHearts());

            MinecraftServer.getGlobalEventHandler().addChild(cancelDamage);
            assertFalse(player.damage(DamageType.MOB_ATTACK, 100));
            assertEquals(1080f, player.getAdditionalHearts());
            MinecraftServer.getGlobalEventHandler().removeChild(cancelDamage);

            assertTrue(player.damage(DamageType.MOB_ATTACK, 100));
            assertEquals(990f, player.getAdditionalHearts());
            assertEquals(60f, player.getHealth());
            player.setGolemAbsorption(0);
            assertEquals(910f, player.getAdditionalHearts());
            player.setGolemAbsorption(80);
            assertEquals(990f, player.getAdditionalHearts());

            for (int tick = 0; tick < 99; tick++) player.scheduler().processTick();
            assertEquals(990f, player.getAdditionalHearts());
            player.scheduler().processTick();
            assertEquals(80f, player.getAdditionalHearts());
            assertEquals(95.5f, player.getVitality(), 0.001f);
            assertEquals(60f, player.getHealth());
        } finally {
            MinecraftServer.getGlobalEventHandler().removeChild(cancelDamage);
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void healingWandsUseVitalityAndHealEachSecondForTheirOwnDuration() throws Exception {
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            verifyHealingWand(world, ItemType.WAND_OF_HEALING, "Small Heal", 60, 5, 5);
            verifyHealingWand(world, ItemType.WAND_OF_MENDING, "Medium Heal", 80, 5, 200);
            verifyHealingWand(world, ItemType.WAND_OF_RESTORATION, "Big Heal", 100, 6, 20_000);
            verifyHealingWand(world, ItemType.WAND_OF_ATONEMENT, "Huge Heal", 120, 6, 100_000);
        } finally {
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void powerOrbsHaveRegisteredAbilitiesRequirementsAndCombinedCosts() {
        var player = new TestPlayer();
        ItemType[] orbs = {
                ItemType.RADIANT_POWER_ORB,
                ItemType.MANA_FLUX_POWER_ORB,
                ItemType.OVERFLUX_POWER_ORB,
                ItemType.PLASMAFLUX_POWER_ORB
        };
        int[] levels = {2, 4, 6, 7};
        try {
            assertTrue(player.trySpendVitality(51));
            for (int index = 0; index < orbs.length; index++) {
                var item = new SkyBlockItem(orbs[index]);
                assertTrue(item.hasComponent(AbilityComponent.class));
                assertTrue(item.hasComponent(ItemRequirementsComponent.class));
                var ability = AbilityRegistry.getAbility(orbs[index].name());
                assertNotNull(ability);
                String description = ability.getDescription().apply(null, item);
                assertTrue(description.contains("Place an orb for <a>1m"));
                assertTrue(description.contains("Health Regen"));
                assertInstanceOf(RegisteredAbility.AbilityPowerOrbCost.class, ability.getCost());
                assertEquals("SVEN_PACKMASTER", item.getComponent(ItemRequirementsComponent.class)
                        .getRequirements().getFirst().category());
                assertEquals(levels[index], item.getComponent(ItemRequirementsComponent.class)
                        .getRequirements().getFirst().level());
            }

            var cost = AbilityRegistry.getAbility(ItemType.RADIANT_POWER_ORB.name()).getCost();
            player.setMana(49);
            assertFalse(cost.canUse(player));
            player.setMana(50);
            assertFalse(cost.canUse(player));
            player.restoreVitality(1);
            assertTrue(cost.canUse(player));
        } finally {
            player.remove();
        }
    }

    @Test void powerOrbCastConsumesBothResourcesAndHealsOnlyFiveNearestPlayers() {
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        var players = new TestPlayer[6];
        try {
            for (int index = 0; index < players.length; index++) {
                players[index] = new TestPlayer();
                players[index].joined = 0;
                players[index].health = 10;
                players[index].setMana(100);
                players[index].setInstance(world, new Pos(index, 65, 0)).join();
            }

            var owner = players[0];
            var ability = AbilityRegistry.getAbility(ItemType.RADIANT_POWER_ORB.name());
            assertTrue(ability.execute(owner, new SkyBlockItem(ItemType.RADIANT_POWER_ORB)));
            assertEquals(1, world.getEntities().stream()
                    .filter(entity -> entity.getEntityType() == net.minestom.server.entity.EntityType.ARMOR_STAND)
                    .count());
            assertEquals(50f, owner.getMana());
            assertEquals(50f, owner.getVitality());
            tickPlayer(owner, 1);
            assertEquals(40f, owner.getHealth());
            assertEquals(25f, players[1].getHealth());
            assertEquals(25f, players[3].getHealth());
            assertEquals(25f, players[4].getHealth());
            assertEquals(10f, players[5].getHealth());
        } finally {
            for (TestPlayer player : players) if (player != null) player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void powerOrbIsAnchoredAtCastPositionAndExpiresAfterOneMinute() {
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        var owner = new TestPlayer();
        var ally = new TestPlayer();
        try {
            owner.joined = 0;
            ally.joined = 0;
            owner.health = 10;
            ally.health = 10;
            owner.setMana(100);
            owner.setInstance(world, new Pos(0, 65, 0)).join();
            ally.setInstance(world, new Pos(25, 65, 0)).join();

            assertTrue(AbilityRegistry.getAbility(ItemType.RADIANT_POWER_ORB.name())
                    .execute(owner, new SkyBlockItem(ItemType.RADIANT_POWER_ORB)));
            tickPlayer(owner, 1);
            owner.teleport(new Pos(100, 65, 0)).join();
            ally.teleport(new Pos(1, 65, 0)).join();
            tickPlayer(owner, 20);
            assertEquals(25f, ally.getHealth());

            ally.setHealth(10);
            ally.teleport(new Pos(101, 65, 0)).join();
            tickPlayer(owner, 20);
            assertEquals(10f, ally.getHealth());

            owner.teleport(new Pos(100, 65, 0)).join();
            ally.teleport(new Pos(1, 65, 0)).join();
            tickPlayer(owner, 1_200);
            ally.setHealth(10);
            tickPlayer(owner, 20);
            assertEquals(10f, ally.getHealth());
        } finally {
            owner.remove();
            ally.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void overlappingPowerOrbsApplyOnlyTheStrongestBuff() {
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        var radiantOwner = new TestPlayer();
        var plasmaOwner = new TestPlayer();
        try {
            radiantOwner.joined = 0;
            plasmaOwner.joined = 0;
            radiantOwner.health = 10;
            plasmaOwner.health = 10;
            radiantOwner.setMana(100);
            plasmaOwner.setMana(100);
            radiantOwner.setInstance(world, new Pos(0, 65, 0)).join();
            plasmaOwner.setInstance(world, new Pos(1, 65, 0)).join();

            assertTrue(AbilityRegistry.getAbility(ItemType.RADIANT_POWER_ORB.name())
                    .execute(radiantOwner, new SkyBlockItem(ItemType.RADIANT_POWER_ORB)));
            assertTrue(AbilityRegistry.getAbility(ItemType.PLASMAFLUX_POWER_ORB.name())
                    .execute(plasmaOwner, new SkyBlockItem(ItemType.PLASMAFLUX_POWER_ORB)));
            radiantOwner.setHealth(10);
            plasmaOwner.setHealth(10);
            tickPlayer(radiantOwner, 20);
            tickPlayer(plasmaOwner, 20);

            assertEquals(40f, radiantOwner.getHealth());
            assertEquals(70f, plasmaOwner.getHealth());
        } finally {
            radiantOwner.remove();
            plasmaOwner.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    private static void verifyHealingWand(net.minestom.server.instance.Instance world, ItemType type,
                                          String name, int healing, int seconds, int requiredXp) throws Exception {
        var player = new TestPlayer();
        try {
            player.setInstance(world, new Pos(8.5, 65, 2.5)).join();
            prepareHealingWandPlayer(player);
            var wand = new SkyBlockItem(type);
            var lore = wand.getLoreText(player);
            assertEquals(List.of(name), abilityNamesInLore(wand.getItemStack()));
            var updated = new ItemLore(wand.getItemStack());
            updated.updateLore(player);
            assertTrue(updated.getStack().get(DataComponents.LORE).stream()
                    .filter(TranslatableComponent.class::isInstance)
                    .map(TranslatableComponent.class::cast)
                    .anyMatch(line -> line.key().equals("items.lore.ability_cooldown")));
            assertTrue(lore.stream().map(Text::plain).anyMatch(line -> line.contains("Vitality Cost:") && line.contains("25")));
            assertTrue(lore.stream().map(Text::plain).noneMatch(line -> line.contains("Mana Cost:")));
            var action = new ActionItemAbilityRightUse();
            var click = new PlayerUseItemEvent(player, PlayerHand.MAIN, wand.getItemStack(), 0);
            player.getSlayerData().progress(SlayerType.REVENANT_HORROR).setXp(requiredXp - 1);
            action.run(click);
            assertEquals(100f, player.getVitality());
            assertEquals(10f, player.getHealth());
            player.getSlayerData().progress(SlayerType.REVENANT_HORROR).setXp(requiredXp);
            action.run(click);
            assertEquals(75f, player.getVitality());
            assertEquals(0f, player.getMana());
            assertEquals(10f + healing, player.getHealth());
            assertTrue(player.getAbilityHandler().getRemainingCooldown(wand, 20) > 0);
            action.run(click);
            assertEquals(75f, player.getVitality());
            for (int second = 1; second < seconds; second++) {
                tickPlayer(player, 19);
                assertEquals(10f + healing * second, player.getHealth());
                tickPlayer(player, 1);
                assertEquals(10f + healing * (second + 1), player.getHealth());
            }
            tickPlayer(player, 20);
            assertEquals(10f + healing * seconds, player.getHealth());
        } finally {
            player.remove();
        }
    }

    @Test void healingWandsDoNotStackAndCannotHealAfterProfileReset() throws Exception {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            player.setInstance(world, new Pos(8.5, 65, 2.5)).join();
            prepareHealingWandPlayer(player);
            player.getSlayerData().progress(SlayerType.REVENANT_HORROR).setXp(100_000);
            var action = new ActionItemAbilityRightUse();
            var small = new PlayerUseItemEvent(player, PlayerHand.MAIN, new SkyBlockItem(ItemType.WAND_OF_HEALING).getItemStack(), 0);
            var huge = new PlayerUseItemEvent(player, PlayerHand.MAIN, new SkyBlockItem(ItemType.WAND_OF_ATONEMENT).getItemStack(), 0);
            assertTrue(player.trySpendVitality(76));
            action.run(small);
            tickPlayer(player, 20);
            assertEquals(24f, player.getVitality());
            assertEquals(10f, player.getHealth());

            player.restoreVitality(76);
            action.run(small);
            tickPlayer(player, 19);
            assertEquals(70f, player.getHealth());
            action.run(huge);
            assertEquals(50f, player.getVitality());
            assertEquals(190f, player.getHealth());
            tickPlayer(player, 1);
            assertEquals(190f, player.getHealth());
            tickPlayer(player, 19);
            assertEquals(310f, player.getHealth());
            player.setHealth(player.getMaxHealth() - 1);
            tickPlayer(player, 20);
            assertEquals(player.getMaxHealth(), player.getHealth());

            player.resetVitality();
            player.setHealth(10);
            tickPlayer(player, 20);
            assertEquals(10f, player.getHealth());
        } finally {
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    private static void prepareHealingWandPlayer(TestPlayer player) {
        player.joined = 0;
        player.health = 10;
        player.setMana(0);
        player.getStatistics().boostStatistic(TemporaryStatistic.builder()
                .withStatistics(ItemStatistics.builder().withBase(ItemStatistic.HEALTH, 900D).build())
                .withExpirationInMs(60_000).withDisplayName("Healing wand test health").build());
    }

    private static void tickPlayer(TestPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) player.scheduler().processTick();
    }

    @Test void witherShieldCleanupDoesNotRemoveOtherAbsorptionOrExpireTheNextShield() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            player.setInstance(world, new Pos(8.5, 65, 2.5)).join();
            player.setAdditionalHearts(40);
            var ability = AbilityRegistry.getAbility("WITHER_IMPACT");
            var sword = new SkyBlockItem(ItemType.HYPERION);
            assertTrue(ability.getAction().execute(player, sword, null, null));
            assertEquals(640f, player.getAdditionalHearts());
            for (int tick = 0; tick < 60; tick++) player.scheduler().processTick();

            new SkyBlockDomain().cleanup(player);
            assertEquals(40f, player.getAdditionalHearts());
            assertEquals(50f, player.getVitality());
            player.resetVitality();
            assertTrue(ability.getAction().execute(player, sword, null, null));
            for (int tick = 0; tick < 40; tick++) player.scheduler().processTick();
            assertEquals(640f, player.getAdditionalHearts());
            assertEquals(50f, player.getVitality());
        } finally {
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void witherShieldDoesNotRefundConsumedAbsorptionOrReduceDamageAfterExpiry() {
        var player = new TestPlayer();
        var world = MinecraftServer.getInstanceManager().createInstanceContainer();
        try {
            player.setInstance(world, new Pos(8.5, 65, 2.5)).join();
            player.joined = 0;
            player.health = 100;
            assertTrue(player.activateWitherShield());

            assertTrue(player.damage(DamageType.MOB_ATTACK, 680));
            assertEquals(0f, player.getAdditionalHearts());
            assertEquals(88f, player.getHealth(), 0.001f);

            for (int tick = 0; tick < 100; tick++) player.scheduler().processTick();
            assertEquals(50f, player.getVitality());
            assertEquals(88f, player.getHealth(), 0.001f);
            assertTrue(player.damage(DamageType.MOB_ATTACK, 10));
            assertEquals(78f, player.getHealth(), 0.001f);
        } finally {
            player.remove();
            MinecraftServer.getInstanceManager().unregisterInstance(world);
        }
    }

    @Test void dungeonFloorRequirementSurvivesReloadAndIsIsolatedBetweenProfiles() {
        var player = new TestPlayer();
        var weapon = new SkyBlockItem(ItemType.ASTRAEA);
        var requirements = weapon.getComponent(ItemRequirementsComponent.class);
        var profile = player.data.toProfileDocument();
        profile.put("catacombs", "{\"level\":50,\"completedFloors\":[6]}");
        player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
        assertFalse(requirements.ensureCanUse(player));
        assertTrue(player.messages.getLast().contains("Catacombs floor 7 completion"));
        assertTrue(weapon.getLoreText(player).stream().anyMatch(line -> line.plain().contains("Catacombs floor 7 completion")));
        profile.put("catacombs", "{\"level\":50,\"completedFloors\":[7]}");
        player.data = SkyBlockDataHandler.createFromProfileOnly(profile);
        var saved = player.data.toProfileDocument();
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        assertFalse(requirements.canUse(player));
        player.data = SkyBlockDataHandler.createFromProfileOnly(saved);
        assertTrue(requirements.canUse(player));
        assertFalse(weapon.getLoreText(player).stream().anyMatch(line -> line.plain().contains("Catacombs floor 7 completion")));
    }

    @Test void pendingRequirementStaysVisibleAndBlocksUseAfterOtherRequirementsPass() {
        var player = new TestPlayer();
        var wand = new SkyBlockItem(ItemType.HOLLOW_WAND);
        player.getSkills().getSkills().put(SkillCategories.COMBAT, 100000000d);
        var requirements = wand.getComponent(ItemRequirementsComponent.class);
        assertTrue(requirements.getRequirements().getFirst().isMet(player));
        assertFalse(requirements.ensureCanUse(player));
        assertTrue(player.messages.getLast().contains("kuudra_tier=NONE"));
        var lore = wand.getLoreText(player);
        assertTrue(lore.stream().anyMatch(line -> line.plain().contains("kuudra_tier=NONE")));
        assertFalse(lore.stream().anyMatch(line -> line.plain().contains("Combat 22")));
        var gauntlet = new SkyBlockItem(ItemType.GEMSTONE_GAUNTLET);
        player.setItemInMainHand(gauntlet.getItemStack());
        assertEquals(0, player.getStatistics().mainHandStatistics(null, null).getOverall(ItemStatistic.DAMAGE));
    }

    @Test void malformedRequirementsCannotBeDroppedOrDefaultToLevelZero() {
        for (var entry : List.of(Map.of("type", "MISSING"), Map.of("type", "SKILL", "skill", "COMBAT"),
                Map.of("type", "SLAYER", "level", 2), Map.of("type", "DUNGEON_TIER"))) {
            var parsed = ItemConfigParser.parseItem(Map.of("id", "INVALID_REQUIREMENT", "components",
                    List.of(Map.of("id", "ITEM_REQUIREMENTS", "requirements", List.of(entry)))));
            assertNull(parsed, entry.toString());
        }
    }

    @Test void slayerRequirementChecksTheCorrectSlayerOnTheCurrentProfile() {
        var player = new TestPlayer();
        var weapon = new SkyBlockItem(ItemType.ATOMSPLIT_KATANA);
        var requirements = weapon.getComponent(ItemRequirementsComponent.class);
        assertFalse(requirements.canUse(player));
        player.getSlayerData().progress(SlayerType.REVENANT_HORROR).setXp(1000000);
        assertFalse(requirements.canUse(player));
        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(19999);
        assertFalse(requirements.canUse(player));
        assertTrue(weapon.getLoreText(player).stream().anyMatch(line -> line.plain().contains("Enderman Slayer 6")));
        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(20000);
        assertTrue(requirements.canUse(player));
        assertFalse(weapon.getLoreText(player).stream().anyMatch(line -> line.plain().contains("Enderman Slayer 6")));
        assertEquals("Enderman Slayer 6", requirements.getRequirements().getFirst().display());
        var original = player.data;
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        assertFalse(requirements.canUse(player));
        player.data = original;
        assertTrue(requirements.canUse(player));
    }

    @Test void unusableSlayerWeaponsDoNotGrantHeldStatistics() {
        var player = new TestPlayer();
        var weapon = new SkyBlockItem(ItemType.ATOMSPLIT_KATANA);
        player.setItemInMainHand(weapon.getItemStack());
        assertEquals(0, player.getStatistics().mainHandStatistics(null, null).getOverall(ItemStatistic.DAMAGE));
        player.getSlayerData().progress(SlayerType.VOIDGLOOM_SERAPH).setXp(20000);
        assertTrue(player.getStatistics().mainHandStatistics(null, null).getOverall(ItemStatistic.DAMAGE) > 0);
    }

    @Test void selectingAndRemovingOnePetDoesNotAffectAnotherPetOfTheSameType() {
        var pets = new DatapointPetData.UserPetData();
        var first = new SkyBlockItem(ItemType.BEE_PET);
        var second = new SkyBlockItem(ItemType.BEE_PET);
        second.getAttributeHandler().setRarity(Rarity.EPIC);
        second.getAttributeHandler().getPetData().setLevel(50, Rarity.EPIC);
        pets.addPet(first);
        pets.addPet(second);
        pets.setEnabled(second, true);
        assertSame(second, pets.getEnabledPet());
        pets.removePet(first);
        assertSame(second, pets.getEnabledPet());
        assertEquals(1, pets.getPetsMap().size());
        assertTrue(pets.isActive(second));
        assertFalse(pets.isActive(first));
        pets.removePet(second);
        assertNull(pets.getEnabledPet());
        assertTrue(pets.getPetsMap().isEmpty());
    }

    @Test void identicalPetsStaySeparateWhenSavedAndLoaded() {
        var source = new DatapointPetData("pets");
        var first = new SkyBlockItem(ItemType.BEE_PET);
        var second = new SkyBlockItem(ItemType.BEE_PET);
        source.getValue().addPet(first);
        source.getValue().addPet(second);
        source.getValue().setEnabled(second, true);
        assertNotEquals(first.getAttributeHandler().getUniqueTrackedID(), second.getAttributeHandler().getUniqueTrackedID());
        var restored = new DatapointPetData("pets");
        restored.deserializeValue(source.getSerializedValue());
        assertEquals(2, restored.getValue().getPetsMap().size());
        assertEquals(second.getAttributeHandler().getUniqueTrackedID(),
                restored.getValue().getEnabledPet().getAttributeHandler().getUniqueTrackedID());
    }

    @Test void hermitCrabTreasureBonusWorksAndDoesNotStackOrSurvivePetRemoval() {
        var player = new TestPlayer();
        double inactive = player.getStatistics().allStatistics().getOverall(ItemStatistic.FISHING_SPEED);
        var pet = new SkyBlockItem(ItemType.HERMIT_CRAB_PET);
        pet.getAttributeHandler().setRarity(Rarity.COMMON);
        pet.getAttributeHandler().getPetData().setLevel(100, Rarity.COMMON);
        player.getPetData().addPet(pet);
        player.getPetData().setEnabled(pet, true);
        double before = player.getStatistics().allStatistics().getOverall(ItemStatistic.FISHING_SPEED);
        var treasure = new CatchPayload.Item("RAW_FISH", 1, 10, true);
        player.getPetData().dispatch(new PetEvent.FishCaught(player, null, treasure, null));
        assertEquals(before + 20, player.getStatistics().allStatistics().getOverall(ItemStatistic.FISHING_SPEED));
        player.getPetData().dispatch(new PetEvent.FishCaught(player, null, treasure, null));
        assertEquals(before + 20, player.getStatistics().allStatistics().getOverall(ItemStatistic.FISHING_SPEED));
        player.getPetData().removePet(pet);
        assertEquals(inactive, player.getStatistics().allStatistics().getOverall(ItemStatistic.FISHING_SPEED));
    }

    @Test void profileEquipmentSlotsAcceptTheirOwnTypeAndRemoveStatsOnUnequip() {
        var player = new TestPlayer();
        var inventory = player.getInventory();
        var types = List.of(ItemType.ENDER_NECKLACE, ItemType.ENDER_CLOAK, ItemType.ENDER_BELT, ItemType.ENDER_GAUNTLET);
        int[] slots = {10, 19, 28, 37};
        var navigator = ViewNavigator.get(player);
        player.openView(new GUISkyBlockProfile());
        try {
            double defense = player.getStatistics().allNonPetStatistics(null, null).getOverall(ItemStatistic.DEFENSE);
            for (int i = 0; i < slots.length; i++) {
                var wrong = new SkyBlockItem(types.get((i + 1) % slots.length)).getItemStack();
                inventory.setCursorItem(wrong);
                var session = navigator.getCurrentSession();
                session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slots[i])));
                assertEquals(wrong, inventory.getCursorItem());
                assertTrue(LoadoutManager.currentEquipment(player, i).isAir());

                var correct = new SkyBlockItem(types.get(i)).getItemStack();
                inventory.setCursorItem(correct);
                session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slots[i])));
                assertEquals(types.get(i), LoadoutManager.currentEquipment(player, i).getAttributeHandler().getPotentialType());
                assertTrue(inventory.getCursorItem().isAir());
                assertEquals(defense + 10 * (i + 1), player.getStatistics().allNonPetStatistics(null, null)
                        .getOverall(ItemStatistic.DEFENSE), 0.001);
            }

            var stored = player.data.get(SkyBlockDataHandler.Data.INVENTORY, DatapointInventory.class);
            var restored = new DatapointInventory("inventory");
            restored.deserializeValue(stored.getSerializedValue());
            var gear = restored.getValue();
            assertEquals(types, List.of(gear.getNecklace(), gear.getCloak(), gear.getBelt(), gear.getGloves()).stream()
                    .map(SkyBlockItem::new).map(item -> item.getAttributeHandler().getPotentialType()).toList());

            for (int i = 0; i < slots.length; i++) {
                var session = navigator.getCurrentSession();
                session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slots[i])));
                assertTrue(LoadoutManager.currentEquipment(player, i).isAir());
                assertEquals(1, player.getAmountInInventory(types.get(i)));
                assertEquals(defense + 10 * (slots.length - i - 1), player.getStatistics().allNonPetStatistics(null, null)
                        .getOverall(ItemStatistic.DEFENSE), 0.001);
            }
            assertEquals(ItemType.ENDER_NECKLACE,
                    new SkyBlockItem(inventory.getItemStack(player.getHeldSlot())).getAttributeHandler().getPotentialType());
            assertTrue(player.getStatistics().statisticModifiers().stream()
                    .noneMatch(modifier -> modifier.sourceType() == StatisticSourceType.HELD_ITEM));
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test void wardrobeSwitchRestoresEachPieceToItsOwnSet() {
        var player = new TestPlayer();
        var navigator = ViewNavigator.get(player);
        var wardrobe = player.data.get(SkyBlockDataHandler.Data.WARDROBE, DatapointWardrobe.class);
        var first = new SkyBlockItem(ItemType.FARM_SUIT_HELMET);
        var second = new SkyBlockItem(ItemType.SNORKELING_HELMET);
        String firstId = UUID.randomUUID().toString();
        String secondId = UUID.randomUUID().toString();
        ((ItemAttributeUniqueTrackedID) first.getAttribute("unique-tracked-id")).setValue(firstId);
        ((ItemAttributeUniqueTrackedID) second.getAttribute("unique-tracked-id")).setValue(secondId);
        player.setBoots(new SkyBlockItem(ItemType.FARM_SUIT_BOOTS).getItemStack());
        player.openView(new GUIWardrobe());
        try {
            player.getInventory().setCursorItem(first.getItemStack());
            clickWardrobe(navigator, player, 0);
            assertTrue(player.getInventory().getCursorItem().isAir());
            player.getInventory().setCursorItem(second.getItemStack());
            clickWardrobe(navigator, player, 1);
            assertTrue(player.getInventory().getCursorItem().isAir());

            clickWardrobe(navigator, player, 36);
            assertEquals(firstId, player.getArmor()[0].getAttributeHandler().getUniqueTrackedID());
            assertTrue(player.getBoots().isAir());
            assertEquals(1, player.getAmountInInventory(ItemType.FARM_SUIT_BOOTS));
            clickWardrobe(navigator, player, 37);
            assertEquals(secondId, player.getArmor()[0].getAttributeHandler().getUniqueTrackedID());
            assertEquals(1, wardrobe.getValue().getEquippedSlot());
            assertFalse(wardrobe.getValue().getSets()[0].isEmpty());
            assertEquals(firstId, wardrobe.getValue().getSets()[0].getPieces()[0].getAttributeHandler().getUniqueTrackedID());
            assertTrue(wardrobe.getValue().getSets()[1].isEmpty());

            clickWardrobe(navigator, player, 36);
            assertEquals(firstId, player.getArmor()[0].getAttributeHandler().getUniqueTrackedID());
            clickWardrobe(navigator, player, 36);
            assertTrue(player.getHelmet().isAir());

            var restored = new DatapointWardrobe("wardrobe");
            restored.deserializeValue(wardrobe.getSerializedValue());
            assertEquals(-1, restored.getValue().getEquippedSlot());
            assertEquals(firstId, restored.getValue().getSets()[0].getPieces()[0].getAttributeHandler().getUniqueTrackedID());
            assertEquals(secondId, restored.getValue().getSets()[1].getPieces()[0].getAttributeHandler().getUniqueTrackedID());
            assertEquals(0, player.getAmountInInventory(ItemType.FARM_SUIT_HELMET));
            assertEquals(0, player.getAmountInInventory(ItemType.SNORKELING_HELMET));
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test void loadoutEquipmentMovesOriginalsAndRemovesOldStats() {
        var player = new TestPlayer();
        var navigator = ViewNavigator.get(player);
        var data = LoadoutManager.data(player);
        var first = new SkyBlockItem(ItemType.ENDER_NECKLACE);
        var second = new SkyBlockItem(ItemType.MITHRIL_NECKLACE);
        var manual = new SkyBlockItem(ItemType.ENDER_CLOAK);
        var manualNecklace = new SkyBlockItem(ItemType.ENDER_NECKLACE);
        String firstId = UUID.randomUUID().toString();
        String secondId = UUID.randomUUID().toString();
        ((ItemAttributeUniqueTrackedID) first.getAttribute("unique-tracked-id")).setValue(firstId);
        ((ItemAttributeUniqueTrackedID) second.getAttribute("unique-tracked-id")).setValue(secondId);
        data.getEquipmentSets()[0].getPieces()[0] = first;
        data.getEquipmentSets()[1].getPieces()[0] = second;
        try {
            player.openView(new GUISkyBlockProfile());
            player.getInventory().setCursorItem(manual.getItemStack());
            clickWardrobe(navigator, player, 19);
            double defense = player.getStatistics().allNonPetStatistics(null, null).getOverall(ItemStatistic.DEFENSE);
            player.getInventory().setCursorItem(manualNecklace.getItemStack());
            clickWardrobe(navigator, player, 10);
            player.openView(new GUIEquipmentSets(0, 0));
            clickWardrobe(navigator, player, 36);
            player.openView(new GUIEquipmentSets(1, 0));
            clickWardrobe(navigator, player, 37);

            assertTrue(LoadoutManager.equip(player, 0));
            assertNull(data.getEquipmentSets()[0].getPieces()[0]);
            assertEquals(firstId, LoadoutManager.currentEquipment(player, 0).getAttributeHandler().getUniqueTrackedID());
            assertEquals(ItemType.ENDER_CLOAK, LoadoutManager.currentEquipment(player, 1).getAttributeHandler().getPotentialType());
            assertEquals(1, player.getAmountInInventory(ItemType.ENDER_NECKLACE));
            assertEquals(defense + 10, player.getStatistics().allNonPetStatistics(null, null)
                    .getOverall(ItemStatistic.DEFENSE), 0.001);
            assertTrue(LoadoutManager.equip(player, 1));
            assertNull(data.getEquipmentSets()[1].getPieces()[0]);
            assertEquals(secondId, LoadoutManager.currentEquipment(player, 0).getAttributeHandler().getUniqueTrackedID());
            assertEquals(firstId, data.getEquipmentSets()[0].getPieces()[0].getAttributeHandler().getUniqueTrackedID());
            assertEquals(defense, player.getStatistics().allNonPetStatistics(null, null)
                    .getOverall(ItemStatistic.DEFENSE), 0.001);
            assertTrue(LoadoutManager.equip(player, 0));
            assertTrue(LoadoutManager.equip(player, 0));
            assertEquals(secondId, data.getEquipmentSets()[1].getPieces()[0].getAttributeHandler().getUniqueTrackedID());

            var stored = player.data.get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class);
            var restored = new DatapointLoadouts("loadouts");
            restored.deserializeValue(stored.getSerializedValue());
            stored.setValue(restored.getValue());
            assertTrue(LoadoutManager.equip(player, 1));
            assertEquals(firstId, restored.getValue().getEquipmentSets()[0].getPieces()[0]
                    .getAttributeHandler().getUniqueTrackedID());
            assertTrue(LoadoutManager.equip(player, 0));

            player.openView(new GUISkyBlockProfile());
            clickWardrobe(navigator, player, 10);
            assertTrue(LoadoutManager.currentEquipment(player, 0).isAir());
            assertEquals(2, player.getAmountInInventory(ItemType.ENDER_NECKLACE));
            assertEquals(defense, player.getStatistics().allNonPetStatistics(null, null)
                    .getOverall(ItemStatistic.DEFENSE), 0.001);
            assertFalse(LoadoutManager.equip(player, 0));
            assertTrue(LoadoutManager.currentEquipment(player, 0).isAir());
            assertTrue(LoadoutManager.equip(player, 1));
            assertNull(restored.getValue().getEquipmentSets()[0].getPieces()[0]);
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test void legacyLoadoutEquipmentSnapshotDoesNotCreateAnItem() {
        var player = new TestPlayer();
        var stored = player.data.get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class);
        var loadout = stored.getValue().getLoadouts()[0];
        loadout.getEquipment()[0] = new SkyBlockItem(ItemType.ENDER_NECKLACE);
        loadout.setTuning("SPEED", 1);
        var restored = new DatapointLoadouts("loadouts");
        restored.deserializeValue(stored.getSerializedValue());
        stored.setValue(restored.getValue());

        assertTrue(LoadoutManager.equip(player, 0));
        assertTrue(LoadoutManager.currentEquipment(player, 0).isAir());
        assertEquals(0, player.getAmountInInventory(ItemType.ENDER_NECKLACE));
    }

    @Test void wardrobeRejectsEquipmentThatUsesAPlayerHead() {
        var player = new TestPlayer();
        var navigator = ViewNavigator.get(player);
        var wardrobe = player.data.get(SkyBlockDataHandler.Data.WARDROBE, DatapointWardrobe.class).getValue();
        var necklace = new SkyBlockItem(ItemType.ENDER_NECKLACE).getItemStack();
        player.openView(new GUIWardrobe());
        try {
            player.getInventory().setCursorItem(necklace);
            clickWardrobe(navigator, player, 0);
            assertEquals(necklace, player.getInventory().getCursorItem());
            assertTrue(wardrobe.getSets()[0].isEmpty());
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test void loadoutArmorMovesTheSelectedWardrobeSetWithoutCopying() {
        var player = new TestPlayer();
        var navigator = ViewNavigator.get(player);
        var wardrobe = player.data.get(SkyBlockDataHandler.Data.WARDROBE, DatapointWardrobe.class).getValue();
        var first = new SkyBlockItem(ItemType.FARM_SUIT_HELMET);
        var second = new SkyBlockItem(ItemType.SNORKELING_HELMET);
        wardrobe.getSets()[0].getPieces()[0] = first;
        wardrobe.getSets()[1].getPieces()[0] = second;
        var data = LoadoutManager.data(player);
        try {
            player.openView(new GUIWardrobe(0));
            clickWardrobe(navigator, player, 36);
            player.openView(new GUIWardrobe(1));
            clickWardrobe(navigator, player, 37);

            assertTrue(LoadoutManager.equip(player, 0));
            assertEquals(0, wardrobe.getEquippedSlot());
            assertEquals(first.getItemStack(), player.getHelmet());
            assertTrue(wardrobe.getSets()[0].isEmpty());
            assertTrue(LoadoutManager.equip(player, 1));
            assertEquals(1, wardrobe.getEquippedSlot());
            assertEquals(second.getItemStack(), player.getHelmet());
            assertEquals(first.getItemStack(), wardrobe.getSets()[0].getPieces()[0].getItemStack());
            assertTrue(wardrobe.getSets()[1].isEmpty());
            assertTrue(LoadoutManager.equip(player, 0));
            assertTrue(LoadoutManager.equip(player, 0));
            assertEquals(first.getItemStack(), player.getHelmet());
            assertTrue(wardrobe.getSets()[0].isEmpty());
            assertEquals(second.getItemStack(), wardrobe.getSets()[1].getPieces()[0].getItemStack());
            assertEquals(0, player.getAmountInInventory(ItemType.FARM_SUIT_HELMET));
            assertEquals(0, player.getAmountInInventory(ItemType.SNORKELING_HELMET));

            var restored = new DatapointLoadouts("loadouts");
            restored.deserializeValue(player.data.get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class)
                    .getSerializedValue());
            assertEquals(0, restored.getValue().getLoadouts()[0].getArmorSet());
            assertEquals(1, restored.getValue().getLoadouts()[1].getArmorSet());
            assertNull(restored.getValue().getLoadouts()[0].getArmor()[0]);

            player.openView(new GUIWardrobe(1));
            clickWardrobe(navigator, player, 50);
            assertEquals(-1, data.getLoadouts()[1].getArmorSet());
            data.getLoadouts()[1].setTuning("SPEED", 1);
            assertTrue(LoadoutManager.equip(player, 1));
            assertEquals(0, wardrobe.getEquippedSlot());
            assertEquals(first.getItemStack(), player.getHelmet());
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test void closingWardrobeDoesNotReplaceNewlyWornArmorWithThePreview() {
        var player = new TestPlayer();
        var wardrobe = player.data.get(SkyBlockDataHandler.Data.WARDROBE, DatapointWardrobe.class).getValue();
        wardrobe.setEquippedSlot(0);
        player.setHelmet(new SkyBlockItem(ItemType.FARM_SUIT_HELMET).getItemStack());
        player.openView(new GUIWardrobe());
        try {
            var replacement = new SkyBlockItem(ItemType.SNORKELING_HELMET).getItemStack();
            player.setHelmet(replacement);
            ViewNavigator.get(player).getCurrentSession().close(ViewSession.CloseReason.PLAYER_EXITED);
            assertEquals(replacement, player.getHelmet());
            assertEquals(0, wardrobe.getEquippedSlot());
            assertTrue(wardrobe.getSets()[0].isEmpty());
        } finally {
            ViewNavigator.remove(player);
        }
    }

    private static void clickWardrobe(ViewNavigator navigator, TestPlayer player, int slot) {
        var session = navigator.getCurrentSession();
        session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(slot)));
    }

    @Test void jadeDragonApexPredatorOnlyAddsSweepWhileActiveAtLegendary() {
        var player = new TestPlayer();
        var pet = new SkyBlockItem(ItemType.JADE_DRAGON_PET);
        pet.getAttributeHandler().setRarity(Rarity.EPIC);
        assertFalse(PetAbilityRegistry.getAbilities(pet).stream().anyMatch(ApexPredatorAbility.class::isInstance));

        pet.getAttributeHandler().setRarity(Rarity.LEGENDARY);
        var ability = PetAbilityRegistry.getAbilities(pet).stream()
                .filter(ApexPredatorAbility.class::isInstance).findFirst().orElseThrow();
        assertNull(PetAbilityRegistry.notImplementedLine(ability));

        var hunting = player.getHuntingData();
        var attributes = AttributeRegistry.values().stream().limit(2).toList();
        var first = attributes.getFirst();
        var second = attributes.getLast();
        int firstMax = first.rarity().cumulativeForLevel(10);
        int secondPartial = second.rarity().cumulativeForLevel(9);
        hunting.addShards(first.id(), firstMax);
        hunting.syphon(first.id(), firstMax);
        hunting.addShards(second.id(), secondPartial);
        hunting.syphon(second.id(), secondPartial);

        player.getPetData().addPet(pet);
        assertEquals(1.0, player.getStatistics().petStatistics(null).getAdditive(ItemStatistic.SWEEP));
        player.getPetData().setEnabled(pet, true);
        assertEquals(1.001, player.getStatistics().petStatistics(null).getAdditive(ItemStatistic.SWEEP), 0.000001);

        int remaining = second.rarity().cumulativeForLevel(10) - secondPartial;
        hunting.addShards(second.id(), remaining);
        hunting.syphon(second.id(), remaining);
        assertEquals(1.002, player.getStatistics().petStatistics(null).getAdditive(ItemStatistic.SWEEP), 0.000001);

        player.getPetData().setEnabled(pet, false);
        assertEquals(1.0, player.getStatistics().petStatistics(null).getAdditive(ItemStatistic.SWEEP));
    }

    @Test void loadoutsRememberTheChosenPetInstanceAcrossSerialization() {
        var player = new TestPlayer();
        var first = new SkyBlockItem(ItemType.BEE_PET);
        var second = new SkyBlockItem(ItemType.BEE_PET);
        player.getPetData().addPet(first);
        player.getPetData().addPet(second);
        var source = new DatapointLoadouts("loadouts");
        source.getValue().getLoadouts()[0].setPet(second);
        var restored = new DatapointLoadouts("loadouts");
        restored.deserializeValue(source.getSerializedValue());
        var loadout = restored.getValue().getLoadouts()[0];
        assertSame(second, LoadoutManager.selectedPet(player, loadout));
        player.getPetData().removePet(second);
        assertNull(LoadoutManager.selectedPet(player, loadout), "A missing pet must not select another pet of the same type");
    }

    @Test
    void accessoryPowerSelectionRequiresCombatAndScalesWithMagicalPower() {
        var player = new TestPlayer();
        var data = LoadoutManager.data(player);
        data.setEquipped(0);

        assertFalse(LoadoutManager.selectPower(player, -1, AccessoryPower.COMMANDO));
        assertEquals(AccessoryPower.FORTUITOUS, LoadoutManager.accessoryPower(player));

        player.getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SKILLS, DatapointSkills.class)
                .getValue().getSkills().put(SkillCategories.COMBAT, 1_000_000_000D);
        assertTrue(LoadoutManager.selectPower(player, -1, AccessoryPower.COMMANDO));
        assertEquals(AccessoryPower.COMMANDO, LoadoutManager.accessoryPower(player));
        assertEquals(AccessoryPower.COMMANDO.name(), data.getLoadouts()[0].getAccessoryPower());
        assertEquals(AccessoryPower.COMMANDO.statistics(player.getMagicalPower()).toString(),
                LoadoutManager.powerStatistics(player).toString());

        var restored = new DatapointLoadouts("loadouts");
        restored.deserializeValue(player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getSerializedValue());
        assertEquals(AccessoryPower.COMMANDO.name(), restored.getValue().getAccessoryPower());
        assertEquals(AccessoryPower.COMMANDO.name(), restored.getValue().getLoadouts()[0].getAccessoryPower());

        double at250Power = AccessoryPower.COMMANDO.statistics(250).getOverall(ItemStatistic.STRENGTH);
        double at425Power = AccessoryPower.COMMANDO.statistics(425).getOverall(ItemStatistic.STRENGTH);
        assertEquals(81D, at250Power, 0.001D);
        assertTrue(at425Power > at250Power);
    }

    @Test
    void changingAccessoryPowerReplacesItsBonusInPlayerStatistics() {
        var player = new TestPlayer();
        player.magicalPower = 250;
        assertTrue(LoadoutManager.selectPower(player, -1, AccessoryPower.NONE));
        double baseline = player.getStatistics().allNonPetStatistics(null, null).getOverall(ItemStatistic.STRENGTH);

        assertTrue(LoadoutManager.selectPower(player, -1, AccessoryPower.WARRIOR));
        assertEquals(baseline + 81, player.getStatistics().allNonPetStatistics(null, null)
                .getOverall(ItemStatistic.STRENGTH), 0.001);
        assertTrue(LoadoutManager.selectPower(player, -1, AccessoryPower.FORTUITOUS));
        assertEquals(baseline + 46, player.getStatistics().allNonPetStatistics(null, null)
                .getOverall(ItemStatistic.STRENGTH), 0.001);
        assertTrue(LoadoutManager.selectPower(player, -1, AccessoryPower.NONE));
        assertEquals(baseline, player.getStatistics().allNonPetStatistics(null, null)
                .getOverall(ItemStatistic.STRENGTH), 0.001);
    }

    @Test
    void learningPowerStonesConsumesOneMatchingSetAndCannotChargeTwice() {
        var player = new TestPlayer();
        var session = player.openView(new GUIPowerStoneLearning());
        var slots = List.of(10, 11, 12, 19, 20, 21, 28, 29, 30);
        var stone = new SkyBlockItem(ItemType.LUXURIOUS_SPOOL, 2).getItemStack();
        var skills = player.getSkills().getSkills();
        try {
            assertFalse(LoadoutManager.canUsePower(player, AccessoryPower.SILKY));
            slots.forEach(slot -> session.inventory().setItemStack(slot, stone));
            var click = new Click.Left(23);
            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, click));
            assertTrue(slots.stream().allMatch(slot -> session.inventory().getItemStack(slot).amount() == 2));
            assertFalse(LoadoutManager.data(player).getLearnedPowers().contains(AccessoryPower.SILKY.name()));

            skills.put(SkillCategories.COMBAT, 1_000_000_000D);
            assertFalse(LoadoutManager.canUsePower(player, AccessoryPower.SILKY));
            session.inventory().setItemStack(30, net.minestom.server.item.ItemStack.AIR);
            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, click));
            assertEquals(2, session.inventory().getItemStack(10).amount());
            assertFalse(LoadoutManager.canUsePower(player, AccessoryPower.SILKY));
            session.inventory().setItemStack(30, stone);

            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, click));
            assertTrue(slots.stream().allMatch(slot -> session.inventory().getItemStack(slot).amount() == 1));
            assertTrue(LoadoutManager.canUsePower(player, AccessoryPower.SILKY));
            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, click));
            assertTrue(slots.stream().allMatch(slot -> session.inventory().getItemStack(slot).amount() == 1));

            var restored = new DatapointLoadouts("loadouts");
            restored.deserializeValue(player.getSkyblockDataHandler()
                    .get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getSerializedValue());
            assertTrue(restored.getValue().getLearnedPowers().contains(AccessoryPower.SILKY.name()));
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test
    void tuningUsesWholePointsFromCurrentMagicalPowerAndResetsAppliedStats() {
        var player = new TestPlayer();
        LoadoutManager.data(player).setEquipped(0);
        player.magicalPower = 9;
        assertEquals(0, LoadoutManager.tuningPoints(player));
        assertFalse(LoadoutManager.changeTuning(player, -1, ItemStatistic.STRENGTH, 1));
        player.magicalPower = 19;
        assertEquals(1, LoadoutManager.tuningPoints(player));
        player.magicalPower = 20;
        assertEquals(2, LoadoutManager.tuningPoints(player));
        double baseline = player.getStatistics().allNonPetStatistics(null, null).getOverall(ItemStatistic.STRENGTH);
        assertTrue(LoadoutManager.changeTuning(player, -1, ItemStatistic.STRENGTH, 2));
        assertFalse(LoadoutManager.changeTuning(player, -1, ItemStatistic.DEFENSE, 1));
        assertFalse(LoadoutManager.changeTuning(player, -1, ItemStatistic.STRENGTH, -3));
        assertEquals(baseline + 2, player.getStatistics().allNonPetStatistics(null, null)
                .getOverall(ItemStatistic.STRENGTH), 0.001);

        player.magicalPower = 10;
        assertEquals(1, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH), 0.001);
        LoadoutManager.resetTuning(player, -1);
        assertTrue(LoadoutManager.data(player).getLoadouts()[0].getTuningDistribution().isEmpty());
        assertTrue(LoadoutManager.data(player).getTuningDistribution().isEmpty());
        assertEquals(0, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH), 0.001);
    }

    @Test
    void switchingAndClearingLoadoutsAppliesOnlyTheirSavedPowerAndTuning() {
        var player = new TestPlayer();
        player.magicalPower = 425;
        var data = LoadoutManager.data(player);
        data.getLoadouts()[0].setAccessoryPower(AccessoryPower.PRETTY.name());
        data.getLoadouts()[0].setTuning("STRENGTH", 5);
        data.getLoadouts()[1].setAccessoryPower(AccessoryPower.SIMPLE.name());
        data.getLoadouts()[1].setTuning("SPEED", 2);
        double baselineStrength = player.getStatistics().allNonPetStatistics(null, null).getOverall(ItemStatistic.STRENGTH);

        assertTrue(LoadoutManager.equip(player, 0));
        assertEquals(AccessoryPower.PRETTY, LoadoutManager.accessoryPower(player));
        assertEquals(5D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH));
        assertEquals(baselineStrength + 5D, player.getStatistics().allNonPetStatistics(null, null)
                .getOverall(ItemStatistic.STRENGTH), 0.001D);

        assertTrue(LoadoutManager.equip(player, 1));
        assertEquals(AccessoryPower.SIMPLE, LoadoutManager.accessoryPower(player));
        assertEquals(0D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.STRENGTH));
        assertEquals(3D, LoadoutManager.tuningStatistics(player).getOverall(ItemStatistic.SPEED));
        assertTrue(LoadoutManager.changeTuning(player, -1, ItemStatistic.SPEED, 1));
        assertEquals(3, data.getLoadouts()[1].getTuningDistribution().get("SPEED"));
        data.getTuningDistribution().put("SPEED", 1);
        assertEquals(3, data.getLoadouts()[1].getTuningDistribution().get("SPEED"),
                "Active values must not share the stored preset map");

        var session = player.openView(new GUILoadoutEdit(1));
        try {
            session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(50)));
            assertEquals(-1, data.getEquipped());
            assertTrue(data.getLoadouts()[1].isEmpty());
            assertEquals(AccessoryPower.FORTUITOUS, LoadoutManager.accessoryPower(player));
            assertTrue(data.getTuningDistribution().isEmpty());
            assertEquals(baselineStrength, player.getStatistics().allNonPetStatistics(null, null)
                    .getOverall(ItemStatistic.STRENGTH), 0.001D);
            assertEquals(5, data.getLoadouts()[0].getTuningDistribution().get("STRENGTH"));
        } finally {
            ViewNavigator.remove(player);
        }
    }

    @Test
    void tuningTemplateSavesLoadsAndPersistsTheWholeDistribution() {
        var player = new TestPlayer();
        var data = LoadoutManager.data(player);
        data.getTuningDistribution().put("STRENGTH", 3);
        data.getTuningDistribution().put("INTELLIGENCE", 2);

        assertTrue(LoadoutManager.saveTuningTemplate(player, -1, 0));
        data.getTuningDistribution().clear();
        data.getTuningDistribution().put("SPEED", 1);
        assertTrue(LoadoutManager.loadTuningTemplate(player, -1, 0));
        assertEquals(Map.of("STRENGTH", 3, "INTELLIGENCE", 2), data.getTuningDistribution());

        var restored = new DatapointLoadouts("loadouts");
        restored.deserializeValue(player.getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.LOADOUTS, DatapointLoadouts.class).getSerializedValue());
        assertEquals(Map.of("STRENGTH", 3, "INTELLIGENCE", 2), restored.getValue().getTuningTemplates().get(0));
    }

    private static List<SkyBlockRecipe<?>> all() {
        var recipes = new ArrayList<SkyBlockRecipe<?>>();
        recipes.addAll(ShapedRecipe.CACHED_RECIPES);
        recipes.addAll(ShapelessRecipe.CACHED_RECIPES);
        return recipes;
    }

    @Test void warpCannotDiscoverAnUnvisitedIsland() {
        var player = new TestPlayer();
        executeWarp(player, "end");
        assertTrue(player.messages.stream().anyMatch(message -> message.contains("not unlocked")));
    }

    @Test void visitingAnIslandDoesNotBypassItsSkillRequirement() {
        var player = new TestPlayer();
        player.data.get(SkyBlockDataHandler.Data.VISITED_ISLANDS, DatapointStringList.class)
                .getValue().add("end");
        executeWarp(player, "end");
        assertTrue(player.messages.stream().anyMatch(message -> message.contains("Combat") && message.contains("XII")));
    }

    @Test void backwaterBayouRequiresTheProfileShipDestinationUnlock() {
        var player = new TestPlayer();
        assertDoesNotThrow(() -> player.sendToThroughAccessCheck(ServerType.SKYBLOCK_BACKWATER_BAYOU));
        assertTrue(player.messages.stream().anyMatch(message -> message.contains("repair his ship")));
        assertFalse(TravelScrollIslands.BACKWATER_BAYOU.ensureCanAccess(player));

        FishingShipService.unlockDestination(player, "BACKWATER_BAYOU");
        assertTrue(TravelScrollIslands.BACKWATER_BAYOU.ensureCanAccess(player));
        player.data = SkyBlockDataHandler.initUserWithDefaultData(player.getUuid(), UUID.randomUUID());
        assertFalse(TravelScrollIslands.BACKWATER_BAYOU.ensureCanAccess(player));
    }

    @Test void jerrysWorkshopIsAvailableAsAFastTravelDestination() {
        assertTrue(TravelScrollIslands.JERRYS_WORKSHOP.isWarpUnlocked(new TestPlayer()));
    }

    @Test void rhysAcceptsAnyThreeDifferentDwarvenMinesMaterialsAtomically() {
        var player = new TestPlayer();
        try {
            player.giveLoot(new SkyBlockItem(ItemType.ENCHANTED_GOLD_INGOT, 10), 10, null);
            player.giveLoot(new SkyBlockItem(ItemType.ENCHANTED_LAPIS_LAZULI, 10), 10, null);
            assertFalse(NPCHandlerRegistry.tryPayRhys(player));
            assertEquals(10, player.countItem(ItemType.ENCHANTED_GOLD_INGOT));
            assertEquals(10, player.countItem(ItemType.ENCHANTED_LAPIS_LAZULI));

            player.giveLoot(new SkyBlockItem(ItemType.ENCHANTED_REDSTONE, 10), 10, null);
            assertTrue(NPCHandlerRegistry.tryPayRhys(player));
            assertEquals(0, player.countItem(ItemType.ENCHANTED_GOLD_INGOT));
            assertEquals(0, player.countItem(ItemType.ENCHANTED_LAPIS_LAZULI));
            assertEquals(0, player.countItem(ItemType.ENCHANTED_REDSTONE));
            assertFalse(NPCHandlerRegistry.tryPayRhys(player));
        } finally {
            player.remove();
        }
    }

    @Test void rhysChecksMiningXiiBeforeChargingMaterials() {
        var player = new TestPlayer();
        try {
            player.giveLoot(new SkyBlockItem(ItemType.ENCHANTED_IRON_INGOT, 10), 10, null);
            player.giveLoot(new SkyBlockItem(ItemType.ENCHANTED_GOLD_INGOT, 10), 10, null);
            player.giveLoot(new SkyBlockItem(ItemType.ENCHANTED_REDSTONE, 10), 10, null);

            double miningXpForLevelTwelve = 0;
            for (int level = 1; level <= TravelScrollIslands.DWARVEN_MINES_MINING_LEVEL; level++) {
                miningXpForLevelTwelve += SkillCategories.MINING.asCategory().getReward(level).requirement();
            }
            player.getSkills().getSkills().put(SkillCategories.MINING, miningXpForLevelTwelve - 1);
            assertEquals(NPCHandlerRegistry.RhysAdmission.NEED_MINING,
                    NPCHandlerRegistry.attemptRhysAdmission(player));
            assertEquals(10, player.countItem(ItemType.ENCHANTED_IRON_INGOT));
            assertTrue(player.transfers.isEmpty());

            player.getSkills().getSkills().put(SkillCategories.MINING, miningXpForLevelTwelve);
            assertEquals(NPCHandlerRegistry.RhysAdmission.ADMITTED,
                    NPCHandlerRegistry.attemptRhysAdmission(player));
            assertEquals(0, player.countItem(ItemType.ENCHANTED_IRON_INGOT));
            assertTrue(player.transfers.isEmpty());
        } finally {
            player.remove();
        }
    }

    private static void executeWarp(TestPlayer player, String destination) {
        var command = new WarpCommand().getCommand();
        var context = new CommandContext("warp " + destination);
        context.setArg("warp", destination, destination);
        assertDoesNotThrow(() -> command.getSyntaxes().iterator().next().getExecutor().apply(player, context));
    }

    private static final class ImplosionTarget extends MobMinionZombie {
        private final boolean acceptsDamage;
        private Damage received;

        private ImplosionTarget(boolean acceptsDamage) {
            this.acceptsDamage = acceptsDamage;
        }

        @Override public boolean damage(Damage damage) {
            received = damage;
            return acceptsDamage;
        }
    }

    private static final class TestPlayer extends SkyBlockPlayer {
        private SkyBlockDataHandler data;
        private HypixelDataHandler account;
        private final List<String> messages = new ArrayList<>();
        private final List<ServerType> transfers = new ArrayList<>();
        private Integer magicalPower;
        private TestPlayer() {
            super(new GameProfile(UUID.randomUUID(), "RecipeProfile"), new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) {}
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
            });
            data = SkyBlockDataHandler.initUserWithDefaultData(getUuid(), UUID.randomUUID());
            account = HypixelDataHandler.initUserWithDefaultData(getUuid());
        }
        @Override public SkyBlockDataHandler getSkyblockDataHandler() { return data; }
        @Override public HypixelDataHandler getDataHandler() { return account; }
        @Override public Integer getMagicalPower() { return magicalPower == null ? super.getMagicalPower() : magicalPower; }
        @Override public Optional<HypixelDataHandler> getOptionalDataHandler() { return Optional.of(account); }
        private void sendToThroughAccessCheck(ServerType type) { super.sendTo(type, false); }
        @Override public void sendTo(ServerType type, boolean force) { transfers.add(type); }
        @Override public void sendMessage(Component message) {
            messages.add(PlainTextComponentSerializer.plainText().serialize(message));
        }
    }
}
