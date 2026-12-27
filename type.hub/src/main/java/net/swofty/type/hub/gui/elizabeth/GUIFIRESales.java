package net.swofty.type.hub.gui.elizabeth;

import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.inventory.item.GUIClickableItem;
import net.swofty.type.generic.gui.inventory.item.GUIItem;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.hub.gui.elizabeth.subguis.GUIBitsSubCategorys;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.ArmorDyeComponent;
import net.swofty.type.skyblockgeneric.item.components.MinionSkinComponent;
import net.swofty.type.skyblockgeneric.item.components.PetSkinComponent;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class GUIFIRESales extends HypixelInventoryGUI {

    private static volatile List<CommunityShopItem> cachedPetSkins;
    private static volatile List<CommunityShopItem> cachedMinionSkins;
    private static volatile List<CommunityShopItem> cachedArmorDyes;
    private static volatile List<CommunityShopItem> cachedAllExclusives;

    public GUIFIRESales() {
        super("Community Shop", InventoryType.CHEST_6_ROW);
    }

    private final int[] categoriesItemsSlots = {
            10, 11, 12, 13, 14, 16
    };
    private final int[] tabSlots = {
            1, 2, 3, 4, 5, 7
    };

    private static synchronized void ensureCatalogLoaded() {
        if (cachedAllExclusives != null) return;

        List<CommunityShopItem> petSkins = new ArrayList<>();
        List<CommunityShopItem> minionSkins = new ArrayList<>();
        List<CommunityShopItem> armorDyes = new ArrayList<>();
        List<CommunityShopItem> otherSkins = new ArrayList<>();

        for (ItemType type : ItemType.values()) {
            if (type == ItemType.AIR) continue;
            try {
                PetSkinComponent petSkin = PetSkinComponent.get(type);
                if (petSkin != null) {
                    int price = petSkin.getGemPrice() > 0 ? petSkin.getGemPrice() : fallbackPrice(type);
                    petSkins.add(new CommunityShopItem(type, price, 1));
                    continue;
                }

                SkyBlockItem sbItem = new SkyBlockItem(type);
                if (sbItem.hasComponent(MinionSkinComponent.class)) {
                    minionSkins.add(new CommunityShopItem(type, fallbackPrice(type), 1));
                } else if (sbItem.hasComponent(ArmorDyeComponent.class)) {
                    ArmorDyeComponent dye = sbItem.getComponent(ArmorDyeComponent.class);
                    int price;
                    if (type.name().equals("PURE_WHITE_DYE") || type.name().equals("PURE_BLACK_DYE")) {
                        price = 250000;
                    } else if (dye.getToColor() != null || dye.isSpecialParticleEffect()) {
                        price = 2500;
                    } else {
                        price = 1350;
                    }
                    armorDyes.add(new CommunityShopItem(type, price, 1));
                } else if (type.name().endsWith("_SKIN") || type.name().contains("_HELMET_SKIN")) {
                    otherSkins.add(new CommunityShopItem(type, fallbackPrice(type), 1));
                }
            } catch (Exception ignored) {
            }
        }

        Comparator<CommunityShopItem> byPriceThenName = Comparator
                .comparingInt(CommunityShopItem::getPrice)
                .thenComparing(i -> i.getItemType().name());

        petSkins.sort(byPriceThenName);
        minionSkins.sort(byPriceThenName);
        armorDyes.sort(byPriceThenName);
        otherSkins.sort(byPriceThenName);

        List<CommunityShopItem> all = new ArrayList<>(petSkins.size() + minionSkins.size() + armorDyes.size() + otherSkins.size());
        all.addAll(petSkins);
        all.addAll(otherSkins);
        all.addAll(minionSkins);
        all.addAll(armorDyes);

        cachedPetSkins = List.copyOf(petSkins);
        cachedMinionSkins = List.copyOf(minionSkins);
        cachedArmorDyes = List.copyOf(armorDyes);
        cachedAllExclusives = List.copyOf(all);
    }

    private static int fallbackPrice(ItemType type) {
        try {
            Rarity rarity = new SkyBlockItem(type).getAttributeHandler().getRarity();
            if (rarity == null) return 650;
            return switch (rarity.name()) {
                case "COMMON" -> 350;
                case "UNCOMMON" -> 500;
                case "RARE" -> 650;
                case "EPIC" -> 950;
                case "LEGENDARY" -> 1350;
                case "MYTHIC", "DIVINE" -> 2000;
                default -> 650;
            };
        } catch (Exception ignored) {
            return 650;
        }
    }

    public void onOpen(InventoryGUIOpenEvent e) {
        ensureCatalogLoaded();
        fill(ItemStacks.filler(Material.BLACK_STAINED_GLASS_PANE));

        GUIAccountAndProfileUpgrades.ShopCategorys[] allShopCategorys = GUIAccountAndProfileUpgrades.ShopCategorys.values();
        int index = 0;
        for (int slot : tabSlots) {
            GUIAccountAndProfileUpgrades.ShopCategorys shopCategorys = allShopCategorys[index];
            set(new GUIClickableItem(slot) {
                @Override
                public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                    if (slot != 5) {
                        shopCategorys.gui.open(p);
                    }
                }

                @Override
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    return shopCategorys.buildStack(slot == 5);
                }
            });
            index++;
        }

        for (int slot : categoriesItemsSlots) {
            set(new GUIItem(slot) {
                public ItemStack.Builder getItem(HypixelPlayer p) {
                    return ItemStacks.item(slot != 14
                            ? Material.GRAY_STAINED_GLASS_PANE
                            : Material.GREEN_STAINED_GLASS_PANE, """
                            <8>\u25B2 <7>Categories
                            <8>\u25BC <7>Items""");
                }
            });
        }

        set(new GUIClickableItem(20) {
            @Override
            public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                new GUIBitsSubCategorys(cachedPetSkins, "Fire Sales - Pet Skins", new GUIFIRESales()).open(p);
            }

            @Override
            public ItemStack.Builder getItem(HypixelPlayer p) {
                return ItemStacks.item(Material.BONE, """
                        <6>Pet Skins Archive
                        <7>Every exclusive Pet Skin ever
                        <7>released in Fire Sales!

                        <7>Items: <b>{}
                        <7>Currency: <b>Bits <8>(original prices)

                        <e>Click to browse!""", cachedPetSkins.size());
            }
        });

        set(new GUIClickableItem(22) {
            @Override
            public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                new GUIBitsSubCategorys(cachedMinionSkins, "Fire Sales - Minion Skins", new GUIFIRESales()).open(p);
            }

            @Override
            public ItemStack.Builder getItem(HypixelPlayer p) {
                return ItemStacks.item(Material.ARMOR_STAND, """
                        <e>Minion Skins Archive
                        <7>All Minion Skins available
                        <7>to customize your island minions!

                        <7>Items: <b>{}
                        <7>Currency: <b>Bits

                        <e>Click to browse!""", cachedMinionSkins.size());
            }
        });

        set(new GUIClickableItem(24) {
            @Override
            public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                new GUIBitsSubCategorys(cachedArmorDyes, "Fire Sales - Armor Dyes", new GUIFIRESales()).open(p);
            }

            @Override
            public ItemStack.Builder getItem(HypixelPlayer p) {
                return ItemStacks.item(Material.MAGENTA_DYE, """
                        <d>Armor Dyes Archive
                        <7>All Fire Sale & exclusive dyes
                        <7>to colorize your armor pieces!

                        <7>Items: <b>{}
                        <7>Currency: <b>Bits

                        <e>Click to browse!""", cachedArmorDyes.size());
            }
        });

        set(new GUIClickableItem(31) {
            @Override
            public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                new GUIBitsSubCategorys(cachedAllExclusives, "All Fire Sales & Exclusives", new GUIFIRESales()).open(p);
            }

            @Override
            public ItemStack.Builder getItem(HypixelPlayer p) {
                return ItemStacks.enchanted(ItemStacks.item(Material.NETHER_STAR, """
                        <6><l>ALL FIRE SALES & EXCLUSIVES
                        <7>Browse every single exclusive skin
                        <7>and dye in one full archive!

                        <7>Total Items: <b>{}
                        <7>Currency: <b>Bits

                        <e>Click to browse all!""", cachedAllExclusives.size()));
            }
        });

        set(new GUIClickableItem(49) {
            @Override
            public void run(InventoryPreClickEvent e, HypixelPlayer p) {
                p.openBook(Book.builder()
                        .addPage(Component.text("Purchase ranks, gems and more on our webstore!")
                                .appendNewline()
                                .appendNewline()
                                .append(Component.text("      "))
                                .append(Component.text("VISIT STORE").clickEvent(ClickEvent.openUrl("http://bit.ly/4aG54lt")).color(TextColor.fromHexString("#00AAAA"))))
                        .build()
                );
            }

            @Override
            public ItemStack.Builder getItem(HypixelPlayer p) {
                SkyBlockPlayer player = (SkyBlockPlayer) p;
                return ItemStacks.enchanted(ItemStacks.item(Material.EMERALD, """
                        <a>Community Shop
                        <8>Elizabeth

                        <7>Gems: <a>{:,}
                        <8>Purchase on store.hypixel.net!

                        <7>Bits: <b>{:,}
                        <8>Earn from skills, kills & level ups!

                        <7>Fame Rank: <e>
                        <8>Rank up by spending gems & bits!
                        <e>Click to get link!""", player.getGems(), player.getBits()));
            }
        });
        updateItemStacks(getInventory(), getPlayer());
    }

    @Override
    public boolean allowHotkeying() {
        return false;
    }

    @Override
    public void onClose(InventoryCloseEvent e, CloseReason reason) {
    }

    @Override
    public void suddenlyQuit(Inventory inventory, HypixelPlayer player) {
    }

    @Override
    public void onBottomClick(InventoryPreClickEvent e) {
    }
}