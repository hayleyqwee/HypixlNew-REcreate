package net.swofty.type.skyblockgeneric.market;

import net.minestom.server.MinecraftServer;
import net.swofty.commons.YamlFileUtils;
import net.swofty.commons.skyblock.item.attribute.ItemAttribute;
import net.swofty.commons.skyblock.item.reforge.ReforgeLoader;
import net.swofty.type.skyblockgeneric.item.ItemConfigParser;
import net.swofty.type.skyblockgeneric.item.updater.NonPlayerItemUpdater;
import org.json.JSONObject;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "SOLO_MARKET_LIVE_FIXTURE", matches = ".+")
class SoloMarketCatalogTest {
    @BeforeAll
    @SuppressWarnings("unchecked")
    static void initialize() throws Exception {
        MinecraftServer.init();
        if (ItemAttribute.getPossibleAttributes().isEmpty()) ItemAttribute.registerItemAttributes();
        for (var file : YamlFileUtils.getYamlFiles(Path.of("configuration/skyblock/items").toFile())) {
            var root = YamlFileUtils.loadYaml(file);
            for (var item : (List<Map<String, Object>>) root.getOrDefault("items", List.of())) ItemConfigParser.parseItem(item);
        }
        ReforgeLoader.loadAllReforges();
    }

    @AfterAll
    static void stop() { MinecraftServer.stopCleanly(); }

    @Test
    void liveApiItemsDecodeAndRenderAgainstTheLocalCatalog() throws Exception {
        Path directory = Path.of(System.getenv("SOLO_MARKET_LIVE_FIXTURE"));
        var bazaar = new JSONObject(Files.readString(directory.resolve("bazaar-live.json")));
        var products = SoloMarketData.parseProducts(bazaar);
        assertFalse(products.isEmpty());
        var auctions = new JSONObject(Files.readString(directory.resolve("auctions-parser-fixture.json"))).getJSONArray("auctions");
        int supported = 0, bins = 0;
        Map<String, Integer> skipped = new TreeMap<>();
        for (int i = 0; i < auctions.length(); i++) {
            var raw = auctions.getJSONObject(i);
            if (!raw.optBoolean("bin")) continue;
            bins++;
            try {
                var item = SoloMarketData.decodeAuctionItem(raw.getString("item_bytes"));
                assertDoesNotThrow(() -> new NonPlayerItemUpdater(item).getUpdatedItem().build());
                supported++;
            } catch (IllegalArgumentException e) { skipped.merge(e.getMessage(), 1, Integer::sum); }
        }
        System.out.println("LIVE MARKET: products=" + products.size() + ", raw auctions=" + auctions.length() + ", BIN=" + bins + ", supported BIN=" + supported);
        System.out.println("UNSUPPORTED: " + skipped);
        assertTrue(supported > 0, "At least some live listings must be purchasable");
    }
}
