package net.swofty.type.skyblockgeneric.user;

import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.entity.RelativeFlags;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.inventory.TransactionOption;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.play.UpdateHealthPacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import net.swofty.commons.ServerType;
import net.minestom.server.tag.Tag;
import net.swofty.commons.skyblock.PlayerShopData;
import net.swofty.commons.skyblock.SkyBlockPlayerProfiles;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.Rarity;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.skyblock.statistics.ItemStatistic;
import net.swofty.commons.text.Text;
import net.swofty.type.generic.HypixelConst;
import net.swofty.type.generic.data.HypixelDataHandler;
import net.swofty.type.generic.data.datapoints.*;
import net.swofty.type.generic.gui.inventory.HypixelInventoryGUI;
import net.swofty.type.generic.user.HypixelPlayer;
import net.swofty.type.skyblockgeneric.SkyBlockGenericLoader;
import net.swofty.type.skyblockgeneric.bazaar.BazaarConnector;
import net.swofty.type.skyblockgeneric.collection.CustomCollectionAward;
import net.swofty.type.skyblockgeneric.data.SkyBlockDataHandler;
import net.swofty.type.skyblockgeneric.data.datapoints.*;
import net.swofty.type.skyblockgeneric.data.monogdb.CoopDatabase;
import net.swofty.type.generic.entity.drop.ItemDrops;
import net.swofty.type.skyblockgeneric.entity.DroppedItemEntityImpl;
import net.swofty.type.skyblockgeneric.event.actions.player.ActionPlayerChangeHypixelMenuDisplay;
import net.swofty.type.skyblockgeneric.event.value.SkyBlockValueEvent;
import net.swofty.type.skyblockgeneric.event.value.ValueUpdateEvent;
import net.swofty.type.skyblockgeneric.event.value.events.MaxHealthValueUpdateEvent;
import net.swofty.type.skyblockgeneric.event.value.events.MiningValueUpdateEvent;
import net.swofty.type.skyblockgeneric.garden.SkyBlockEditableWorldHandle;
import net.swofty.type.skyblockgeneric.garden.SkyBlockGardenHandle;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.SkyBlockItemComponent;
import net.swofty.type.skyblockgeneric.item.TieredTalismansRegistry;
import net.swofty.type.skyblockgeneric.item.components.AbiphoneComponent;
import net.swofty.type.skyblockgeneric.item.components.AccessoryComponent;
import net.swofty.type.skyblockgeneric.item.components.ConstantStatisticsComponent;
import net.swofty.type.skyblockgeneric.item.components.ItemRequirementsComponent;
import net.swofty.type.skyblockgeneric.item.components.SackComponent;
import net.swofty.type.skyblockgeneric.item.set.ArmorSetRegistry;
import net.swofty.type.skyblockgeneric.item.set.impl.ArmorSetContext;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemOrigin;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.levels.CustomLevelAward;
import net.swofty.type.skyblockgeneric.levels.SkyBlockEmblems;
import net.swofty.type.skyblockgeneric.levels.abstr.SkyBlockLevelCauseAbstr;
import net.swofty.type.skyblockgeneric.mission.MissionData;
import net.swofty.type.skyblockgeneric.noteblock.SkyBlockSongsHandler;
import net.swofty.type.skyblockgeneric.region.SkyBlockRegion;
import net.swofty.type.skyblockgeneric.region.mining.MineableBlock;
import net.swofty.type.skyblockgeneric.region.mining.handler.SkyBlockMiningHandler;
import net.swofty.type.skyblockgeneric.skill.skills.RunecraftingSkill;
import net.swofty.type.skyblockgeneric.user.island.SkyBlockIsland;
import net.swofty.type.skyblockgeneric.user.statistics.PlayerStatistics;
import net.swofty.type.skyblockgeneric.utility.DeathMessageCreator;
import net.swofty.type.skyblockgeneric.utility.PlayerInventoryCrafting;
import net.swofty.type.skyblockgeneric.warps.TravelScrollIslands;
import org.intellij.lang.annotations.MagicConstant;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
public class SkyBlockPlayer extends HypixelPlayer {
    private static final float WITHER_SHIELD_VITALITY_COST = 50f;
    private static final int WITHER_SHIELD_DURATION_TICKS = 100;

    @Override
    public void sendTo(ServerType type, boolean force) {
        TravelScrollIslands island = TravelScrollIslands.getFromType(type);
        if (island != null && !island.ensureCanAccess(this)) return;
        super.sendTo(type, force);
    }

    private final PlayerAbilityHandler abilityHandler = new PlayerAbilityHandler(this);
    @Getter
    private final PlayerStatistics statistics = new PlayerStatistics(this);
    public float health = 100;
    @Setter
    public boolean isBankDelayed = false;
    @Setter
    private float mana = 100;
    private float spentVitality;
    private Task healingWandTask;
    private Task witherShieldExpiry;
    private float witherShieldRemaining;
    @Setter
    private boolean inLaunchpad = false;
    @Setter
    public boolean bypassBuild = false;
    @Setter
    public boolean speedManaged = false;
    @Setter
    private SkyBlockIsland skyBlockIsland;
    @Setter
    private SkyBlockGardenHandle skyBlockGarden;
    private static final Tag<Integer> fallHeight = Tag.Integer("fallHeight");

    private static final Pattern SACK_PATTERN = Pattern.compile("^(?:(SMALL|MEDIUM|LARGE|ENCHANTED)_)?(.+?)_SACK$");


    public SkyBlockPlayer(@NotNull GameProfile gameProfile, @NotNull PlayerConnection playerConnection) {
        super(playerConnection, gameProfile);
    }

	public SkyBlockDataHandler getSkyblockDataHandler() {
        return SkyBlockDataHandler.getUser(this.getUuid());
    }

    public DatapointMuseum.MuseumData getMuseumData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.MUSEUM_DATA, DatapointMuseum.class).getValue();
    }

    public SkyBlockSongsHandler getSongHandler() {
        return new SkyBlockSongsHandler(this);
    }

    public FairySoulHandler getFairySoulHandler() {
        return new FairySoulHandler(this);
    }

    public @Nullable SkyBlockPlayerProfiles getProfiles() {
        return SkyBlockPlayerProfiles.get(this.getUuid());
    }

    public DatapointPetData.UserPetData getPetData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.PET_DATA, DatapointPetData.class).getValue();
    }

    public MissionData getMissionData() {
        MissionData data = getSkyblockDataHandler().get(SkyBlockDataHandler.Data.MISSION_DATA, DatapointMissionData.class).getValue();
        data.setSkyBlockPlayer(this);
        return data;
    }

    @Override
    public @NotNull CompletableFuture<Void> teleport(@NotNull Pos position, @NotNull Vec velocity, long @Nullable [] chunks,
                                                                              @MagicConstant(flagsFromClass = RelativeFlags.class) int flags,
                                                                              boolean shouldConfirm) {
        closeInventoryIfNeeded();
        setFallHeight(position.blockY());
        return super.teleport(position, velocity, chunks, flags, shouldConfirm);
    }

    public void setFallHeight(int fallHeight) {
        setTag(SkyBlockPlayer.fallHeight, fallHeight);
    }

    public Integer getFallHeight() {
        return getTag(SkyBlockPlayer.fallHeight);
    }

    @Override
    public Text getFullDisplayName() {
        DatapointSkyBlockExperience.PlayerSkyBlockExperience experience = getSkyBlockExperience();
        SkyBlockEmblems.SkyBlockEmblem emblem = experience.getEmblem();
        return getFullDisplayName(emblem, experience.getLevel().getColor());
    }

    public Text getFullDisplayName(String levelColor) {
        DatapointSkyBlockExperience.PlayerSkyBlockExperience experience = getSkyBlockExperience();
        return getFullDisplayName(experience.getEmblem(), levelColor);
    }

    public Text getFullDisplayName(SkyBlockEmblems.SkyBlockEmblem displayEmblem) {
        DatapointSkyBlockExperience.PlayerSkyBlockExperience experience = getSkyBlockExperience();
        return getFullDisplayName(displayEmblem, experience.getLevel().getColor());
    }

    public DatapointArcheryPractice.ArcheryPracticeData getArcheryPracticeData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.ARCHERY_PRACTICE, DatapointArcheryPractice.class).getValue();
    }

    public Text getFullDisplayName(SkyBlockEmblems.SkyBlockEmblem displayEmblem, String levelColor) {
        DatapointSkyBlockExperience.PlayerSkyBlockExperience experience = getSkyBlockExperience();

        Text prefix = Text.of("<8>[" + levelColor + "{}<8>] ", experience.getLevel());
        if (displayEmblem != null) {
            prefix = prefix.append("{} ", displayEmblem.emblem());
        }
        return prefix.append("{}", getRank().displayName(getUsername()));
    }

    public PlayerShopData getShoppingData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SHOPPING_DATA, DatapointShopData.class).getValue();
    }

    public DatapointCollection.PlayerCollection getCollection() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.COLLECTION, DatapointCollection.class).getValue();
    }

    public DatapointHunting.HuntingData getHuntingData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.HUNTING, DatapointHunting.class).getValue();
    }

    public DatapointSkills.PlayerSkills getSkills() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SKILLS, DatapointSkills.class).getValue().attach(this);
    }

    public boolean isOnIsland() {
        return getInstance() != null
                && getInstance() != HypixelConst.getInstanceContainer()
                && getInstance() != HypixelConst.getEmptyInstance();
    }

    public boolean isOnGarden() {
        return skyBlockGarden != null
                && HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_GARDEN
                && isOnIsland();
    }

    public @Nullable SkyBlockEditableWorldHandle getEditableWorldHandle() {
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_GARDEN && skyBlockGarden != null) {
            return skyBlockGarden;
        }
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_ISLAND) {
            return skyBlockIsland;
        }
        return null;
    }

    public @Nullable SkyBlockItem getArrow() {
        int slot = getInventoryArrowSlot();
        if (slot != -1) return getInventoryArrow(getInventory().getItemStack(slot));
        return hasCustomCollectionAward(CustomCollectionAward.QUIVER) ? getQuiver().getActiveArrow() : null;
    }

    private int getInventoryArrowSlot() {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = getInventory().getItemStack(i);
            if (stack.material() == Material.ARROW || stack.material() == Material.TIPPED_ARROW
                    || stack.material() == Material.SPECTRAL_ARROW
                    || (SkyBlockItem.isSkyBlockItem(stack) && DatapointQuiver.PlayerQuiver.isArrow(new SkyBlockItem(stack)))) return i;
        }
        return -1;
    }

    private static SkyBlockItem getInventoryArrow(ItemStack stack) {
        if (SkyBlockItem.isSkyBlockItem(stack)) return new SkyBlockItem(stack);
        if (stack.material() == Material.ARROW) return new SkyBlockItem(ItemType.FLINT_ARROW, stack.amount());
        SkyBlockItem arrow = new SkyBlockItem(stack.material());
        arrow.setAmount(stack.amount());
        return arrow;
    }

    public int getAmountOfEmptySlots() {
        int amountOfEmptySlots = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = getInventory().getItemStack(i);
            if (stack.material() == Material.AIR) amountOfEmptySlots++;
        }
        return amountOfEmptySlots;
    }

    public boolean hasEmptySlots(int amount) {
        return getAmountOfEmptySlots() >= amount;
    }

    public @Nullable SkyBlockItem getAndConsumeArrow() {
        int slot = getInventoryArrowSlot();
        SkyBlockItem arrow;
        if (slot != -1) {
            ItemStack stack = getInventory().getItemStack(slot);
            arrow = getInventoryArrow(stack);
            arrow.setAmount(1);
            getInventory().setItemStack(slot, stack.amount() == 1 ? ItemStack.AIR : stack.withAmount(stack.amount() - 1));
        } else {
            if (!hasCustomCollectionAward(CustomCollectionAward.QUIVER)) return null;
            DatapointQuiver.PlayerQuiver quiver = getQuiver();
            arrow = quiver.consumeArrow();
            if (arrow == null) return null;
            getSkyblockDataHandler().get(SkyBlockDataHandler.Data.QUIVER, DatapointQuiver.class).setValue(quiver);
        }
        ActionPlayerChangeHypixelMenuDisplay.runCheck(this);
        return arrow;
    }

    public boolean hasTalisman(ItemType talisman) {
        return getTalismans().stream().anyMatch(talisman1 -> talisman1 == talisman);
    }

    public List<ItemType> getTalismans() {
        return getActiveAccessories().stream()
                .filter(item -> item.hasComponent(AccessoryComponent.class))
                .map(item -> item.getAttributeHandler().getPotentialType()).toList();
    }

    public List<SkyBlockItem> getActiveAccessories() {
        List<SkyBlockItem> accessories = new ArrayList<>(getAccessoryBag().getAllAccessories());
        Stream.of(getAllInventoryItems())
                .filter(item -> item.hasComponent(AccessoryComponent.class)
                        || item.hasComponent(ConstantStatisticsComponent.class))
                .forEach(accessories::add);
        accessories.removeIf(item -> item.hasComponent(ItemRequirementsComponent.class)
                && !item.getComponent(ItemRequirementsComponent.class).canUse(this));
        return DatapointAccessoryBag.PlayerAccessoryBag.getUniqueAccessories(accessories);
    }

    public Integer getMagicalPower() {

        int magicalPower = 0;

        for (SkyBlockItem accessory : getAccessoryBag().getUniqueAccessories()) {
            if (!accessory.hasComponent(AccessoryComponent.class)) continue;
            Rarity taliRarity = accessory.getAttributeHandler().getRarity();
            if (accessory.getAttributeHandler().isRecombobulated()) taliRarity = taliRarity.upgrade();
            int accessoryPower = switch (taliRarity) {
                case COMMON -> 3;
                case UNCOMMON -> 5;
                case RARE -> 8;
                case EPIC -> 12;
                case LEGENDARY -> 16;
                case MYTHIC -> 22;
                default -> 0;
            };
            if (accessory.getAttributeHandler().getPotentialType() == ItemType.HEGEMONY_ARTIFACT) accessoryPower *= 2;
            magicalPower += accessoryPower;
            if (TieredTalismansRegistry.getTieredTalisman(accessory.getAttributeHandler().getPotentialType())
                    == TieredTalismansRegistry.ABICASES) {
                magicalPower += Stream.of(getAllInventoryItems())
                        .filter(item -> item.hasComponent(AbiphoneComponent.class))
                        .mapToInt(item -> item.getAttributeHandler().getAbiphoneNPCs().size())
                        .max().orElse(0) / 2;
            }
        }
        return magicalPower;
    }

    public void setMuseumData(DatapointMuseum.MuseumData data) {
        getSkyblockDataHandler().get(SkyBlockDataHandler.Data.MUSEUM_DATA, DatapointMuseum.class).setValue(data);
    }

    public SkyBlockItem[] getAllInventoryItems() {
        return Stream.of(getInventory().getItemStacks())
                .map(SkyBlockItem::new)
                .toArray(SkyBlockItem[]::new);
    }

    public Map<Integer, SkyBlockItem> getAllOfComponentInInventory(Class<? extends SkyBlockItemComponent> component) {
        Map<Integer, SkyBlockItem> map = new HashMap<>();

        for (int i = 0; i < 36; i++) {
            ItemStack stack = getInventory().getItemStack(i);
            SkyBlockItem item = new SkyBlockItem(stack);
            if (item.getAttributeHandler().getPotentialType() == null) continue;

            if (item.hasComponent(component)) {
                map.put(i, item);
            }
        }

        return map;
    }

    public Map<Integer, Integer> getAllOfTypeInInventory(ItemType type) {
        Map<Integer, Integer> map = new HashMap<>();

        for (int i = 0; i < 36; i++) {
            ItemStack stack = getInventory().getItemStack(i);
            SkyBlockItem item = new SkyBlockItem(stack);
            if (item.getAttributeHandler().getPotentialType() == null) continue;

            if (item.getAttributeHandler().getPotentialType() == type) {
                map.put(i, stack.amount());
            }
        }

        return map;
    }

    public void setItemInHand(@Nullable SkyBlockItem item) {
        if (item == null) {
            setItemInHand(PlayerHand.MAIN, ItemStack.of(Material.AIR));
            return;
        }

        setItemInHand(PlayerHand.MAIN, PlayerItemUpdater.playerUpdate(this, item.getItemStack()).build());
    }

    public int getAmountInInventory(ItemType type) {
        return getAllOfTypeInInventory(type).values().stream().mapToInt(Integer::intValue).sum();
    }

    public boolean removeItemFromPlayer(ItemType type, int amount) {
        int inventoryAmount = getAmountInInventory(type);
        int sacksAmount = getSackItems().getAmount(type);
        int leftToTakeFromSacks = amount - inventoryAmount;

        if ((inventoryAmount + sacksAmount) < amount) return false;

        if (inventoryAmount >= amount) {
            takeItem(type, amount);
        } else if (inventoryAmount >= 1) {
            takeItem(type, inventoryAmount);
            getSackItems().decrease(type, leftToTakeFromSacks);
        } else {
            getSackItems().decrease(type, sacksAmount);
        }

        return true;
    }

    public boolean removeItemsFromPlayer(Map<ItemType, Integer> items) {
        for (Map.Entry<ItemType, Integer> item : items.entrySet()) {
            int amount = item.getValue();
            ItemType type = item.getKey();

            int inventoryAmount = getAmountInInventory(type);
            int sacksAmount = getSackItems().getAmount(type);

            if ((inventoryAmount + sacksAmount) < amount) return false;
        }
        for (Map.Entry<ItemType, Integer> item : items.entrySet()) {
            removeItemFromPlayer(item.getKey(), item.getValue());
        }
        return true;
    }

    public boolean isCoop() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.IS_COOP, DatapointBoolean.class).getValue();
    }

    public ProfileMode getProfileMode() {
        return ProfileMode.fromStored(getSkyblockDataHandler()
                .get(SkyBlockDataHandler.Data.PROFILE_MODE, net.swofty.type.generic.data.datapoints.DatapointString.class)
                .getValue());
    }

    public boolean isIronman() {
        return getProfileMode() == ProfileMode.IRONMAN;
    }

    public CoopDatabase.Coop getCoop() {
        return CoopDatabase.getFromMember(getUuid());
    }

    public @Nullable ArmorSetRegistry getArmorSet() {
        return ArmorSetRegistry.getArmorSet(
                ArmorSetContext.getUsableItemType(this, new SkyBlockItem(getBoots())),
                ArmorSetContext.getUsableItemType(this, new SkyBlockItem(getLeggings())),
                ArmorSetContext.getUsableItemType(this, new SkyBlockItem(getChestplate())),
                ArmorSetContext.getUsableItemType(this, new SkyBlockItem(getHelmet())));
    }

    public int getRuneLevel() {
        return RunecraftingSkill.getUnlockedRune(this);
    }

    public boolean isWearingItem(SkyBlockItem item) {
        SkyBlockItem[] armor = getArmor();

        for (SkyBlockItem armorItem : armor) {
            if (armorItem == null) continue;
            if (armorItem.getAttributeHandler().getPotentialType() == item.getAttributeHandler().getPotentialType()) {
                return true;
            }
        }

        return false;
    }

    public SkyBlockItem[] getArmor() {
        return new SkyBlockItem[] {
                new SkyBlockItem(getHelmet()),
                new SkyBlockItem(getChestplate()),
                new SkyBlockItem(getLeggings()),
                new SkyBlockItem(getBoots())
        };
    }

    public SkyBlockItem updateItem(PlayerItemOrigin origin, Consumer<SkyBlockItem> update) {
        ItemStack toUpdate = origin.getStack(this);
        if (toUpdate == null) return null;

        SkyBlockItem item = new SkyBlockItem(toUpdate);
        update.accept(item);

        origin.setStack(this, PlayerItemUpdater.playerUpdate(this, item.getItemStack()).build());
        return item;
    }

    public SkyBlockItem updateItemInSlot(int slot, Consumer<SkyBlockItem> update) {
        ItemStack toUpdate = getInventory().getItemStack(slot);
        if (toUpdate == null) return null;

        SkyBlockItem item = new SkyBlockItem(toUpdate);
        update.accept(item);

        getInventory().setItemStack(slot, PlayerItemUpdater.playerUpdate(this, item.getItemStack()).build());
        return item;
    }

    public @Nullable SkyBlockRegion getRegion() {
        if (HypixelConst.getTypeLoader().getType() == ServerType.SKYBLOCK_GARDEN) {
            return SkyBlockRegion.getGardenRegion();
        }
        if (getEditableWorldHandle() != null) return SkyBlockRegion.getIslandRegion();
        return SkyBlockRegion.getRegionOfPosition(this.getPosition());
    }

    public void addAndUpdateItem(@Nullable List<SkyBlockItem> items) {
        if (items == null) return;
        for (SkyBlockItem item : items) {
            addAndUpdateItem(item);
        }
    }

    public void addAndUpdateItem(@Nullable SkyBlockItem item) {
        if (item == null) return;
        if (item.isNA()) return;

        ItemStack toAdd = PlayerItemUpdater.playerUpdate(
                this,
                item.getItemStack(),
                true).build();

        // Check if inventory can fit the item
        if (canFitItem(toAdd)) {
            this.getInventory().addItemStack(toAdd);
        } else {
            // Add to stash since inventory is full
            addToStash(item);
        }
    }

    public void addAndUpdateItem(UnderstandableSkyBlockItem item) {
        addAndUpdateItem(new SkyBlockItem(item));
    }

    public void addAndUpdateItem(ItemType item) {
        addAndUpdateItem(new SkyBlockItem(item));
    }

    public void addAndUpdateItem(ItemType item, int amount) {
        for (int i = 0; i < amount; i++) {
            addAndUpdateItem(new SkyBlockItem(item));
        }
    }

    public void addAndUpdateItem(ItemStack item) {
        addAndUpdateItem(new SkyBlockItem(item));
    }

    public void giveLoot(SkyBlockItem item, int amount, @Nullable Pos source) {
        ItemType type = item.getAttributeHandler().getPotentialType();
        if (type != null && canInsertItemIntoSacks(type, amount)) {
            getSackItems().increase(type, amount);
            return;
        }
        if (getSkyBlockExperience().getLevel().asInt() >= 6) {
            addAndUpdateItem(item);
            return;
        }

        Instance instance = getInstance();
        if (instance == null) {
            addAndUpdateItem(item);
            return;
        }

        Pos origin = source == null ? getPosition() : source;
        Pos[] offsets = {
                new Pos(1, 0, 0), new Pos(-1, 0, 0),
                new Pos(0, 1, 0), new Pos(0, -1, 0),
                new Pos(0, 0, 1), new Pos(0, 0, -1)
        };
        Pos nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Pos offset : offsets) {
            Pos candidate = origin.add(offset);
            if (!instance.getBlock(candidate).air()) continue;
            double distance = candidate.distanceSquared(getPosition());
            if (distance < nearestDistance) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }

        Pos dropPosition = nearest == null ? origin.add(0.5, 1.5, 0.5) : nearest.add(0.5, 0.5, 0.5);
        ItemDrops.dropAt(new DroppedItemEntityImpl(item, this), instance, dropPosition);
    }

    public int countItem(ItemType item) {
        AtomicInteger count = new AtomicInteger();
        getAllOfTypeInInventory(item).forEach((stack, meow) -> count.addAndGet(meow));
        return count.get();
    }

    public boolean takeItem(SkyBlockItem itemToTake) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = getInventory().getItemStack(i);
            SkyBlockItem item = new SkyBlockItem(stack);
            if (item.isSimilar(itemToTake)) {
                getInventory().setItemStack(i, ItemStack.of(Material.AIR));
                return true;
            }
        }

        return false;
    }

    public @Nullable List<SkyBlockItem> takeItem(ItemType type, int amount) {
        List<SkyBlockItem> consumedItems = new ArrayList<>();
        Map<Integer, Integer> map = getAllOfTypeInInventory(type);
        int total = map.values().stream().mapToInt(Integer::intValue).sum();
        if (total < amount) return null;

        for (Map.Entry<Integer, Integer> entry : map.entrySet()) {
            if (amount <= 0) break;

            int slot = entry.getKey();
            int currentAmount = entry.getValue();

            SkyBlockItem skyBlockItem = new SkyBlockItem(getInventory().getItemStack(slot));
            skyBlockItem.setAmount(Math.min(skyBlockItem.getAmount(), amount));

            consumedItems.add(skyBlockItem);
            ItemStack item = getInventory().getItemStack(slot).consume(amount);

            getInventory().setItemStack(slot, item);
            amount -= Math.min(amount, currentAmount);
        }
        return consumedItems;
    }

    public DatapointQuiver.PlayerQuiver getQuiver() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.QUIVER, DatapointQuiver.class).getValue();
    }

    public DatapointShipState.ShipState getShipState() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SHIP_STATE, DatapointShipState.class).getValue();
    }

    public DatapointTrophyFish.TrophyFishData getTrophyFishData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.TROPHY_FISH, DatapointTrophyFish.class).getValue();
    }

    public DatapointSlayer.SlayerData getSlayerData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SLAYER, DatapointSlayer.class).getValue();
    }

    public DatapointAccessoryBag.PlayerAccessoryBag getAccessoryBag() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.ACCESSORY_BAG, DatapointAccessoryBag.class).getValue();
    }

    public DatapointSackOfSacks.PlayerSackOfSacks getSackOfSacks() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SACK_OF_SACKS, DatapointSackOfSacks.class).getValue();
    }

    public DatapointItemsInSacks.PlayerItemsInSacks getSackItems() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.ITEMS_IN_SACKS, DatapointItemsInSacks.class).getValue();
    }

    public DatapointStash.PlayerStash getStash() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.STASH, DatapointStash.class).getValue();
    }

    /**
     * Check if the inventory can fit the given item.
     * Takes into account both empty slots and existing stackable stacks.
     */
    public boolean canFitItem(ItemStack item) {
        if (item == null || item.isAir()) return true;

        int amount = item.amount();
        int maxStackSize = item.maxStackSize();

        // For non-stackable items, just check for empty slots
        if (maxStackSize == 1) {
            return hasEmptySlots(amount);
        }

        // For stackable items, check existing stacks first
        for (int i = 0; i < 36; i++) {
            ItemStack stack = getInventory().getItemStack(i);
            if (stack.isAir()) {
                // Empty slot can hold up to maxStackSize
                amount -= maxStackSize;
            } else if (stack.isSimilar(item) && stack.amount() < maxStackSize) {
                // Existing stack can hold more
                amount -= (maxStackSize - stack.amount());
            }
            if (amount <= 0) return true;
        }
        return false;
    }

    public void addToStash(SkyBlockItem item) {
        DatapointStash.PlayerStash stash = getStash();
        ItemType type = item.getAttributeHandler().getPotentialType();
        int maxStackSize = item.getMaterial().maxStackSize();

        boolean isStackable = maxStackSize > 1 && type != null && item.isSimilar(new SkyBlockItem(type, item.getAmount()));
        String stashType;

        if (isStackable) {
            // Add to material stash (unlimited)
            stash.addToMaterialStash(type, item.getAmount());
            stashType = "material";
        } else {
            // Add to item stash (720 limit)
            boolean added = stash.addToItemStash(item);
            stashType = "item";

            if (!added) {
                // Stash is full - item is lost
                int overflowCount = 1;
                sendMessage("<c>Uh oh! <e>{} <c>item{} couldn't be stashed because you hit the item stash limit!",
                        overflowCount, overflowCount > 1 ? "s" : "");
                return;
            }

            // Check for near-full warning
            if (stash.isItemStashNearFull()) {
                sendMessage("<c>YOUR STASH IS ALMOST AT MAX CAPACITY!");
            }
        }

        // Send stash notification with clickable message
        sendStashNotification(stashType);
    }

    /**
     * Send a clickable notification that an item was added to the stash.
     */
    private void sendStashNotification(String stashType) {
        sendMessage("<e>One or more items didn't fit in your inventory and were added to your {0} stash! "
                + "<click:run:'/pickupstash {0}'><6>Click here <e>to pick them up!</click>", stashType);
    }

    public BazaarConnector getBazaarConnector() {
        return new BazaarConnector(this);
    }

    public List<SkyBlockItem> getAllSacks() {
        List<SkyBlockItem> sacks = new ArrayList<>(getSackOfSacks().getAllSacks());
        for (SkyBlockItem item : getAllInventoryItems()) {
            if (item.hasComponent(SackComponent.class)) {
                sacks.add(item);
            }
        }
        return sacks;
    }

    public int getMaxSackStorage(ItemType sack) {
        int maxStorage = 0;
        String sackCategory = "";

        Matcher matcher = SACK_PATTERN.matcher(sack.name());
        if (matcher.find()) {
            sackCategory = matcher.group(2);
        } else {
            org.tinylog.Logger.warn("Invalid sack name: {}", sack.name());
            return 0;
        }

        for (SkyBlockItem skyBlockItem : getAllSacks()) {
            matcher = SACK_PATTERN.matcher(skyBlockItem.getAttributeHandler().getTypeAsString());
            if (matcher.find()) {
                String otherCategory = matcher.group(2);
                if (sackCategory.equals(otherCategory) && skyBlockItem.hasComponent(SackComponent.class)) {
                    maxStorage += skyBlockItem.getComponent(SackComponent.class).getMaxCapacity();
                }
            }
        }
        return maxStorage;
    }

    public boolean canInsertItemIntoSacks(ItemType item) {
        for (SkyBlockItem sack : getAllSacks()) {
            if (sack.hasComponent(SackComponent.class)) {
                SackComponent sackInstance = sack.getComponent(SackComponent.class);
                for (ItemType linker : sackInstance.getValidItems()) {
                    if (linker == item) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
    public boolean canInsertItemIntoSacks(ItemType item, Integer amount) {
        if (!canInsertItemIntoSacks(item)) return false;

        List<Map<SkyBlockItem, Integer>> maxStorages = new ArrayList<>();
        for (SkyBlockItem sack : getAllSacks()) {
            if (sack.hasComponent(SackComponent.class)) {
                SackComponent sackInstance = sack.getComponent(SackComponent.class);
                for (ItemType linker : sackInstance.getValidItems()) {
                    if (linker == item) {
                        if (!maxStorages.contains(sack)) {
                            maxStorages.add(Map.of(sack, getMaxSackStorage(sack.getAttributeHandler().getPotentialType())));
                        }
                    }
                }
            }
        }

        maxStorages.sort((map1, map2) -> {
            Integer value1 = map1.values().iterator().next();
            Integer value2 = map2.values().iterator().next();
            return value2.compareTo(value1);
        });

        return maxStorages.getFirst().values().iterator().next() >= getSackItems().getAmount(item) + amount;
    }

    public String getShortenedDisplayName() {
        return getUsername();
    }

    public float getMaxMana() {
        return (float) (100 + getStatistics().allStatistics().getOverall(ItemStatistic.INTELLIGENCE));
    }

    public float getMaxVitality() {
        return Math.max(0, getStatistics().allStatistics().getOverall(ItemStatistic.VITALITY).floatValue());
    }

    public float getVitality() {
        return Math.max(0, getMaxVitality() - spentVitality);
    }

    public boolean trySpendVitality(float amount) {
        if (getVitality() < amount) return false;
        spentVitality += amount;
        return true;
    }

    public void restoreVitality(float amount) {
        spentVitality = Math.max(0, spentVitality - amount);
    }

    public void regenerateVitality() {
        if (spentVitality == 0) return;
        float max = getMaxVitality();
        spentVitality = Math.max(0, Math.min(spentVitality, max) - max * 0.05f);
    }

    public void resetVitality() {
        clearWitherShield();
        clearHealingWand();
        net.swofty.type.skyblockgeneric.item.handlers.ability.abilities.PowerOrbAbility.clear(this);
        spentVitality = 0;
    }

    public void startHealingWand(float healthPerSecond, int seconds) {
        clearHealingWand();
        applyHealingWandPulse(healthPerSecond);
        if (seconds <= 1) return;
        healingWandTask = scheduler().submitTask(new java.util.function.Supplier<>() {
            private int remaining = seconds;

            @Override
            public TaskSchedule get() {
                if (remaining-- < seconds) applyHealingWandPulse(healthPerSecond);
                if (remaining > 0) return TaskSchedule.tick(20);
                healingWandTask = null;
                return TaskSchedule.stop();
            }
        });
    }

    public void clearHealingWand() {
        if (healingWandTask == null) return;
        healingWandTask.cancel();
        healingWandTask = null;
    }

    private void applyHealingWandPulse(float amount) {
        float maxHealth = getMaxHealth();
        if (getHealth() < maxHealth) setHealth(Math.min(maxHealth, getHealth() + amount));
    }

    public boolean activateWitherShield() {
        if (witherShieldExpiry != null || !trySpendVitality(WITHER_SHIELD_VITALITY_COST)) return false;

        var progress = getSkyblockDataHandler().get(SkyBlockDataHandler.Data.CATACOMBS, DatapointCatacombs.class).getValue();
        float absorption = 600 + 16 * Math.clamp(progress.level(), 0, 50);
        witherShieldRemaining = absorption;
        super.setAdditionalHearts(getAdditionalHearts() + absorption);
        witherShieldExpiry = scheduler().scheduleTask(() -> {
            restoreVitality(WITHER_SHIELD_VITALITY_COST * witherShieldRemaining / absorption);
            clearWitherShield();
        }, TaskSchedule.tick(WITHER_SHIELD_DURATION_TICKS), TaskSchedule.stop());
        return true;
    }

    public void clearWitherShield() {
        if (witherShieldExpiry == null) return;
        witherShieldExpiry.cancel();
        witherShieldExpiry = null;
        super.setAdditionalHearts(Math.max(0, getAdditionalHearts() - witherShieldRemaining));
        witherShieldRemaining = 0;
    }

    public void setGolemAbsorption(float absorption) {
        super.setAdditionalHearts(absorption + witherShieldRemaining);
    }

    @Override
    public boolean damage(@NotNull Damage damage) {
        Task shield = witherShieldExpiry;
        float amount = damage.getAmount();
        if (shield == null || amount <= 0) return super.damage(damage);

        float absorptionBefore = getAdditionalHearts();
        float reduced = amount * 0.9f;
        damage.setAmount(reduced);
        boolean applied = super.damage(damage);
        if (damage.getAmount() == reduced) damage.setAmount(amount);
        if (applied && shield == witherShieldExpiry) {
            // Minestom spends the combined pool after the damage event is accepted.
            float absorbed = Math.max(0, absorptionBefore - getAdditionalHearts());
            witherShieldRemaining = Math.max(0, witherShieldRemaining - absorbed);
        }
        return applied;
    }

    public boolean hasCustomCollectionAward(CustomCollectionAward award) {
        Map.Entry<ItemType, Integer> entry = CustomCollectionAward.AWARD_CACHE.get(award);
        if (entry == null) return false;

        return getCollection().get(entry.getKey()) >= entry.getValue();
    }

    public boolean hasCustomLevelAward(CustomLevelAward award) {
        return getSkyBlockExperience().getLevel().asInt() >= CustomLevelAward.getLevel(award);
    }

    public DatapointFairySouls.PlayerFairySouls getFairySouls() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.FAIRY_SOULS, DatapointFairySouls.class).getValue();
    }

    public DatapointSkyBlockExperience.PlayerSkyBlockExperience getSkyBlockExperience() {
        DatapointSkyBlockExperience.PlayerSkyBlockExperience experience = getSkyblockDataHandler().get(SkyBlockDataHandler.Data.SKYBLOCK_EXPERIENCE,
                DatapointSkyBlockExperience.class
        ).getValue();
        experience.setAttachedPlayer(this);
        return experience;
    }

    public boolean hasUnlockedXPCause(SkyBlockLevelCauseAbstr cause) {
        return getSkyBlockExperience().hasExperienceFor(cause);
    }

    public PlayerEnchantmentHandler getEnchantmentHandler() {
        return new PlayerEnchantmentHandler(this);
    }

    public Double getMiningSpeed() {
        return this.getStatistics().allStatistics().getOverall(ItemStatistic.MINING_SPEED);
    }

    public double getTimeToMine(SkyBlockItem item, Block b) {
        MineableBlock block = MineableBlock.get(b);
        if (block == null) return -1;
        if (getRegion() == null) return -1;

        SkyBlockMiningHandler handler = block.getMiningHandler();

        // Check if block breaks instantly
        if (handler.breaksInstantly()) {
            return 0;
        }

        // Check if tool can break this block
        if (!handler.canToolBreak(item)) {
            return -1;
        }

        // Check breaking power requirement
        if (handler.getMiningPowerRequirement() > item.getAttributeHandler().getBreakingPower()) {
            return -1;
        }

        // Handle vanilla-like fixed break times (e.g., logs with axes)
        if (handler.usesVanillaBreakTime()) {
            return handler.getBreakTimeForTool(item);
        }

        if (handler.getStrength() > 0) {
            // Use handler's speed statistic
            double speed = this.getStatistics().allStatistics().getOverall(handler.getSpeedStatistic());
            double time = Math.round(handler.getStrength() * 30) / (Math.max(speed, 1));
            ValueUpdateEvent event = new MiningValueUpdateEvent(this, time, item);
            SkyBlockValueEvent.callValueUpdateEvent(event);
            time = (double) event.getValue();

            return time;
        }

        return -1;
    }

    public @NonNull Double getDefense() {
        return this.getStatistics().allStatistics().getOverall(ItemStatistic.DEFENSE);
    }

    public void playSuccessSound() {
        playSound(Sound.sound(Key.key("block.note_block.pling"), Sound.Source.PLAYER, 1.0f, 2.0f));
    }

    public double getCoins() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).getValue();
    }

    public void setCoins(double amount) {
        getSkyblockDataHandler().get(SkyBlockDataHandler.Data.COINS, DatapointDouble.class).setValue(amount);
    }

    public void addCoins(double amount) {
        setCoins(getCoins() + amount);
    }

    public void removeCoins(double amount) {
        setCoins(getCoins() - amount);
    }

    public Integer getBits() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.BITS, DatapointInteger.class).getValue();
    }

    public void setBits(int amount) {
        getSkyblockDataHandler().get(SkyBlockDataHandler.Data.BITS, DatapointInteger.class).setValue(amount);
    }

    public void addBits(int amount) {
        setBits(getBits() + amount);
    }

    public void removeBits(int amount) {
        setBits(getBits() - amount);
    }

    public Integer getGems() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.GEMS, DatapointInteger.class).getValue();
    }

    public void setGems(int amount) {
        getSkyblockDataHandler().get(SkyBlockDataHandler.Data.GEMS, DatapointInteger.class).setValue(amount);
    }

    public void addGems(int amount) {
        setGems(getGems() + amount);
    }

    public void removeGems(int amount) {
        setGems(getGems() - amount);
    }

    public int maxItemFit(ItemType targetType) {
        int fit = 0;
        int maxStack = targetType.material.maxStackSize();

        PlayerInventory inv = getInventory();
        int size = inv.getSize();

        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = inv.getItemStack(slot);
            // Interpret the stack via ItemType
            ItemType slotType = ItemType.fromMaterial(stack.material());

            if (slotType == ItemType.AIR || slotType == null) {
                fit += maxStack;
            } else if (slotType.equals(targetType)) {
                fit += (maxStack - stack.amount());
            }
        }
        return fit;
    }

    public Long getBoosterCookieExpirationDate() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.BOOSTER_COOKIE_EXPIRATION_DATE, DatapointLong.class).getValue();
    }

    public void setBoosterCookieExpirationDate(long timestamp) {
        getSkyblockDataHandler().get(SkyBlockDataHandler.Data.BOOSTER_COOKIE_EXPIRATION_DATE, DatapointLong.class).setValue(timestamp);
    }

    public boolean isBoosterCookieActive() {
        return getBoosterCookieExpirationDate() > System.currentTimeMillis();
    }

    public DatapointKat.PlayerKat getKatData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.KAT, DatapointKat.class).getValue();
    }

    public DatapointBestiary.PlayerBestiary getBestiaryData() {
        DatapointBestiary.PlayerBestiary bestiary = getSkyblockDataHandler().get(SkyBlockDataHandler.Data.BESTIARY, DatapointBestiary.class).getValue();
        bestiary.setAttachedPlayer(this);
        return bestiary;
    }

    public Long getExperience() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.EXPERIENCE, DatapointLong.class).getValue();
    }

    public void setExperience(long value) {
        getSkyblockDataHandler().get(SkyBlockDataHandler.Data.EXPERIENCE, DatapointLong.class).setValue(value);

        int level;
        float progressToNext;

        // Determine the level from total experience
        if (value <= 352) {
            level = (int) (Math.sqrt(value + 9) - 3);
        } else if (value <= 1507) {
            level = (int) (8.1 + Math.sqrt((2.0 / 5.0) * (value - 195.975)));
        } else {
            level = (int) (18.0555 + Math.sqrt((2.0 / 9.0) * (value - 752.9861)));
        }

        // Calculate total experience required to reach this level
        long expAtCurrentLevel;
        int expToNextLevel;

        if (level <= 16) {
            expAtCurrentLevel = (long) level * level + 6L * level;
            expToNextLevel = 2 * level + 7;
        } else if (level <= 31) {
            expAtCurrentLevel = (long) (2.5 * level * level - 40.5 * level + 360);
            expToNextLevel = 5 * level - 38;
        } else {
            expAtCurrentLevel = (long) (4.5 * level * level - 162.5 * level + 2220);
            expToNextLevel = 9 * level - 158;
        }

        long expIntoLevel = value - expAtCurrentLevel;
        progressToNext = expToNextLevel > 0 ? (float) expIntoLevel / expToNextLevel : 0f;

        setLevel(level);
        setExp(progressToNext);
    }

    public void addExperience(long value) {
        setExperience(getExperience() + value);
    }

    public void removeExperience(long value) {
        setExperience(getExperience() - value);
    }

    public DatapointDeaths.PlayerDeaths getDeathData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.DEATHS, DatapointDeaths.class).getValue();
    }

    public DatapointCollectedMobTypeRewards.PlayerCollectedMobTypeRewards getCollectedMobTypesData() {
        return getSkyblockDataHandler().get(SkyBlockDataHandler.Data.COLLECTED_MOB_TYPE_REWARDS, DatapointCollectedMobTypeRewards.class).getValue();
    }

    @Override
    public void kill() {
        clearWitherShield();
        clearHealingWand();
        setHealth(getMaxHealth());
        sendTo(HypixelConst.getTypeLoader().getType());

        DeathMessageCreator creator = new DeathMessageCreator(this.lastDamage);
        sendMessage("<c>☠ <7>You {}", creator.createPersonal());

        getDeathData().increase(this.lastDamage, 1);

        playSound(Sound.sound(Key.key("block.anvil.fall"), Sound.Source.PLAYER, 1.0f, 2.0f));

        if (HypixelConst.isIslandServer()) return;

        if (!isBoosterCookieActive()) {
            sendMessage("<c>You died and lost {:.1} coins!", getCoins() / 2);
            setCoins(getCoins() / 2);
        }

        if (!HypixelConst.getTypeLoader().getLoaderValues().announceDeathMessages()) return;

        SkyBlockGenericLoader.getLoadedPlayers().forEach(player -> {
            if (player.getUuid().equals(getUuid())) return;
            if (player.getInstance() != getInstance()) return;

            player.sendMessage("<c>☠ <7>{} <7>{}", getFullDisplayName(), creator.createOther());
        });
    }

    public float getMaxHealth() {
        PlayerStatistics statistics = this.getStatistics();
        float maxHealth = statistics.allStatistics().getOverall(ItemStatistic.HEALTH).floatValue();
        MaxHealthValueUpdateEvent event = new MaxHealthValueUpdateEvent(this, maxHealth);
        SkyBlockValueEvent.callValueUpdateEvent(event);
        return (float) event.getValue();
    }

    @Override
    public float getHealth() {
        return this.health;
    }

    @Override
    public void setHealth(float health) {
        if ((System.currentTimeMillis() - joined) < 3000) return;
        if (health <= 0) {
            kill();
            return;
        }
        this.health = health;
        this.sendPacket(new UpdateHealthPacket((health / getMaxHealth()) * 20, 20, 20));
    }

    @Override
    public void remove(boolean permanent) {
        if (permanent && !isRemoved()) {
            clearWitherShield();
            clearHealingWand();
            closeInventoryIfNeeded();
        }
        super.remove(permanent);
    }

    @Override
    public boolean openInventory(@NotNull Inventory inventory) {
        closeInventoryIfNeeded();
        return super.openInventory(inventory);
    }

    private void closeInventoryIfNeeded() {
        PlayerInventory inventory = getInventory();
        if (getOpenInventory() != null || !inventory.getCursorItem().isAir() || PlayerInventoryCrafting.hasInputs(inventory)) {
            closeInventory();
        }
    }

    @Override
    public synchronized void closeInventory(boolean fromClient, byte windowId) {
        var current = getOpenInventory();
        if ((current == null ? getInventory() : current).getWindowId() != windowId) return;
        returnCursorItem();
        super.closeInventory(fromClient, windowId);
    }

    private void returnCursorItem() {
        PlayerInventory inventory = getInventory();
        ItemStack cursor = inventory.getCursorItem();
        if (cursor.isAir() || !SkyBlockItem.isSkyBlockItem(cursor)) return;
        // Minestom drops the cursor when it removes a viewer, including during window replacement.
        inventory.setCursorItem(ItemStack.AIR);
        ItemStack remaining = inventory.addItemStack(cursor, TransactionOption.ALL);
        if (!remaining.isAir()) addToStash(new SkyBlockItem(remaining));
    }

    @Override
    public void closeInventory() {
        Inventory tempInv = (Inventory) this.getOpenInventory();
        super.closeInventory();
        if (HypixelInventoryGUI.GUI_MAP.containsKey(this.getUuid())) {
            HypixelInventoryGUI gui = net.swofty.type.generic.gui.inventory.HypixelInventoryGUI.GUI_MAP.get(this.getUuid());

            if (gui == null) return;
            if (tempInv == null) return;
            gui.onClose(new InventoryCloseEvent(tempInv, this, true), net.swofty.type.generic.gui.inventory.HypixelInventoryGUI.CloseReason.SERVER_EXITED);
            net.swofty.type.generic.gui.inventory.HypixelInventoryGUI.GUI_MAP.remove(this.getUuid());
        }
    }

    public static Text getDisplayName(UUID uuid) {
        if (SkyBlockGenericLoader.getLoadedPlayers().stream().anyMatch(player -> player.getUuid().equals(uuid))) {
            return SkyBlockGenericLoader.getLoadedPlayers().stream().filter(player -> player.getUuid().equals(uuid)).findFirst().get().getFullDisplayName();
        } else {
            // Fallback for offline name display: use Hypixel account data (rank + ign)
            HypixelDataHandler account = HypixelDataHandler.getOfOfflinePlayer(uuid);
            return Text.of("{}", account.get(HypixelDataHandler.Data.RANK, DatapointRank.class).getValue()
                    .displayName(account.get(HypixelDataHandler.Data.IGN, DatapointString.class).getValue()));
        }
    }

    public static String getRawName(UUID uuid) {
        if (SkyBlockGenericLoader.getLoadedPlayers().stream().anyMatch(player -> player.getUuid().equals(uuid))) {
            return SkyBlockGenericLoader.getLoadedPlayers().stream().filter(player -> player.getUuid().equals(uuid)).findFirst().get().getUsername();
        } else {
            HypixelDataHandler account = HypixelDataHandler.getOfOfflinePlayer(uuid);
            return account.get(HypixelDataHandler.Data.IGN, DatapointString.class).getValue();
        }
    }
}
