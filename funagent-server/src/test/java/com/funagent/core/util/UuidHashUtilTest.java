package com.funagent.core.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UuidHashUtilTest {

    @Test
    void uuidV5FromString_helloWorld() {
        assertEquals("d3486ae9-136e-5856-bc42-212385ea7970", UuidHashUtil.uuidV5FromString("Hello world!"));
    }

    @Test
    void uuidV5FromString_nullTreatedAsEmpty() {
        String uuid = UuidHashUtil.uuidV5FromString(null);
        assertTrue(UuidHashUtil.validateUuid(uuid));
    }

    @Test
    void validateUuid_valid() {
        assertTrue(UuidHashUtil.validateUuid("d3486ae9-136e-5856-bc42-212385ea7970"));
        assertTrue(UuidHashUtil.validateUuid("D3486AE9-136E-5856-BC42-212385EA7970"));
    }

    @Test
    void validateUuid_invalid() {
        assertFalse(UuidHashUtil.validateUuid(null));
        assertFalse(UuidHashUtil.validateUuid(""));
        assertFalse(UuidHashUtil.validateUuid("not-a-uuid"));
    }

    @Test
    void parseUuid_roundTrip() {
        String uuid = "d3486ae9-136e-5856-bc42-212385ea7970";
        byte[] parsed = UuidHashUtil.parseUuid(uuid);
        assertEquals(16, parsed.length);
        assertThrows(IllegalArgumentException.class, () -> UuidHashUtil.parseUuid("invalid"));
    }
}
