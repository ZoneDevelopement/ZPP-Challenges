package dev.nandi0813.zppchallenges.reward;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class RewardTest {

    private static final YamlConfiguration REWARDS =
            YamlConfiguration.loadConfiguration(new File("src/main/resources/rewards.yml"));

    private static Reward bundled(String id) {
        return Reward.parse(id, REWARDS.getConfigurationSection("REWARDS." + id));
    }

    private static Reward parse(Object... pairs) {
        YamlConfiguration yaml = new YamlConfiguration();
        for (int i = 0; i < pairs.length; i += 2) yaml.set((String) pairs[i], pairs[i + 1]);
        return Reward.parse("test", yaml);
    }

    @Test
    void experienceIsTheBonusShareOfTheMatch() {
        Reward xp = bundled("xp");
        assertEquals(30, xp.experience(60, 50));
        assertEquals(120, xp.experience(60, 200));
        assertEquals(0, xp.experience(60, 0));
        assertEquals(1000, xp.experience(7200, 200));
    }

    @Test
    void amountScalesAndIsCapped() {
        assertEquals(10, parse("TYPE", "XP", "AMOUNT", 10).amount(100));
        assertEquals(20, parse("TYPE", "XP", "AMOUNT", 10, "SCALE", true).amount(100));
        assertEquals(15, parse("TYPE", "XP", "AMOUNT", 10, "SCALE", true, "MAX", 15).amount(100));
    }

    @Test
    void conditions() {
        Reward reward = parse("TYPE", "XP", "MIN-BONUS", 100, "MATCHES", "RANKED", "LADDERS", java.util.List.of("Sword"));
        assertEquals(true, reward.fits(100, true, "sword"));
        assertEquals(false, reward.fits(99, true, "Sword"));
        assertEquals(false, reward.fits(100, false, "Sword"));
        assertEquals(false, reward.fits(100, true, "Axe"));
    }

    @Test
    void wrongEntriesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> parse("TYPE", "MONEY"));
        assertThrows(IllegalArgumentException.class, () -> parse("TYPE", "COMMAND"));
        assertThrows(IllegalArgumentException.class, () -> parse("TYPE", "ELO_MULTIPLIER"));
        assertThrows(IllegalArgumentException.class, () -> parse("TYPE", "XP", "AMOUNT", -1));
    }

    @Test
    void bundledFilesFitTogether() {
        ConfigurationSection rewards = REWARDS.getConfigurationSection("REWARDS");
        for (String id : rewards.getKeys(false)) bundled(id);

        ConfigurationSection challenges = YamlConfiguration
                .loadConfiguration(new File("src/main/resources/challenges.yml")).getConfigurationSection("CHALLENGES");
        Set<String> ids = challenges.getKeys(false);
        assertEquals(37, ids.size());
        for (String id : ids) {
            Set<String> named = new HashSet<>(challenges.getStringList(id + ".CONFLICTS"));
            named.removeAll(ids);
            assertEquals(Set.of(), named, id);
            assertTrue(rewards.getKeys(false).containsAll(challenges.getStringList(id + ".REWARDS")), id);
        }
    }
}
