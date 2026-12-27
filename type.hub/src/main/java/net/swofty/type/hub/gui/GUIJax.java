package net.swofty.type.hub.gui;

import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.inventory.ItemStacks;
import net.swofty.type.generic.gui.v2.ViewLayout;
import net.swofty.type.generic.gui.v2.context.ClickContext;
import net.swofty.type.generic.gui.v2.context.ViewContext;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.skyblockgeneric.collection.CollectionCategories;
import net.swofty.type.skyblockgeneric.collection.CustomCollectionAward;
import net.swofty.type.skyblockgeneric.data.datapoints.DatapointQuiver.PlayerQuiver;
import net.swofty.type.skyblockgeneric.gui.ShopView;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.bags.GUIQuiver;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.ItemRequirementsComponent.Requirement;
import net.swofty.type.skyblockgeneric.item.components.ItemRequirementsComponent.Type;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.shop.ShopPrice;
import net.swofty.type.skyblockgeneric.shop.type.CoinShopPrice;
import net.swofty.type.skyblockgeneric.shop.type.ItemShopPrice;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;

import java.util.ArrayList;
import java.util.List;

import static net.swofty.commons.skyblock.item.ItemType.*;

public class GUIJax extends ShopView {
    private static final int ARROW_PACK = 64;
    private static final int COLLECTION_TIER = 7;
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23};
    private static final List<Offer> OFFERS = List.of(
            new Offer("ARROW_SWAPPER", "Arrow Swapper", false, new CoinShopPrice(1000), 1, 0, null, 0),
            new Offer("FLINT_ARROW", "Flint Arrow", true, new CoinShopPrice(320), 1, 0, null, 0),
            arrow("REINFORCED_IRON_ARROW", "Reinforced Iron Arrow", ENCHANTED_IRON_INGOT, 1, 1, 4, null),
            arrow("GOLD_TIPPED_ARROW", "Gold-tipped Arrow", ENCHANTED_GOLD_INGOT, 1, 1, 8, null),
            arrow("REDSTONE_TIPPED_ARROW", "Redstone-tipped Arrow", ENCHANTED_REDSTONE, 1, 1, 13, null),
            arrow("EMERALD_TIPPED_ARROW", "Emerald-tipped Arrow", ENCHANTED_EMERALD, 1, 2, 18, null),
            arrow("BOUNCY_ARROW", "Bouncy Arrow", ENCHANTED_SLIME_BALL, 2, 2, 20, SLIME_BALL),
            arrow("ICY_ARROW", "Icy Arrow", ENCHANTED_ICE, 2, 2, 21, ICE),
            arrow("ARMORSHRED_ARROW", "Armorshred Arrow", ENCHANTED_SAND, 2, 3, 22, SAND),
            arrow("EXPLOSIVE_ARROW", "Explosive Arrow", ENCHANTED_GUNPOWDER, 2, 3, 23, COAL),
            new Offer("GLUE_ARROW", "Glue Arrow", true, new ItemShopPrice(ENCHANTED_STRING, 2), 3, 24, null, 3),
            new Offer("NANSORB_ARROW", "Nansorb Arrow", true, null, 3, 25, CACTUS, 0)
    );

    public GUIJax() {
        super("Forge Arrows", SLOTS);
    }

    @Override
    public void initializeShopItems() {
        for (Offer offer : OFFERS) {
            ItemType type = ItemType.get(offer.id());
            SkyBlockItem item = offer.price() == null || type == null || ConfigurableSkyBlockItem.getFromID(offer.id()) == null
                    ? null : new SkyBlockItem(type);
            if (offer.isArrow() && !PlayerQuiver.isArrow(item)) item = null;
            attachItem(new ShopItem(item, offer.isArrow() ? ARROW_PACK : 1, offer.price(), false, false));
        }
    }

    @Override
    protected ItemStack.Builder renderItem(ShopItem item, int index, HypixelPlayer p) {
        SkyBlockPlayer player = (SkyBlockPlayer) p;
        Offer offer = OFFERS.get(index);
        List<Text> unmet = unmetRequirements(player, offer);
        if (item.getItem() != null && unmet.isEmpty() && !offer.isArrow()) {
            return super.renderItem(item, index, p);
        }

        ItemStack.Builder icon = item.getItem() != null && unmet.isEmpty()
                ? PlayerItemUpdater.playerUpdate(player, item.getItem().getItemStackBuilder().build()).amount(item.getAmount())
                : ItemStacks.named(Material.BARRIER, "<c>{}", offer.name());
        List<Text> lore = new ArrayList<>();
        if (offer.isArrow()) lore.add(Text.of("<b>Added directly to your quiver!"));
        if (item.getPrice() != null) {
            lore.add(Text.empty());
            lore.add(Text.of("<7>Cost"));
            lore.addAll(item.getPrice().getGUIDisplay());
        }
        lore.add(Text.empty());
        lore.addAll(unmet);
        if (item.getItem() == null) lore.add(Text.of("<c>Unavailable"));
        else if (unmet.isEmpty()) lore.add(Text.of("<e>Click to buy into quiver!"));
        return ItemStacks.appendLore(icon, lore);
    }

    @Override
    protected void onItemClick(ClickContext<State> click, ViewContext ctx, ShopItem item, int index) {
        if (!(click.click() instanceof Click.Left)) return;
        SkyBlockPlayer player = (SkyBlockPlayer) ctx.player();
        Offer offer = OFFERS.get(index);
        if (item.getItem() == null || !unmetRequirements(player, offer).isEmpty()) return;
        if (!offer.isArrow()) {
            super.onItemClick(click, ctx, item, index);
            return;
        }

        PlayerQuiver quiver = player.getQuiver();
        ItemType type = item.getItem().getItemType();
        int slots = quiverSlots(player);
        int room = 0;
        for (int slot = 0; slot < slots; slot++) {
            SkyBlockItem stored = quiver.getInSlot(slot);
            if (isEmpty(stored)) room += ARROW_PACK;
            else if (PlayerQuiver.getArrowType(stored) == type) room += Math.max(0, ARROW_PACK - stored.getAmount());
        }
        if (room < item.getAmount()) {
            player.sendMessage("<c>You don't have enough room in your quiver!");
            return;
        }
        ShopPrice price = item.getPrice();
        if (!price.canAfford(player)) {
            player.sendMessage("<c>You can't afford this trade!");
            return;
        }

        price.processPurchase(player);
        int remaining = item.getAmount();
        for (int slot = 0; slot < slots && remaining > 0; slot++) {
            SkyBlockItem stored = quiver.getInSlot(slot);
            if (isEmpty(stored) || PlayerQuiver.getArrowType(stored) != type) continue;
            int added = Math.min(remaining, Math.max(0, ARROW_PACK - stored.getAmount()));
            stored.setAmount(stored.getAmount() + added);
            remaining -= added;
        }
        for (int slot = 0; slot < slots && remaining > 0; slot++) {
            if (!isEmpty(quiver.getInSlot(slot))) continue;
            SkyBlockItem stack = item.getItem().clone();
            int added = Math.min(remaining, ARROW_PACK);
            stack.setAmount(added);
            quiver.getQuiverMap().put(slot, stack);
            remaining -= added;
        }
        player.playSuccessSound();
        ctx.session(Object.class).refresh();
    }

    @Override
    protected void layoutCustom(ViewLayout<State> layout, State state, ViewContext ctx) {
        super.layoutCustom(layout, state, ctx);
        layout.slot(50, (s, c) -> ItemStacks.item(Material.ARROW, "<a>Open Quiver\n\n<e>Click to open!"),
                (click, c) -> {
                    if (quiverSlots((SkyBlockPlayer) c.player()) > 0) c.navigator().push(new GUIQuiver());
                });
    }

    private static int quiverSlots(SkyBlockPlayer player) {
        if (!player.hasCustomCollectionAward(CustomCollectionAward.QUIVER)) return 0;
        return 18 + (player.hasCustomCollectionAward(CustomCollectionAward.QUIVER_UPGRADE_1) ? 9 : 0)
                + (player.hasCustomCollectionAward(CustomCollectionAward.QUIVER_UPGRADE_2) ? 9 : 0);
    }

    private static boolean isEmpty(SkyBlockItem item) {
        return item == null || item.isNA() || item.isAir() || item.getAmount() <= 0;
    }

    private static List<Text> unmetRequirements(SkyBlockPlayer player, Offer offer) {
        List<Text> unmet = new ArrayList<>();
        if (player.getArcheryPracticeData().getTargetPracticeLevel().getLevelNumber() <= offer.practice()) {
            unmet.add(Text.of("<c>Requires Target Practice {:roman} completion", offer.practice()));
        }
        if (offer.combat() > 0 && !new Requirement(Type.SKILL, "COMBAT", offer.combat(), null).isMet(player)) {
            unmet.add(Text.of("<c>Requires Combat {:roman}", offer.combat()));
        }
        if (offer.collection() != null) {
            var category = CollectionCategories.getCategory(offer.collection());
            var collection = category == null ? null : category.getCollection(offer.collection());
            if (collection == null || collection.rewards().length < COLLECTION_TIER
                    || player.getCollection().get(offer.collection()) < collection.rewards()[COLLECTION_TIER - 1].requirement()) {
                unmet.add(Text.of("<c>Requires {} Collection VII", offer.collection().getDisplayName()));
            }
        }
        if (offer.spiderSlayer() > 0 && !new Requirement(Type.SLAYER, "TARANTULA_BROODFATHER", offer.spiderSlayer(), null).isMet(player)) {
            unmet.add(Text.of("<c>Requires Spider Slayer {:roman}", offer.spiderSlayer()));
        }
        return unmet;
    }

    private static Offer arrow(String id, String name, ItemType currency, int price, int practice, int combat, ItemType collection) {
        return new Offer(id, name, true, new ItemShopPrice(currency, price), practice, combat, collection, 0);
    }

    private record Offer(String id, String name, boolean isArrow, ShopPrice price, int practice, int combat,
                         ItemType collection, int spiderSlayer) {}
}
