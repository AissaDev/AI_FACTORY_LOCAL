package io.aifactorylocal.domain;

/**
 * Immutable identity of this platform instance.
 *
 * @param name stable application identifier
 * @param version application version
 */
public record PlatformIdentity(String name, String version) {
    public PlatformIdentity {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Platform name must not be blank");
        }
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("Platform version must not be blank");
        }
    }
}
