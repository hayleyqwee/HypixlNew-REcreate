package net.swofty.type.skyblockgeneric.npc;

import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.Material;
import net.swofty.commons.ServerType;
import net.swofty.commons.data.SwoftyData;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.entity.npc.HypixelNPC;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.*;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.skyblockgeneric.gui.ShopView;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIAnvil;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIReforge;
import net.swofty.type.skyblockgeneric.gui.inventories.GUIJacobus;
import net.swofty.type.skyblockgeneric.gui.inventories.banker.GUIBanker;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.shop.type.CoinShopPrice;
import net.swofty.type.skyblockgeneric.skill.SkillCategories;
import net.swofty.type.skyblockgeneric.slayer.*;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import net.swofty.type.skyblockgeneric.warps.TravelScrollIslands;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.params.SetParams;
import org.tinylog.Logger;

import java.util.*;
import java.util.function.BooleanSupplier;

public final class NPCHandlerRegistry {
    public record Entry(String itemId, int amount, int price) {}
    public enum RhysAdmission { NEED_MINING, NEED_MATERIALS, ADMITTED }
    private static final ThreadLocal<List<Entry>> PENDING = new ThreadLocal<>();
    private static final List<ItemType> RHYS_MATERIALS = List.of(
            ItemType.ENCHANTED_COAL,
            ItemType.ENCHANTED_IRON_INGOT,
            ItemType.ENCHANTED_GOLD_INGOT,
            ItemType.ENCHANTED_LAPIS_LAZULI,
            ItemType.ENCHANTED_REDSTONE
    );

    public static boolean tryPayRhys(SkyBlockPlayer player) {
        Map<ItemType, Integer> payment = new LinkedHashMap<>();
        for (ItemType material : RHYS_MATERIALS) {
            if (player.getAmountInInventory(material) + player.getSackItems().getAmount(material) >= 10) {
                payment.put(material, 10);
                if (payment.size() == 3) return player.removeItemsFromPlayer(payment);
            }
        }
        return false;
    }

    public static RhysAdmission attemptRhysAdmission(SkyBlockPlayer player) {
        if (player.getSkills().getCurrentLevel(SkillCategories.MINING)
                < TravelScrollIslands.DWARVEN_MINES_MINING_LEVEL) {
            return RhysAdmission.NEED_MINING;
        }
        return tryPayRhys(player) ? RhysAdmission.ADMITTED : RhysAdmission.NEED_MATERIALS;
    }

    public static void handle(HypixelNPC npc, HypixelPlayer rawPlayer) {
        if (!(rawPlayer instanceof SkyBlockPlayer player)) return;
        String id = npc.getClass().getSimpleName();

        switch (id) {
            // === DEEP CAVERNS ===
            case "NPCRhys" -> {
                RhysAdmission admission = attemptRhysAdmission(player);
                if (admission == RhysAdmission.NEED_MINING) {
                    int mining = player.getSkills().getCurrentLevel(SkillCategories.MINING);
                    npc.sendNPCMessage(player, "You need <e>Mining Level XII <f>to enter the <a>Dwarven Mines<f>! (Current: <c>{}<f>)", mining);
                } else if (admission == RhysAdmission.NEED_MATERIALS) {
                    npc.sendNPCMessage(player, "You need <e>10 enchanted minerals <f>from three different types to enter the <a>Dwarven Mines<f>!");
                } else {
                    npc.sendNPCMessage(player, "Welcome to the <a>Dwarven Mines<f>, traveler! Sending you down now...");
                    player.sendTo(ServerType.SKYBLOCK_DWARVEN_MINES);
                }
            }
            case "NPCLapisMiner" -> {
                if (claimOnce(player, "lapis_miner", 0, () -> giveItem(player, "LAPIS_LAZULI", 16))) {
                    npc.sendNPCMessage(player, "Watch out for the <b>Lapis Zombies<f>! Here, take some Lapis to get started.");
                } else {
                    npc.sendNPCMessage(player, "Lapis Zombies have a chance to drop pieces of <b>Lapis Armor<f>!");
                }
            }
            case "NPCRedstoneMiner" -> {
                if (claimOnce(player, "redstone_miner", 0, () -> giveItem(player, "REDSTONE", 16))) {
                    npc.sendNPCMessage(player, "Mine <c>Redstone <f>here to unlock bigger Accessory Bags! Take these on the house.");
                } else {
                    npc.sendNPCMessage(player, "Don't anger the <c>Redstone Pigmen<f> unless you're ready for a fight!");
                }
            }

            // === DWARVEN MINES ===
            case "NPCBubu" -> openShop(player, "Bubu's Pickaxe Shop", List.of(
                e("STONK", 1, 500000), e("PICKONIMBUS_2000", 1, 300000),
                e("PROMISING_PICKAXE", 1, 2000), e("DIAMOND_PICKAXE", 1, 500),
                e("IRON_PICKAXE", 1, 200), e("MINING_EXP_BOOST_COMMON", 1, 50000),
                e("MINING_EXP_BOOST_RARE", 1, 250000)));
            case "NPCBulvar" -> openShop(player, "Bulvar's Mining Supplies", List.of(
                e("MITHRIL", 16, 4000), e("TITANIUM", 4, 25000), e("COAL", 16, 120),
                e("ENCHANTED_COAL", 1, 2000), e("IRON_INGOT", 16, 200), e("GOLD_INGOT", 16, 300),
                e("DIAMOND", 16, 800), e("REDSTONE", 16, 200), e("OBSIDIAN", 8, 1200)));
            case "NPCLiftOperator" -> {
                npc.sendNPCMessage(player, "Taking the lift back up to the <b>Deep Caverns<f>!");
                player.sendTo(ServerType.SKYBLOCK_DEEP_CAVERNS);
            }
            case "NPCPuzzler" -> {
                if (claimOnce(player, "puzzler_daily", 86400, () -> { player.addBits(500); return true; })) {
                    npc.sendNPCMessage(player, "Aha! A sharp mind! Take <b>+500 Bits <f>for solving my puzzle today!");
                } else {
                    npc.sendNPCMessage(player, "Come back tomorrow for another mind-bending puzzle!");
                }
            }

            // === HUB ===
            case "NPCMaddoxTheSlayer" -> player.openView(new SlayerMenuGUI());
            case "NPCMort" -> {
                npc.sendNPCMessage(player, "Heading into the Catacombs? Sending you to the <5>Dungeon Hub<f>!");
                player.sendTo(ServerType.SKYBLOCK_DUNGEON_HUB);
            }
            case "NPCLotusAtoll" -> {
                npc.sendNPCMessage(player, "All aboard! Setting sail for <a>Backwater Bayou<f>!");
                player.sendTo(ServerType.SKYBLOCK_BACKWATER_BAYOU);
            }
            case "NPCMalik" -> {
                npc.sendNPCMessage(player, "Need your gear reforged for the Dungeons? Step right up!");
                new GUIReforge().open(player);
            }
            case "NPCGuy" -> {
                npc.sendNPCMessage(player, "Your Personal Bank is right at your fingertips!");
                new GUIBanker().open(player);
            }
            case "NPCJacob" -> {
                npc.sendNPCMessage(player, "Check the <a>Garden <f>for Farming Contests and Medal rewards! Sending you to your Garden...");
                player.sendTo(ServerType.SKYBLOCK_GARDEN);
            }
            case "NPCAnita" -> openShop(player, "Anita's Farming Shop", List.of(
                e("ROOKIE_HOE", 1, 500), e("FARMING_WAND", 1, 150000),
                e("DIAMOND_HOE", 1, 1000), e("GOLDEN_HOE", 1, 500),
                e("BUILDERS_WAND", 1, 1500000), e("FARMING_EXP_BOOST_COMMON", 1, 50000),
                e("FARMING_EXP_BOOST_UNCOMMON", 1, 150000), e("FARMING_EXP_BOOST_RARE", 1, 400000)));
            case "NPCOphelia" -> openShop(player, "Ophelia's Dungeon Shop", List.of(
                e("STONE_BLADE", 1, 50000), e("ZOMBIE_SOLDIER_CUTLASS", 1, 150000),
                e("FEL_SWORD", 1, 350000), e("SUPER_CLEAVER", 1, 80000),
                e("BONZO_STAFF", 1, 1500000), e("WAND_OF_HEALING", 1, 50000),
                e("WAND_OF_MENDING", 1, 250000), e("WAND_OF_RESTORATION", 1, 750000),
                e("FLINT_ARROW", 64, 500), e("SILENT_PEARL", 1, 200000)));
            case "VillagerPlumberJoe" -> openShop(player, "Plumber Joe", List.of(
                e("SPONGE", 1, 50), e("WET_SPONGE", 1, 100),
                e("ENCHANTED_SPONGE", 1, 4000), e("ENCHANTED_WET_SPONGE", 1, 100000),
                e("WATER_BUCKET", 1, 20), e("LAVA_BUCKET", 1, 50), e("ICE", 16, 150)));
            case "VillagerSmithmonger" -> openShop(player, "Smithmonger - Gems & Stones", List.of(
                e("DRAGON_CLAW", 1, 500000), e("ROUGH_ONYX_GEM", 1, 25000),
                e("FLAWED_ONYX_GEM", 1, 100000), e("FINE_ONYX_GEM", 1, 400000),
                e("GEMSTONE_MIXTURE", 1, 600000), e("ANCIENT_CLAW", 1, 25000),
                e("ENCHANTED_ANCIENT_CLAW", 1, 400000), e("ARCHFIEND_DICE", 1, 1500000),
                e("CONCENTRATED_STONE", 1, 250000), e("ENDSTONE_ROSE", 1, 50000)));
            case "NPCLucius" -> openShop(player, "Lucius's Dark Deals", List.of(
                e("SEAL_TALISMAN", 1, 250000), e("SEAL_RING", 1, 1500000),
                e("MIDAS_SWORD", 1, 5000000), e("MIDAS_STAFF", 1, 15000000),
                e("WITHER_CLOAK", 1, 2000000), e("FLOWER_MINION", 1, 1500000)));
            case "NPCAmelia" -> openShop(player, "Amelia's Decor Shop", List.of(
                e("DECORATION_APPALLED_PUMPKIN", 1, 2000), e("DECORATION_MELON", 1, 2000),
                e("DECORATION_CACTUS", 1, 2000), e("DECORATION_BROWN_MUSHROOM", 1, 2000),
                e("DECORATION_APPLE", 1, 2000), e("DECORATION_ORANGE", 1, 2000),
                e("DECORATION_BANANA_BUNCH", 1, 2000), e("OAK_LOG", 16, 150), e("GLOWSTONE", 8, 400)));
            case "NPCTaylor" -> openShop(player, "Taylor's Boutique", List.of(
                e("CHEAP_TUXEDO_CHESTPLATE", 1, 1500000), e("CHEAP_TUXEDO_LEGGINGS", 1, 1000000), e("CHEAP_TUXEDO_BOOTS", 1, 500000),
                e("FANCY_TUXEDO_CHESTPLATE", 1, 10000000), e("FANCY_TUXEDO_LEGGINGS", 1, 6000000), e("FANCY_TUXEDO_BOOTS", 1, 4000000)));
            case "NPCScoop" -> openShop(player, "Scoop's Shovel Shop", List.of(
                e("PROMISING_SHOVEL", 1, 1000), e("DIAMOND_SHOVEL", 1, 500),
                e("ASPECT_OF_THE_VOID", 1, 2500000), e("SNOW_BLOCK", 16, 200),
                e("SNOWBALL", 16, 80), e("ICE", 16, 150), e("PACKED_ICE", 8, 400), e("ENCHANTED_SNOW_BLOCK", 1, 10000)));
            case "NPCShifty" -> openShop(player, "Shifty's Underground Brews", List.of(
                e("CHEAP_COFFEE", 1, 1000), e("DECENT_COFFEE", 1, 5000),
                e("BLACK_COFFEE", 1, 20000), e("BITTER_ICE_TEA", 1, 2500),
                e("KNOCKOFF_COLA", 1, 5000), e("PULPOUS_ORANGE_JUICE", 1, 2500),
                e("SLUDGE_JUICE", 1, 5000), e("NETHER_WART", 16, 400), e("GLOWSTONE_DUST", 16, 300)));
            case "NPCMarco" -> openShop(player, "Marco's Art Studio", List.of(
                e("SNOWFLAKE_DYE", 1, 250000), e("BLACK_ICE_DYE", 1, 250000),
                e("WHITE_DYE", 1, 50000), e("RED_DYE", 1, 50000),
                e("BLUE_DYE", 1, 50000), e("YELLOW_DYE", 1, 50000), e("GREEN_DYE", 1, 50000)));
            case "NPCAnglerAngus" -> { npc.sendNPCMessage(player, "Tight lines, angler! Browse my rods and baits!"); openShop(player, "Angler Angus", List.of(
                e("FISHING_ROD", 1, 100), e("PRISMARINE_ROD", 1, 2500), e("SPONGE_ROD", 1, 5000),
                e("SPEEDSTER_ROD", 1, 15000), e("CHALLENGE_ROD", 1, 50000), e("CHAMP_ROD", 1, 250000),
                e("ROD_OF_THE_SEA", 1, 2000000), e("CARROT_BAIT", 16, 500), e("MINNOW_BAIT", 16, 500),
                e("FISH_BAIT", 16, 800), e("WHALE_BAIT", 8, 4000))); }
            case "VillagerApprentice" -> {
                npc.sendNPCMessage(player, "Combine enchanted books and upgrade your gear at the Anvil!");
                new GUIAnvil().open(player);
            }
            case "NPCOzanne" -> {
                npc.sendNPCMessage(player, "Looking to sharpen your equipment? Let's reforge it!");
                new GUIReforge().open(player);
            }
            case "NPCWizard" -> npc.sendNPCMessage(player, "The <5>Rift <f>portal hums with unstable dimensional energy... Give me just a few more business days!");
            case "NPCFann" -> npc.sendNPCMessage(player, "I'm Fann the Pet Sitter! Keep your active Pet equipped in your SkyBlock Menu to level it up faster.");
            case "NPCJacobus" -> {
                GUIJacobus.claimRegister(player);
                player.openView(new GUIJacobus(npc, player));
            }
            case "NPCChristopher" -> npc.sendNPCMessage(player, "Welcome to the Pet Care building! Kat can upgrade your pets' rarity right inside.");
            case "NPCErihann" -> npc.sendNPCMessage(player, "Welcome to the <d>Hexatorum<f>! Enchant, reforge, and maximize every single piece of your gear.");
            case "NPCUdium" -> npc.sendNPCMessage(player, "The Museum tracks your rarest weapons, armor, and artifacts across SkyBlock!");

            // === FARMING ISLANDS (BARN & MUSHROOM DESERT) ===
            case "NPCJake" -> openShop(player, "Jake's Animal Shop", List.of(
                e("CHICKEN_AXE", 1, 5000), e("COW_AXE", 1, 5000), e("PIG_AXE", 1, 5000),
                e("SHEEP_AXE", 1, 5000), e("BASIC_MUSHROOM_COW_AXE", 1, 5000), e("MUSHROOM_COW_AXE", 1, 25000),
                e("WHEAT", 16, 150), e("CARROT", 16, 150), e("POTATO", 16, 150)));
            case "NPCShepherd" -> openShop(player, "Shepherd's Wool Shop", List.of(
                e("SHEARS", 1, 250), e("WHITE_WOOL", 16, 200), e("MUTTON", 16, 300),
                e("ENCHANTED_MUTTON", 1, 5000), e("STRING", 16, 250)));
            case "NPCMason" -> openShop(player, "Mason's Desert Stone", List.of(
                e("SAND", 32, 160), e("RED_SAND", 32, 320), e("CACTUS", 16, 250),
                e("SUGAR_CANE", 16, 250), e("COCOA_BEANS", 16, 250)));
            case "NPCMoby" -> openShop(player, "Moby's Glowing Cave Shop", List.of(
                e("GLOWING_MUSHROOM", 4, 2000), e("CHUM", 16, 1500), e("CHUM_ROD", 1, 75000),
                e("CHUM_SINKER", 1, 50000), e("GLOWY_CHUM_BAIT", 16, 2000),
                e("RED_MUSHROOM", 16, 300), e("BROWN_MUSHROOM", 16, 300),
                e("ENCHANTED_RED_MUSHROOM", 1, 4000), e("ENCHANTED_BROWN_MUSHROOM", 1, 4000)));
            case "NPCTony" -> openShop(player, "Tony's Pelt Shop", List.of(
                e("HUNTER_KNIFE", 1, 10000), e("RABBIT_AXE", 1, 25000), e("MINION_EXPANDER", 1, 25000),
                e("LEATHER", 16, 300), e("RABBIT_HIDE", 16, 300), e("FEATHER", 16, 200), e("MUTTON", 16, 300)));
            case "NPCTrevorTheTrapper" -> {
                npc.sendNPCMessage(player, "Ready to hunt tracked animals across the Mushroom Desert? Check <e>Tony <f>next to me for Trapper gear!");
                claimOnce(player, "trevor_starter", 0, () -> giveItem(player, "HUNTER_KNIFE", 1));
            }
            case "NPCFarmerJon" -> {
                npc.sendNPCMessage(player, "Welcome to the <a>Mushroom Desert<f>! Harvest cacti, cocoa beans, sugar cane, mushrooms, and sand!");
                claimOnce(player, "farmer_jon", 0, () -> giveItem(player, "CACTUS", 16));
            }
            case "NPCBeth" -> npc.sendNPCMessage(player, "My crops are finally growing thanks to the desert oasis! Visit me in your Garden sometime.");
            case "NPCFriendlyHiker" -> npc.sendNPCMessage(player, "It's a gorgeous view up here on the Mushroom Desert! Watch your step near the canyon.");
            case "NPCHunterAva" -> npc.sendNPCMessage(player, "Keep your bow sharp! Rare creatures hide all across the desert cliffs.");
            case "NPCTalbot" -> npc.sendNPCMessage(player, "Tracked animals leave faint trails across the sand. Keep your eyes peeled!");
            case "NPCTammy" -> npc.sendNPCMessage(player, "Trevor's Den is the best spot for aspiring trappers on the island!");
            case "NPCTreasureHunter" -> npc.sendNPCMessage(player, "Legend says buried treasure lies deep beneath the sands of the Mushroom Desert!");
            case "VillagerWindmillOperator" -> npc.sendNPCMessage(player, "The Barn windmill keeps all the wheat fresh! Hop on the launch pad up top to reach the Mushroom Desert.");

            // === SPIDER'S DEN ===
            case "NPCGrandmaWolf" -> {
                if (claimOnce(player, "grandma_wolf", 0, () -> giveItem(player, "GRANDMA_WOLF_PET", 1))) {
                    npc.sendNPCMessage(player, "Oh, what a brave adventurer! Take this gift from Grandma Wolf to boost your Combat combos!");
                } else {
                    npc.sendNPCMessage(player, "Keep chaining your mob kills in Spider's Den, dearie!");
                }
            }
            case "NPCSpiderTamer" -> openShop(player, "Spider Tamer's Shop", List.of(
                e("SPIDER_SWORD", 1, 5000), e("SPIDER_BOOTS", 1, 75000), e("STRING", 32, 300),
                e("SPIDER_EYE", 16, 300), e("GRAVEL", 32, 200), e("FLINT", 16, 200), e("BONE", 16, 200)));
            case "NPCShaggy" -> npc.sendNPCMessage(player, "Voracious Spiders in the caves now drop <9>Arachne Fragments <f>and <9>Arachne Armor<f>! Happy hunting!");
            case "NPCArchaelogist" -> npc.sendNPCMessage(player, "Ancient Spider Relics are hidden all across the tunnels and cliffs of Spider's Den.");
            case "NPCHaymitch" -> npc.sendNPCMessage(player, "Careful inside the spider caves — Dasher and Weaver Spiders love to ambush travelers!");

            // === THE PARK ===
            case "NPCOldShamanNyko" -> openShop(player, "Old Shaman Nyko", List.of(
                e("SHAMAN_SWORD", 1, 250000), e("POOCH_SWORD", 1, 1500000), e("RAIDER_AXE", 1, 130000),
                e("PROMISING_AXE", 1, 2000), e("EFFICIENT_AXE", 1, 5000), e("SWEET_AXE", 1, 5000),
                e("WOLF_TOOTH", 8, 10000), e("OAK_LOG", 32, 250), e("BIRCH_LOG", 32, 250),
                e("SPRUCE_LOG", 32, 250), e("DARK_OAK_LOG", 32, 250), e("ACACIA_LOG", 32, 250), e("JUNGLE_LOG", 32, 250)));
            case "NPCVanessa" -> {
                toggleRain(npc, player);
            }

            // === JERRY'S WORKSHOP ===
            case "NPCSherry" -> openShop(player, "Sherry's Winter Showroom", List.of(
                e("SNOW_SUIT_HELMET", 1, 50000), e("SNOW_SUIT_CHESTPLATE", 1, 75000),
                e("SNOW_SUIT_LEGGINGS", 1, 65000), e("SNOW_SUIT_BOOTS", 1, 45000),
                e("SNOW_MINION", 1, 250000), e("WHITE_GIFT", 8, 40000),
                e("GREEN_GIFT", 4, 80000), e("RED_GIFT", 1, 120000), e("ICE", 32, 200), e("PACKED_ICE", 16, 600)));
            case "NPCEinary" -> openShop(player, "Einary's Emporium", List.of(
                e("FROZEN_SCYTHE", 1, 2500000), e("GLACIAL_SCYTHE", 1, 8000000),
                e("AUGER_ROD", 1, 1500000), e("WINTER_ROD", 1, 50000),
                e("WHITE_GIFT", 8, 40000), e("GREEN_GIFT", 4, 80000), e("RED_GIFT", 1, 120000)));
            case "NPCTerry" -> openShop(player, "Terry's Ice Shack", List.of(
                e("WINTER_ROD", 1, 40000), e("ICE_ROD", 1, 75000), e("YETI_ROD", 1, 500000),
                e("ICE_BAIT", 16, 1500), e("ICE", 32, 200), e("PACKED_ICE", 16, 600), e("ENCHANTED_ICE", 1, 5000)));
            case "NPCStJerry" -> {
                if (claimOnce(player, "st_jerry_daily", 86400, () -> giveItem(player, "WHITE_GIFT", 5))) {
                    npc.sendNPCMessage(player, "Ho-ho-Jerry! Here is your daily winter present!");
                } else {
                    npc.sendNPCMessage(player, "Jerry! Come back tomorrow for another gift!");
                }
            }
            case "NPCFrosty" -> npc.sendNPCMessage(player, "Brrr! Grab a Snow Cannon from Sherry and defend the workshop from the Magma Cubes!");
            case "NPCGary" -> npc.sendNPCMessage(player, "The Glacial Cave is packed with Ice and Packed Ice — bring a good pickaxe!");
            case "NPCGenerow" -> npc.sendNPCMessage(player, "Every gift you share spreads holiday cheer across Jerry's Workshop!");
            case "NPCGulliver" -> npc.sendNPCMessage(player, "Try the Chicken Race on Mount Jerry if you dare!");
            case "NPCMaaike" -> npc.sendNPCMessage(player, "Warm up by the Hot Springs if the winter cold gets too strong!");

            // === GALATEA ===
            case "NPCBankerBonsai" -> {
                npc.sendNPCMessage(player, "Welcome to Tangleburg Bank! Let me open your account.");
                new GUIBanker().open(player);
            }
            case "NPCSawyer" -> openShop(player, "Sawyer's Foraging Tools", List.of(
                e("FIG_HELMET", 1, 250000), e("FIG_CHESTPLATE", 1, 350000),
                e("FIG_LEGGINGS", 1, 300000), e("FIG_BOOTS", 1, 200000),
                e("FIGSTONE", 1, 500000), e("FORAGING_EXP_BOOST", 1, 50000),
                e("PROMISING_AXE", 1, 2000), e("EFFICIENT_AXE", 1, 5000),
                e("FIG_LOG", 16, 800), e("MANGROVE_LOG", 16, 1200)));
            case "NPCRosemary" -> openShop(player, "Rosemary's Galatea Goods", List.of(
                e("FIG_LOG", 16, 800), e("MANGROVE_LOG", 16, 1200), e("OAK_LOG", 32, 250),
                e("BIRCH_LOG", 32, 250), e("SPRUCE_LOG", 32, 250), e("JUNGLE_LOG", 32, 250)));
            case "NPCSalvageOldAttributes" -> npc.sendNPCMessage(player, "Your Hunting Attributes and Shards can be managed anytime via <a>/attributes <f>or <a>/huntingbox<f>!");
            case "NPCAlan", "NPCAlbert", "NPCAmaury", "NPCAuryon", "NPCBoris", "NPCBrian",
                 "NPCDax", "NPCJaeger", "NPCKiara", "NPCKysha", "NPCLoras", "NPCNemo",
                 "NPCNina", "NPCOden", "NPCSwoop", "NPCTeddy" ->
                npc.sendNPCMessage(player, "Welcome to <a>Galatea<f>, adventurer! Chop Fig and Mangrove trees to boost your Foraging Sweep and Fortune!");

            // === FALLBACK FOR HUB VILLAGERS ===
                        case "NPCRichard" -> openShop(player, "Richard's Trade Center", List.of(
                e("GOLD_BLOCK", 4, 2500), e("DIAMOND_BLOCK", 4, 5000),
                e("EMERALD_BLOCK", 4, 3000), e("ENCHANTED_GOLD_BLOCK", 1, 250000),
                e("ENCHANTED_DIAMOND_BLOCK", 1, 250000), e("ENCHANTED_EMERALD_BLOCK", 1, 250000)));
            case "NPCZarina" -> {
                npc.sendNPCMessage(player, "Welcome to the <6>Trade Center<f>! Opening the Bazaar market for you!");
                new net.swofty.type.skyblockgeneric.gui.inventories.bazaar.GUIBazaar(
                    net.swofty.type.skyblockgeneric.bazaar.BazaarCategories.values()[0]).open(player);
            }
            case "NPCDamia" -> npc.sendNPCMessage(player, "The <6>Auction House <f>and <6>Bazaar <f>are always buzzing! Keep an eye on prices.");
            case "NPCGwynnie" -> npc.sendNPCMessage(player, "Have you checked the <e>SkyBlock Calendar <f>lately? Special events happen every season!");
            case "NPCLiz" -> npc.sendNPCMessage(player, "Looking for pet upgrades? <e>Zog <f>right next door sells Pet Items, and <d>Kat <f>upgrades pet rarity!");
            case "NPCElise" -> npc.sendNPCMessage(player, "Enchanting your weapons and armor at the Library or with <e>/etable <f>makes you way stronger!");
            case "NPCGrumblefoot" -> npc.sendNPCMessage(player, "Hmph! Back in my day we mined cobblestone uphill both ways. Go visit the <2>Dwarven Mines<f>!");
            default -> npc.sendNPCMessage(player, "Good day, <a>{}<f>! Safe travels across the islands.", player.getUsername());
        }
    }

    public static Entry e(String id, int amount, int price) {
        return new Entry(id, amount, price);
    }

    public static void openShop(SkyBlockPlayer player, String title, List<Entry> items) {
        PENDING.set(items);
        try {
            player.openView(new DynamicShopView(title, items));
        } finally {
            PENDING.remove();
        }
    }

    public static boolean giveItem(SkyBlockPlayer player, String itemId, int amount) {
        try {
            ItemType type = ItemType.valueOf(itemId);
            player.giveLoot(new SkyBlockItem(type, amount), amount, player.getPosition());
            return true;
        } catch (Exception exception) {
            Logger.error(exception, "Failed to give NPC reward {} to {}", itemId, player.getUuid());
            return false;
        }
    }

    private static boolean claimOnce(SkyBlockPlayer player, String key, int ttlSeconds, BooleanSupplier reward) {
        UUID profileId = player.getSkyblockDataHandler().getCurrentProfileId();
        String redisKey = "hsb:npc:" + key + ":" + player.getUuid() + ":" + profileId;
        String token = UUID.randomUUID().toString();
        try (Jedis jedis = SwoftyData.jedisPool().getResource()) {
            SetParams params = SetParams.setParams().nx();
            if (ttlSeconds > 0) params.ex(ttlSeconds);
            if (!"OK".equals(jedis.set(redisKey, token, params))) return false;
            boolean granted = false;
            try {
                granted = reward.getAsBoolean();
                return granted;
            } finally {
                if (!granted) jedis.eval(
                        "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
                        List.of(redisKey), List.of(token));
            }
        } catch (Exception e) {
            Logger.error(e, "Failed to claim NPC reward {} for profile {}", key, profileId);
            return false;
        }
    }

    private static void toggleRain(HypixelNPC npc, SkyBlockPlayer player) {
        try {
            var inst = player.getInstance();
            if (inst == null) return;
            boolean raining = inst.getWeather().isRaining();
            var field = net.minestom.server.instance.Weather.class.getField(raining ? "CLEAR" : "RAIN");
            inst.setWeather((net.minestom.server.instance.Weather) field.get(null));
            npc.sendNPCMessage(player, raining ? "Clearing the skies over <a>The Park<f>!" : "Summoning <b>Rain <f>over <a>The Park<f>! Great for Fishing!");
        } catch (Exception ex) {
            npc.sendNPCMessage(player, "The weather over The Park shifts at my command!");
        }
    }

    private static final class DynamicShopView extends ShopView {
        private List<Entry> entries;
        private boolean initialized;

        DynamicShopView(String title, List<Entry> entries) {
            super(title, ShopView.DEFAULT);
            this.entries = entries;
            if (!initialized) populate(entries);
        }

        @Override
        public void initializeShopItems() {
            List<Entry> list = this.entries != null ? this.entries : PENDING.get();
            if (list != null) {
                populate(list);
                initialized = true;
            }
        }

        private void populate(List<Entry> list) {
            for (Entry entry : list) {
                try {
                    ItemType type = ItemType.valueOf(entry.itemId());
                    attachItem(ShopItem.Single(new SkyBlockItem(type), entry.amount(), new CoinShopPrice(entry.price())));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public static final class SlayerMenuGUI extends StatelessView {
        @Override
        public ViewConfiguration<DefaultState> configuration() {
            return new ViewConfiguration<>("Slayer", InventoryType.CHEST_4_ROW);
        }

        @Override
        public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
            Components.fill(layout);
            Components.close(layout, 31);
            SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();

            SlayerType[] types = SlayerType.values();
            int[] slots = {10, 11, 12, 13, 14, 15, 16};
            for (int i = 0; i < Math.min(types.length, slots.length); i++) {
                final SlayerType type = types[i];
                layout.slot(slots[i], (_, _) -> ItemStacks.item(type.menuMaterial(), """
                        <c><l>{}
                        <7>Category: <e>{}

                        <7>Slay mobs to summon the boss
                        <7>and earn Slayer XP & rare loot!

                        <e>Click to choose Tier!""", type.displayName(), type.categoryName()),
                    (_, c) -> c.push(new SlayerTierGUI(type)));
            }

            SlayerService.QuestStatus status = SlayerService.status(player);
            if (status.active() && status.tier() != null) {
                layout.slot(30, (_, _) -> ItemStacks.item(Material.BARRIER, """
                        <c>Cancel Active Quest
                        <7>Boss: <c>{}
                        <7>Progress: <e>{}<8>/<e>{} XP

                        <e>Click to cancel!""",
                        status.tier().displayName(status.quest().type()),
                        status.quest().combatXp(), status.tier().requiredCombatXp()),
                    (_, _) -> {
                        SlayerService.cancelQuest(player);
                        player.closeInventory();
                    });
            }
        }
    }

    public static final class SlayerTierGUI extends StatelessView {
        private final SlayerType type;

        public SlayerTierGUI(SlayerType type) {
            this.type = type;
        }

        @Override
        public ViewConfiguration<DefaultState> configuration() {
            return new ViewConfiguration<>(type.displayName(), InventoryType.CHEST_4_ROW);
        }

        @Override
        public void layout(ViewLayout<DefaultState> layout, DefaultState state, ViewContext ctx) {
            Components.fill(layout);
            Components.back(layout, 30, ctx);
            Components.close(layout, 31);
            SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();

            SlayerTier[] tiers = SlayerTier.values();
            int[] slots = {11, 12, 13, 14, 15};
            for (int i = 0; i < Math.min(tiers.length, slots.length); i++) {
                final SlayerTier tier = tiers[i];
                layout.slot(slots[i], (_, _) -> ItemStacks.item(type.menuMaterial(), """
                        <c>{} {}
                        <7>Start a Tier <e>{} <7>Slayer Quest!

                        <e>Click to start!""", type.displayName(), tier.numeral(), tier.numeral()),
                    (_, _) -> {
                        SlayerService.StartResult res = SlayerService.startQuest(player, type, tier);
                        if (!res.success()) player.sendMessage("<c>{}", res.message());
                        player.closeInventory();
                    });
            }
        }
    }
}
