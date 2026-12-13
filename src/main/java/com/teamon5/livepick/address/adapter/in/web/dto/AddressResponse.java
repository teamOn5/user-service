package com.teamon5.livepick.address.adapter.in.web.dto;

import com.teamon5.livepick.address.application.view.AddressView;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.time.ZoneId;

public record AddressResponse(
        @Schema(description = "배송지 uuid") String addressId,
        @Schema(description = "HOME / OFFICE / ETC") String kind,
        @Schema(description = "배송지 이름") String label,
        @Schema(description = "수령인") String recipientName,
        @Schema(description = "수령인 휴대폰 번호, 숫자만") String phone,
        @Schema(description = "우편번호 5자리") String zipCode,
        @Schema(description = "기본 주소") String address1,
        @Schema(description = "상세 주소, 없으면 빈 문자열") String address2,
        @Schema(description = "배송 요청사항, 없으면 null") String deliveryMemo,
        @Schema(description = "기본 배송지 여부") boolean isDefault,
        @Schema(description = "마지막 수정 시각 (Asia/Seoul)") LocalDateTime updatedAt
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public static AddressResponse from(AddressView view) {
        return new AddressResponse(
                view.addressUuid(),
                view.kind(),
                view.label(),
                view.recipientName(),
                view.phone(),
                view.zipCode(),
                view.address1(),
                view.address2(),
                view.deliveryMemo(),
                view.isDefault(),
                LocalDateTime.ofInstant(view.updatedAt(), ZONE)
        );
    }
}
