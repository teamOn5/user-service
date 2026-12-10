package com.teamon5.livepick.address.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AddressRequest(
        @Schema(description = "필수. HOME(집) / OFFICE(회사) / ETC(기타)", example = "HOME")
        String kind,
        @Schema(description = "필수. 배송지 이름, 1~10자", example = "우리집")
        String label,
        @Schema(description = "필수. 수령인, 1~20자", example = "홍길동")
        String recipientName,
        @Schema(description = "필수. 수령인 휴대폰 번호, 하이픈은 있어도 없어도 된다", example = "010-1234-5678")
        String phone,
        @Schema(description = "필수. 우편번호 5자리", example = "06236")
        String zipCode,
        @Schema(description = "필수. 기본 주소, 1~200자", example = "서울특별시 강남구 테헤란로 1")
        String address1,
        @Schema(description = "선택. 상세 주소, 0~100자", example = "101동 1001호")
        String address2,
        @Schema(description = "선택. 배송 요청사항, 0~50자", example = "문 앞 부재 시 경비실 위탁")
        String deliveryMemo,
        @Schema(description = "선택. 기본 배송지로 지정, 기본 false", example = "false")
        Boolean isDefault
) {

    public boolean makeDefault() {
        return Boolean.TRUE.equals(isDefault);
    }
}
