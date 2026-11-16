package com.pranav.erdb.connection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;

import static org.junit.jupiter.api.Assertions.*;

class HostGuardTest {

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "10.1.2.3", "172.16.0.1", "192.168.1.1", "169.254.169.254", "0.0.0.0",
            "100.64.0.1", "::1", "fd00::1", "fe80::1", "::ffff:127.0.0.1"})
    void privateAddressesAreRefused(String ip) throws Exception {
        assertTrue(HostGuard.isPrivate(InetAddress.getByName(ip)), ip);
        assertTrue(new HostGuard(false).check(ip).isPresent(), ip);
    }

    @ParameterizedTest
    @ValueSource(strings = {"8.8.8.8", "100.128.0.1", "2001:4860:4860::8888"})
    void publicAddressesAreAllowed(String ip) throws Exception {
        assertFalse(HostGuard.isPrivate(InetAddress.getByName(ip)), ip);
        assertTrue(new HostGuard(false).check(ip).isEmpty(), ip);
    }

    @Test
    void privateAddressesAreAllowedWhenConfigured() {
        assertTrue(new HostGuard(true).check("127.0.0.1").isEmpty());
    }

    @Test
    void unknownHostsAreReported() {
        assertEquals("Couldn't find host no-such-host.invalid",
                new HostGuard(true).check("no-such-host.invalid").orElseThrow());
    }
}
