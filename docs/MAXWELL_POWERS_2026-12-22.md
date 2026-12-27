# Maxwell powers verification

Verified on December 22, 2026.

`MaxwellPowerSelectionTest` exercises the real Maxwell NPC entry, legacy menu, power menu and learning menu. The eleven cases cover the displayed Magical Power and stat preview, power application and removal, profile persistence and isolation, Combat XV requirements, changes to the accessory bag, No Power, learning, repeated confirmation, unspent item return and navigation back to Maxwell from all three menus.

The command passed all eleven tests.

```powershell
./gradlew.bat :type.hub:test --tests '*MaxwellPowerSelectionTest' --offline
```

The learning implementation supports the existing Luxurious Spool item. Nine matching stones placed in the learning grid unlock Silky permanently for that profile after Combat XV. Confirming an already learned power consumes no stones. Silky provides the observed 250 MP values of 219.84 Crit Damage and 5.79 Speed with a separate fixed 5 Attack Speed bonus. The existing power scaling formula handles other MP values.

The primary observation is the original game item NBT and tooltip captured in the NotEnoughUpdates item repository. Its `display.Lore` fields supply the stone count, Combat requirement, power name, stat values and unique bonus. The source is hosted by a community project. The displayed 250 MP values are rounded game measurements, which the implementation uses as its scaling reference.

```text
https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/items/LUXURIOUS_SPOOL.json
```

The official SkyBlock 0.19.9 patch notes establish the addition of the No Power choice. Fortuitous remains the default for new profiles and unavailable saved powers.

```text
https://hypixel.net/threads/skyblock-patch-0-19-9-garden-and-stranded-update.5555803/
```

The supported stone catalog contains Luxurious Spool. Additional stones require verified original game definitions before their corresponding powers are added. Maxwell tuning opens the current profile editor and returns to Maxwell.
