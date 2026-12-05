package com.template.spring_service_template.infrastructureShared.ratelimit.key;

import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class TrustedProxyMatcher {

    private static final Pattern IPV4_PATTERN =
            Pattern.compile("[0-9.]+");

    private static final Pattern IPV6_PATTERN =
            Pattern.compile("[0-9a-fA-F:.]+");

    public boolean isTrusted(String address, List<String> trustedProxies) {

        if (address == null || address.isBlank() || trustedProxies == null) {
            return false;
        }

        for (String trustedProxy : trustedProxies) {

            if (trustedProxy == null || trustedProxy.isBlank()) {
                continue;
            }

            if (matches(address.trim(), trustedProxy.trim())) {
                return true;
            }
        }

        return false;
    }

    private boolean matches(String address, String configuredRange) {

        try {

            String[] parts = configuredRange.split("/", 2);

            InetAddress candidate = parseAddress(address);
            InetAddress network = parseAddress(parts[0]);

            byte[] candidateBytes = candidate.getAddress();
            byte[] networkBytes = network.getAddress();

            if (candidateBytes.length != networkBytes.length) {
                return false;
            }

            int prefixLength = parts.length == 2
                    ? Integer.parseInt(parts[1])
                    : networkBytes.length * 8;

            int maximumPrefix = networkBytes.length * 8;

            if (prefixLength < 0 || prefixLength > maximumPrefix) {
                return false;
            }

            int fullBytes = prefixLength / 8;
            int remainingBits = prefixLength % 8;

            for (int i = 0; i < fullBytes; i++) {

                if (candidateBytes[i] != networkBytes[i]) {
                    return false;
                }
            }

            if (remainingBits > 0) {

                int mask = 0xFF << (8 - remainingBits);

                return (candidateBytes[fullBytes] & mask)
                        == (networkBytes[fullBytes] & mask);
            }

            return true;

        } catch (Exception exception) {
            return false;
        }
    }

    private InetAddress parseAddress(String address) throws Exception {

        /*
         * Accept only numeric IP representations.
         * This avoids hostname resolution and DNS-based matching.
         */
        if (!IPV4_PATTERN.matcher(address).matches()
                && !IPV6_PATTERN.matcher(address).matches()) {

            throw new IllegalArgumentException("Invalid IP address");
        }

        return InetAddress.getByName(address);
    }
}