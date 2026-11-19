package com.pranav.erdb.connection;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Optional;

/**
 * Stops users pointing erDB at addresses inside its own network (localhost, private ranges,
 * cloud metadata at 169.254.169.254, ...), which would let them probe servers they can't reach.
 * Set {@code app.connections.allow-private-hosts=true} for local development.
 * <p>
 * The host is resolved here and again by the driver, so a DNS record that changes in between
 * isn't caught; acceptable while connections only test logins and read table structure,
 * revisit before running queries.
 */
@Component
public class HostGuard {

    private final boolean allowPrivateHosts;

    public HostGuard(@Value("${app.connections.allow-private-hosts:false}") boolean allowPrivateHosts) {
        this.allowPrivateHosts = allowPrivateHosts;
    }

    /**
     * @return why the host can't be used, or empty when it can
     */
    public Optional<String> check(String host) {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            return Optional.of("Couldn't find host " + host);
        }
        if (allowPrivateHosts) {
            return Optional.empty();
        }
        for (InetAddress address : addresses) {
            if (isPrivate(address)) {
                return Optional.of(host + " is a private or local address, which isn't allowed");
            }
        }
        return Optional.empty();
    }

    static boolean isPrivate(InetAddress address) {
        if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            // 100.64.0.0/10, carrier-grade NAT
            return (bytes[0] & 0xFF) == 100 && (bytes[1] & 0xC0) == 64;
        }
        if (address instanceof Inet6Address) {
            // fc00::/7, unique local addresses
            return (bytes[0] & 0xFE) == 0xFC;
        }
        return false;
    }
}
