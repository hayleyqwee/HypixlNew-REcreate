# Accessory native passive verification

The Farming, Mine Affinity, and Village Affinity Talismans now follow the values below. Duplicate accessories use the existing shared selection for inventory and accessory bag effects.

| Accessory | Native effect | Evidence |
| --- | --- | --- |
| Farming Talisman | UNCOMMON, +3 Farming Fortune | Official item resource and captured in-game tooltip |
| Mine Affinity Talisman | +25 Speed on Mining Islands | Captured in-game tooltip |
| Village Affinity Talisman | +10 Speed in the Village | Captured in-game tooltip |

The official resource at https://api.hypixel.net/v2/resources/skyblock/items is saved in `.gradle/hypixel-items-official.json`. Its `lastUpdated` is December 18, 2026 at 22.47.08 UTC. The Farming Talisman record has `tier` equal to `UNCOMMON` and `stats.FARMING_FORTUNE` equal to `3`. Mine Affinity and Village Affinity appear under the official identifiers `MINE_TALISMAN` and `VILLAGE_TALISMAN`, respectively. Their resource records omit the passive descriptions, so those records alone do not establish the conditional effects.

The official auction response at https://api.hypixel.net/v2/skyblock/auctions is saved in `.gradle/solo-market/auctions-live.json`. Its `lastUpdated` is December 10, 2026 at 22.57.10 UTC. The original `item_lore` fields supply the following primary observations.

| Auction UUID | Observed item | Relevant tooltip text without formatting |
| --- | --- | --- |
| `6d545fb9cf174caeabdcfd09f8a3c3e7` | Farming Talisman | Accessory Power +5, Farming Fortune +3, UNCOMMON ACCESSORY |
| `4e672557d9ae442bba194e547264f2a8` | Mine Affinity Talisman | Grants +25 Speed while on Mining Islands |
| `10d0a54e88d04feebd14665638422b67` | Shaded Village Affinity Talisman | Grants +10 Speed while in the Village |

The Village sample also says accessory reforges no longer apply. The existing accessory reforge suppression remains in place.

Mining Islands uses the existing Mithril Golem ability classification of Gold Mine, Deep Caverns, and Dwarven Mines. The repository has no separate Crystal Hollows server type. This change does not establish behavior for mining island servers that are absent from the project. Village uses the existing `RegionType.VILLAGE` region. Nearby named regions retain their own classifications.

The existing accessory refresh caches the selected affinity item types. Their conditional Speed is evaluated against the current location whenever statistics are calculated, and the same calculation supplies the accessory passive breakdown. Crossing a region boundary therefore removes the location bonus without waiting for the next accessory refresh. Accessory inventory changes retain the project's existing refresh timing.

Restoring these three accessory types refreshes their native base statistics from configuration. A saved COMMON Farming Talisman upgrades to its current UNCOMMON base rarity. The existing recombobulation flag is preserved. Other saved item state is retained.

`AccessorySelectionTest` covers the Farming Fortune and magical power values, duplicate suppression, all available server types for Mine Affinity, Village and nearby region transitions, passive breakdown agreement, removal, and legacy bag and item restoration. Gradle execution is coordinated by the main agent. No real client or new live Hypixel session was used for this change. The tooltip capture predates this verification, and does not prove whether Hypixel has changed either conditional effect since December 10.
