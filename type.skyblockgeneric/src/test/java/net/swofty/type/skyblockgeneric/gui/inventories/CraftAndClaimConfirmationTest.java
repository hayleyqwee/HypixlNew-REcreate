package net.swofty.type.skyblockgeneric.gui.inventories;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.gui.v2.ViewNavigator;
import net.swofty.type.generic.gui.v2.ViewSession;
import net.swofty.type.generic.gui.v2.context.RawClickContext;
import net.swofty.type.generic.user.categories.Rank;
import net.swofty.type.skyblockgeneric.event.actions.player.gui.ActionPlayerCloseVanillaCrafting;
import net.swofty.type.skyblockgeneric.event.actions.player.gui.ActionPlayerInteractWithCrafting;
import net.swofty.type.skyblockgeneric.gui.inventories.sbmenu.GUICrafting;
import net.swofty.type.skyblockgeneric.item.ConfigurableSkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.LoreUpdateComponent;
import net.swofty.type.skyblockgeneric.item.crafting.ShapelessRecipe;
import net.swofty.type.skyblockgeneric.item.crafting.SkyBlockRecipe;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CraftAndClaimConfirmationTest {
    private static final Map<String, ConfigurableSkyBlockItem> previous = new HashMap<>();
    private final AtomicInteger claims = new AtomicInteger();
    private SkyBlockPlayer player;
    private ShapelessRecipe recipe;

    @BeforeAll static void initialize() {
        MinecraftServer.init();
        Text.translationKeyLookup(key -> key.endsWith(".1"));
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        registerItem("COAL", Material.COAL);
        registerItem("DIAMOND", Material.DIAMOND);
    }

    private static void registerItem(String id, Material material) {
        previous.put(id, ConfigurableSkyBlockItem.getFromID(id));
        var item = new ConfigurableSkyBlockItem(id, material, List.of(), id, Map.of());
        item.addComponent(new LoreUpdateComponent(List.of(id), true), true);
        item.register();
    }

    @AfterAll static void stop() {
        previous.forEach((id, item) -> {
            if (item == null) ConfigurableSkyBlockItem.getIDs().remove(id);
            else item.register();
        });
        MinecraftServer.stopCleanly();
    }

    @BeforeEach void createPlayer() {
        player = new SkyBlockPlayer(new GameProfile(UUID.randomUUID(), "Confirmations"), new PlayerConnection() {
            @Override public void sendPacket(SendablePacket packet) {}
            @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress("localhost", 25565); }
        }) {
            @Override public Rank getRank() { return Rank.DEFAULT; }
        };
    }

    @AfterEach void closeMenu() {
        ViewNavigator.remove(player);
        ShapelessRecipe.CACHED_RECIPES.remove(recipe);
    }

    private void registerRecipe(ShapelessRecipe testRecipe) {
        recipe = testRecipe.add(ItemType.COAL, 1);
        ShapelessRecipe.CACHED_RECIPES.addFirst(recipe);
    }

    private ViewSession<GUICrafting.CraftingState> openBench(int amount) {
        var session = player.openView(new GUICrafting());
        session.inventory().setItemStack(10, new SkyBlockItem(ItemType.COAL, amount).getItemStack());
        session.refresh();
        return session;
    }

    @Test void rejectedSecondCraftCannotIncreaseAnExistingCursorStack() {
        registerRecipe(new ShapelessRecipe(SkyBlockRecipe.RecipeType.NONE, new SkyBlockItem(ItemType.DIAMOND)) {
            private boolean consumed;
            @Override public SkyBlockItem[] consume(SkyBlockItem[] stacks) {
                if (consumed) throw new IllegalStateException("Rejected");
                consumed = true;
                return super.consume(stacks);
            }
        });
        var session = openBench(2);
        click(session, new Click.Left(23));
        assertEquals(Material.DIAMOND, player.getInventory().getCursorItem().material());
        click(session, new Click.Left(23));
        assertEquals(1, player.getInventory().getCursorItem().amount());
        assertEquals(1, session.inventory().getItemStack(10).amount());
        assertEquals(1, session.state().revision());
    }

    @Test void repeatingAStaleBenchClickCannotConsumeTheSameOperationTwice() {
        registerRecipe(new ShapelessRecipe(SkyBlockRecipe.RecipeType.NONE, new SkyBlockItem(ItemType.DIAMOND)));
        var session = openBench(2);
        var event = new InventoryPreClickEvent(session.inventory(), player, new Click.Left(23));
        var pending = new RawClickContext<>(event, true, player, session.state());
        click(session, new Click.Left(23));
        assertTrue(session.view().onRawClick(pending, session.context()));
        assertTrue(event.isCancelled());
        assertEquals(1, player.getInventory().getCursorItem().amount());
        assertTrue(session.view().onRawClick(pending, session.context()));
        assertEquals(1, player.getInventory().getCursorItem().amount());
        assertEquals(1, session.inventory().getItemStack(10).amount());
        click(session, new Click.Left(23));
        assertEquals(2, player.getInventory().getCursorItem().amount());
        assertTrue(session.inventory().getItemStack(10).isAir());
    }

    @Test void repeatedShiftClickUsesOnlyTheAvailableInputsOnBothGrids() {
        registerRecipe(new ShapelessRecipe(SkyBlockRecipe.RecipeType.NONE, new SkyBlockItem(ItemType.DIAMOND)));
        var session = openBench(2);
        click(session, new Click.LeftShift(23));
        click(session, new Click.LeftShift(23));
        assertTrue(session.inventory().getItemStack(10).isAir());
        assertEquals(2, player.getAmountInInventory(ItemType.DIAMOND));
        session.close(ViewSession.CloseReason.SERVER_EXITED);
        player.getInventory().setItemStack(37, new SkyBlockItem(ItemType.COAL, 2).getItemStack());
        var handler = new ActionPlayerInteractWithCrafting();
        for (int i = 0; i < 2; i++) {
            var event = new InventoryPreClickEvent(player.getInventory(), player, new Click.LeftShift(36));
            handler.run(event);
            assertTrue(event.isCancelled());
        }
        assertTrue(player.getInventory().getItemStack(37).isAir());
        assertEquals(4, player.getAmountInInventory(ItemType.DIAMOND));
    }

    @Test void competingInventoryCraftsCannotSendOneInputToBothCursorAndInventory() throws Exception {
        var entered = new CountDownLatch(2);
        registerRecipe(new ShapelessRecipe(SkyBlockRecipe.RecipeType.NONE, new SkyBlockItem(ItemType.DIAMOND)) {
            @Override public SkyBlockItem[] consume(SkyBlockItem[] stacks) {
                entered.countDown();
                try {
                    entered.await(500, TimeUnit.MILLISECONDS);
                } catch (InterruptedException e) {
                    throw new AssertionError(e);
                }
                return super.consume(stacks);
            }
        });
        var inventory = player.getInventory();
        inventory.setItemStack(37, new SkyBlockItem(ItemType.COAL).getItemStack());
        var handler = new ActionPlayerInteractWithCrafting();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var cursor = executor.submit(() -> handler.run(new InventoryPreClickEvent(inventory, player, new Click.Left(36))));
            var shift = executor.submit(() -> handler.run(new InventoryPreClickEvent(inventory, player, new Click.LeftShift(36))));
            cursor.get(5, TimeUnit.SECONDS);
            shift.get(5, TimeUnit.SECONDS);
        }
        assertTrue(inventory.getItemStack(37).isAir());
        assertEquals(1, player.getAmountInInventory(ItemType.DIAMOND) + inventory.getCursorItem().amount());
    }

    @Test void closingBothGridsReturnsOnlyUnusedInputs() {
        registerRecipe(new ShapelessRecipe(SkyBlockRecipe.RecipeType.NONE, new SkyBlockItem(ItemType.DIAMOND)));
        var session = openBench(2);
        click(session, new Click.Left(23));
        var inventory = player.getInventory();
        var event = new InventoryPreClickEvent(session.inventory(), player, new Click.Left(23));
        var pending = new RawClickContext<>(event, true, player, session.state());
        session.close(ViewSession.CloseReason.PLAYER_EXITED);
        session.view().onRawClick(pending, session.context());
        assertTrue(event.isCancelled());
        assertEquals(1, inventory.getCursorItem().amount());
        assertEquals(1, player.getAmountInInventory(ItemType.COAL));
        inventory.setItemStack(37, new SkyBlockItem(ItemType.COAL, 2).getItemStack());
        var handler = new ActionPlayerInteractWithCrafting();
        handler.run(new InventoryPreClickEvent(inventory, player, new Click.Left(36)));
        var close = new ActionPlayerCloseVanillaCrafting();
        close.run(new InventoryCloseEvent(inventory, player, false));
        close.run(new InventoryCloseEvent(inventory, player, false));
        handler.run(new InventoryPreClickEvent(inventory, player, new Click.Left(36)));
        assertTrue(inventory.getItemStack(37).isAir());
        assertEquals(2, player.getAmountInInventory(ItemType.COAL));
        assertEquals(2, inventory.getCursorItem().amount());
    }

    @Test void autoClaimOnCloseSurvivesReturningThroughTheMenuStack() {
        var state = new ClaimRewardView.State(ItemType.DIAMOND, claims::incrementAndGet);
        player.openView(new ClaimRewardView(), state);
        player.openView(new GUICrafting());
        assertEquals(1, claims.get());
        var navigator = ViewNavigator.get(player);
        assertTrue(navigator.pop());
        var restored = navigator.getCurrentSession();
        click(restored, new Click.Left(22));
        restored.close(ViewSession.CloseReason.PLAYER_EXITED);
        assertEquals(1, claims.get());
        assertEquals(1, player.getAmountInInventory(ItemType.DIAMOND));
    }

    @Test void competingRewardClickAndCloseGrantOnce() throws Exception {
        var state = new ClaimRewardView.State(ItemType.DIAMOND, claims::incrementAndGet);
        var session = player.openView(new ClaimRewardView(), state);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var click = executor.submit(() -> {
                start.await();
                session.onPreClickEvent(new InventoryPreClickEvent(session.inventory(), player, new Click.Left(22)));
                return null;
            });
            var close = executor.submit(() -> {
                start.await();
                session.close(ViewSession.CloseReason.PLAYER_EXITED);
                return null;
            });
            start.countDown();
            click.get(5, TimeUnit.SECONDS);
            close.get(5, TimeUnit.SECONDS);
        }
        assertEquals(1, claims.get());
        assertEquals(1, player.getAmountInInventory(ItemType.DIAMOND));
    }

    @Test void repeatedRewardClicksAndCloseOnlyGrantOnce() {
        var state = new ClaimRewardView.State(ItemType.DIAMOND, claims::incrementAndGet);
        var session = player.openView(new ClaimRewardView(), state);
        click(session, new Click.Left(22));
        click(session, new Click.Left(22));
        session.close(ViewSession.CloseReason.PLAYER_EXITED);
        assertEquals(1, claims.get());
        assertEquals(1, player.getAmountInInventory(ItemType.DIAMOND));
    }

    @Test void rejectedRewardCannotBeAutoClaimedByClosingTheMenu() {
        var state = new ClaimRewardView.State(new SkyBlockItem(ItemType.DIAMOND), () -> false, claims::incrementAndGet);
        var session = player.openView(new ClaimRewardView(), state);
        click(session, new Click.Left(22));
        session.close(ViewSession.CloseReason.PLAYER_EXITED);
        assertEquals(0, claims.get());
        assertEquals(0, player.getAmountInInventory(ItemType.DIAMOND));
    }

    private void click(ViewSession<?> session, Click click) {
        var event = new InventoryPreClickEvent(session.inventory(), player, click);
        session.onPreClickEvent(event);
        assertTrue(event.isCancelled());
    }
}
