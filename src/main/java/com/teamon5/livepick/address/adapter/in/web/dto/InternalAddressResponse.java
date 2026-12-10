package com.teamon5.livepick.address.adapter.in.web.dto;

import com.teamon5.livepick.address.application.view.AddressView;
import io.swagger.v3.oas.annotations.media.Schema;

// 필드명은 order-service AddressInfo 계약을 따른다.
public record InternalAddressResponse(
        @Schema(description = "배송지 uuid") String addressUuid,
        @Schema(description = "배송지 이름") String addressAlias,
        @Schema(description = "수령인") String receiverName,
        @Schema(description = "수령인 휴대폰 번호, 숫자만") String receiverPhone,
        @Schema(description = "우편번호 5자리") String zipCode,
        @Schema(description = "기본 주소") String address,
        @Schema(description = "상세 주소, 없으면 빈 문자열") String addressDetail,
        @Schema(description = "배송 요청사항, 없으면 null") String deliveryMemo
) {

    public static InternalAddressResponse from(AddressView view) {
        return new InternalAddressResponse(
                view.addressUuid(),
                view.label(),
                view.recipientName(),
                view.phone(),
                view.zipCode(),
                view.address1(),
                view.address2(),
                view.deliveryMemo()
        );
    }
}
