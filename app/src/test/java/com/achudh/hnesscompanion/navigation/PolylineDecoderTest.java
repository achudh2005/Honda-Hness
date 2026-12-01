package com.achudh.hnesscompanion.navigation;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PolylineDecoderTest {

    @Test
    public void decode_decodesStandardGooglePolyline() {
        // Known Google sample polyline: "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
        List<PolylineDecoder.LatLngPoint> pts = PolylineDecoder.decode("_p~iF~ps|U_ulLnnqC_mqNvxq`@");
        assertEquals(3, pts.size());
        assertEquals(38.5, pts.get(0).lat, 0.001);
        assertEquals(-120.2, pts.get(0).lng, 0.001);
        assertEquals(43.252, pts.get(2).lat, 0.001);
        assertEquals(-126.453, pts.get(2).lng, 0.001);
    }

    @Test
    public void decode_handlesEmptyInput() {
        assertTrue(PolylineDecoder.decode("").isEmpty());
        assertTrue(PolylineDecoder.decode(null).isEmpty());
    }
}
