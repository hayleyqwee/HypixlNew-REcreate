package net.swofty.type.skyblockgeneric.data.datapoints;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AccessLevel;
import lombok.Getter;
import net.swofty.commons.skyblock.item.ItemType;
import net.swofty.commons.skyblock.item.attribute.attributes.ItemAttributeUniqueTrackedID;
import net.swofty.commons.skyblock.item.UnderstandableSkyBlockItem;
import net.swofty.commons.protocol.Serializer;
import net.swofty.commons.protocol.serializers.UnderstandableSkyBlockItemSerializer;
import net.swofty.type.skyblockgeneric.data.SkyBlockDatapoint;
import net.swofty.type.skyblockgeneric.entity.PetEntityImpl;
import net.swofty.type.skyblockgeneric.item.SkyBlockItem;
import net.swofty.type.skyblockgeneric.item.components.PetComponent;
import net.swofty.type.skyblockgeneric.item.handlers.pet.PetAbilityRegistry;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetAbility;
import net.swofty.type.skyblockgeneric.item.handlers.pet.abstr.PetEvent;
import net.swofty.type.skyblockgeneric.item.updater.PlayerItemUpdater;
import net.swofty.type.skyblockgeneric.user.SkyBlockPlayer;
import org.jetbrains.annotations.Nullable;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DatapointPetData extends SkyBlockDatapoint<DatapointPetData.UserPetData> {
    private static final Serializer<UserPetData> serializer = new Serializer<>() {
        @Override
        public String serialize(UserPetData value) {
            JSONObject jsonObject = new JSONObject();
            value.getPetsMap().forEach((item, enabled) -> jsonObject.put(item.toUnderstandable().serialize(), enabled));
            return jsonObject.toString();
        }

        @Override
        public UserPetData deserialize(String json) {
            JSONObject jsonObject = new JSONObject(json);
            HashMap<SkyBlockItem, Boolean> petsMap = new HashMap<>();

            jsonObject.keySet().forEach(key -> {
                UnderstandableSkyBlockItem item = new UnderstandableSkyBlockItemSerializer().deserialize(key);
                boolean enabled = jsonObject.getBoolean(key);
                petsMap.put(new SkyBlockItem(item), enabled);
            });

            return new UserPetData(petsMap);
        }

        @Override
        public UserPetData clone(UserPetData value) {
            return deserialize(serialize(value));
        }
    };

    public DatapointPetData(String key, UserPetData value) {
        super(key, value, serializer);
    }

    public DatapointPetData(String key) {
        super(key, new UserPetData(), serializer);
    }

    @Getter
    @JsonIgnoreProperties(ignoreUnknown = true) // Due to protocols serializing "enabledPet"
    public static class UserPetData {
        @Getter(AccessLevel.NONE)
        private final Map<String, SkyBlockItem> petsById = new LinkedHashMap<>();
        private SkyBlockItem enabledPet;
        private PetEntityImpl enabledPetEntityImpl = null;
        @Getter(AccessLevel.NONE)
        private final transient Map<SkyBlockItem, List<PetAbility>> abilities = new ConcurrentHashMap<>();

        public UserPetData() {}

        public UserPetData(HashMap<SkyBlockItem, Boolean> pets) {
            pets.forEach((pet, enabled) -> {
                String id = ensureId(pet);
                // Two different legacy records can share a tracked ID. Keep both during migration.
                if (petsById.containsKey(id)) id = assignId(pet);
                petsById.put(id, pet);
                if (enabled) enabledPet = pet;
            });
        }

        private static String ensureId(SkyBlockItem pet) {
            String id = pet.getAttributeHandler().getUniqueTrackedID();
            if (id != null) {
                try {
                    if (UUID.fromString(id).toString().equalsIgnoreCase(id)) return id;
                } catch (IllegalArgumentException ignored) {
                    // Repair invalid IDs from saved items before they reach the item tracker.
                }
            }
            return assignId(pet);
        }

        private static String assignId(SkyBlockItem pet) {
            String id = UUID.randomUUID().toString();
            ((ItemAttributeUniqueTrackedID) pet.getAttribute("unique-tracked-id")).setValue(id);
            return id;
        }

        public synchronized HashMap<SkyBlockItem, Boolean> getPetsMap() {
            var pets = new LinkedHashMap<SkyBlockItem, Boolean>();
            petsById.values().forEach(pet -> pets.put(pet, pet == enabledPet));
            return pets;
        }

        public void addPet(SkyBlockItem pet) {
            tryAddPet(pet);
        }

        public synchronized boolean tryAddPet(SkyBlockItem pet) {
            return petsById.putIfAbsent(ensureId(pet), pet) == null;
        }

        public synchronized void setEnabled(ItemType type, boolean enabled) {
            SkyBlockItem pet = getPet(type);
            if (pet != null) setEnabled(pet, enabled);
        }

        public synchronized void setEnabled(SkyBlockItem pet, boolean enabled) {
            SkyBlockItem owned = getPetById(pet.getAttributeHandler().getUniqueTrackedID());
            if (owned == null || (owned == enabledPet) == enabled) return;
            deselectCurrent();
            if (enabled) enabledPet = owned;
        }

        public synchronized void updatePetEntityImpl(SkyBlockPlayer player) {
            if (enabledPetEntityImpl != null) {
                enabledPetEntityImpl.kill();
                enabledPetEntityImpl.remove();
                enabledPetEntityImpl = null;
            }
            if (player == null) return;

            if (enabledPet != null) {
                enabledPetEntityImpl = new PetEntityImpl(player, enabledPet);
                enabledPetEntityImpl.setInstance(player.getInstance(), player.getPosition());
            }
        }

        public synchronized boolean isEnabled(ItemType type) {
            return enabledPet != null && enabledPet.getAttributeHandler().getPotentialType() == type;
        }

        public synchronized void deselectCurrent() {
            enabledPet = null;
            updatePetEntityImpl(null);
        }

        public synchronized @Nullable SkyBlockItem getEnabledPet() {
            return enabledPet;
        }

        public synchronized boolean isActive(SkyBlockItem pet) {
            return pet == enabledPet || (petsById.get(pet.getAttributeHandler().getUniqueTrackedID()) == pet
                    && pet.getComponent(PetComponent.class).isPassive());
        }

        public synchronized List<SkyBlockItem> getActivePets() {
            Map<ItemType, SkyBlockItem> active = new LinkedHashMap<>();
            SkyBlockItem enabled = getEnabledPet();
            if (enabled != null) active.put(enabled.getAttributeHandler().getPotentialType(), enabled);
            for (SkyBlockItem pet : petsById.values()) {
                if (!pet.getComponent(PetComponent.class).isPassive()) continue;
                ItemType type = pet.getAttributeHandler().getPotentialType();
                SkyBlockItem previous = active.get(type);
                if (previous != null && previous == enabled) continue;
                if (previous == null || pet.getAttributeHandler().getPetData().getAsLevel(pet.getAttributeHandler().getRarity())
                        > previous.getAttributeHandler().getPetData().getAsLevel(previous.getAttributeHandler().getRarity())) {
                    active.put(type, pet);
                }
            }
            return new ArrayList<>(active.values());
        }

        public List<PetAbility> getAbilities(SkyBlockItem pet) {
            abilities.keySet().removeIf(cached -> !isActive(cached));
            return abilities.computeIfAbsent(pet, PetAbilityRegistry::getAbilities);
        }

        public <E extends PetEvent> E dispatch(E event) {
            for (SkyBlockItem pet : getActivePets()) {
                event.pet(pet); // rebind for passive and enabled pets
                for (PetAbility ability : getAbilities(pet)) {
                    PetAbilityRegistry.invoke(ability, event);
                }
            }
            return event;
        }

        public synchronized @Nullable SkyBlockItem getPetById(String id) {
            return petsById.get(id);
        }

        public synchronized @Nullable SkyBlockItem getPet(ItemType type) {
            SkyBlockItem match = null;
            for (SkyBlockItem pet : petsById.values()) {
                if (pet.getAttributeHandler().getPotentialType() != type) continue;
                if (match != null) return null;
                match = pet;
            }
            return match;
        }

        public synchronized void removePet(ItemType petType) {
            SkyBlockItem pet = getPet(petType);
            if (pet != null) removePet(pet);
        }

        public synchronized void removePet(SkyBlockItem pet) {
            SkyBlockItem removed = petsById.remove(pet.getAttributeHandler().getUniqueTrackedID());
            if (removed != null) onRemoved(removed);
        }

        public synchronized boolean pickupPet(SkyBlockPlayer player, SkyBlockItem pet) {
            String id = pet.getAttributeHandler().getUniqueTrackedID();
            // A stale menu must not claim a pet that has since been put back with the same UUID.
            if (petsById.get(id) != pet || !player.hasEmptySlots(1)) return false;
            var delivery = PlayerItemUpdater.playerUpdate(player, pet.getItemStack(), true).build();
            petsById.remove(id);
            boolean delivered = false;
            try {
                delivered = player.getInventory().addItemStack(delivery);
            } finally {
                if (!delivered) petsById.put(id, pet);
            }
            if (delivered) onRemoved(pet);
            return delivered;
        }

        private void onRemoved(SkyBlockItem pet) {
            abilities.remove(pet);
            if (pet == enabledPet) deselectCurrent();
        }
    }
}
