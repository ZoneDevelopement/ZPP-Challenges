package dev.nandi0813.zppchallenges.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PlayerDataTest {

    @Test
    void survivesSavingAndLoading() throws Exception {
        PlayerData data = new PlayerData(UUID.randomUUID());
        data.active().put("unhealthy", 1);
        data.active().put("heavy", 1);
        data.setLevel("unhealthy", 3);
        data.setLevel("blunt", 2);
        data.addWin("unhealthy");
        data.addTotalWin();
        data.addToday("reward-xp");

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(data.toYaml());
        PlayerData loaded = new PlayerData(data.uuid(), yaml);

        assertEquals(List.of("unhealthy", "heavy"), List.copyOf(loaded.active().keySet()));
        assertEquals(3, loaded.level("unhealthy"));
        assertEquals(2, loaded.level("blunt"));
        assertEquals(1, loaded.level("naked"));
        assertEquals(1, loaded.wins("unhealthy"));
        assertEquals(1, loaded.totalWins());
        assertEquals(1, loaded.today("reward-xp"));
    }

    @Test
    void dailyCountersStartOverOnANewDay() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("DAY", "2020-01-01");
        yaml.set("TODAY.reward-xp", 3);
        PlayerData data = new PlayerData(UUID.randomUUID(), yaml);

        assertEquals(0, data.today("reward-xp"));
        data.addToday("reward-xp");
        assertEquals(1, data.today("reward-xp"));
    }
}
