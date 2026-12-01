package com.achudh.hnesscompanion.ui.home;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DashboardCardConfigTest {

    @Test
    public void defaultConfig_containsAllCardTypesVisible() {
        List<DashboardCardConfig> defaults = DashboardCardConfig.defaultConfig();
        assertEquals(DashboardCardConfig.CardType.values().length, defaults.size());
        for (DashboardCardConfig cfg : defaults) {
            assertTrue(cfg.visible);
        }
    }
}
