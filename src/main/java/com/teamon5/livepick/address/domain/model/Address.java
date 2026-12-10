package com.teamon5.livepick.address.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Address {

    private final String addressUuid;
    private AddressDetails details;
    private boolean defaultAddress;
    private final Instant createdAt;
    private Instant updatedAt;

    private Address(
            String addressUuid,
            AddressDetails details,
            boolean defaultAddress,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.addressUuid = Objects.requireNonNull(addressUuid, "addressUuid");
        this.details = Objects.requireNonNull(details, "details");
        this.defaultAddress = defaultAddress;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    static Address create(AddressDetails details, Instant now) {
        return new Address(UUID.randomUUID().toString(), details, false, now, now);
    }

    public static Address restore(
            String addressUuid,
            AddressDetails details,
            boolean defaultAddress,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new Address(addressUuid, details, defaultAddress, createdAt, updatedAt);
    }

    void change(AddressDetails details, Instant now) {
        this.details = Objects.requireNonNull(details, "details");
        this.updatedAt = now;
    }

    void markDefault(Instant now) {
        if (!defaultAddress) {
            defaultAddress = true;
            updatedAt = now;
        }
    }

    void unmarkDefault(Instant now) {
        if (defaultAddress) {
            defaultAddress = false;
            updatedAt = now;
        }
    }

    public String addressUuid() {
        return addressUuid;
    }

    public AddressDetails details() {
        return details;
    }

    public boolean isDefault() {
        return defaultAddress;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
