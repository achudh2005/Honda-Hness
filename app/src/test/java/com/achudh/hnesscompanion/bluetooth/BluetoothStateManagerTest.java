package com.achudh.hnesscompanion.bluetooth;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BluetoothStateManagerTest {

    @Test
    public void roleDisplayName_mapsAllRoles() {
        assertEquals("Bike unit", BluetoothStateManager.roleDisplayName(BluetoothStateManager.ROLE_BIKE));
        assertEquals("Headset", BluetoothStateManager.roleDisplayName(BluetoothStateManager.ROLE_HEADSET));
        assertEquals("Other", BluetoothStateManager.roleDisplayName(BluetoothStateManager.ROLE_OTHER));
        assertEquals("Other", BluetoothStateManager.roleDisplayName("unknown"));
    }
}
