package com.teamon5.livepick.address.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

// default_owner 는 MySQL 생성 컬럼이라 매핑하지 않는다. 값은 is_default 로 DB가 만든다.
@Entity
@Table(
        name = "user_addresses",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_addresses_address_uuid", columnNames = "address_uuid"),
        indexes = @Index(name = "idx_user_addresses_account", columnList = "account_uuid")
)
public class AddressJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "address_uuid", nullable = false, length = 36, updatable = false)
    private String addressUuid;

    @Column(name = "account_uuid", nullable = false, length = 36, updatable = false)
    private String accountUuid;

    @Column(name = "kind", nullable = false, length = 10)
    private String kind;

    @Column(name = "label", nullable = false, length = 10)
    private String label;

    @Column(name = "recipient_name", nullable = false, length = 20)
    private String recipientName;

    @Column(name = "phone", nullable = false, length = 11)
    private String phone;

    @Column(name = "zip_code", nullable = false, length = 5)
    private String zipCode;

    @Column(name = "address1", nullable = false, length = 200)
    private String address1;

    @Column(name = "address2", nullable = false, length = 100)
    private String address2;

    @Column(name = "delivery_memo", length = 50)
    private String deliveryMemo;

    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AddressJpaEntity() {
    }

    public static AddressJpaEntity create(String addressUuid, String accountUuid, Instant createdAt) {
        AddressJpaEntity entity = new AddressJpaEntity();
        entity.addressUuid = addressUuid;
        entity.accountUuid = accountUuid;
        entity.createdAt = createdAt;
        return entity;
    }

    public void apply(
            String kind,
            String label,
            String recipientName,
            String phone,
            String zipCode,
            String address1,
            String address2,
            String deliveryMemo,
            boolean defaultAddress,
            Instant updatedAt
    ) {
        this.kind = kind;
        this.label = label;
        this.recipientName = recipientName;
        this.phone = phone;
        this.zipCode = zipCode;
        this.address1 = address1;
        this.address2 = address2;
        this.deliveryMemo = deliveryMemo;
        this.defaultAddress = defaultAddress;
        this.updatedAt = updatedAt;
    }

    public void demote(Instant updatedAt) {
        this.defaultAddress = false;
        this.updatedAt = updatedAt;
    }

    public String getAddressUuid() {
        return addressUuid;
    }

    public String getKind() {
        return kind;
    }

    public String getLabel() {
        return label;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getPhone() {
        return phone;
    }

    public String getZipCode() {
        return zipCode;
    }

    public String getAddress1() {
        return address1;
    }

    public String getAddress2() {
        return address2;
    }

    public String getDeliveryMemo() {
        return deliveryMemo;
    }

    public boolean isDefaultAddress() {
        return defaultAddress;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
