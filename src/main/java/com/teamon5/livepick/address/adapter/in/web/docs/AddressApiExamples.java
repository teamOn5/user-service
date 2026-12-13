package com.teamon5.livepick.address.adapter.in.web.docs;

/**
 * Swagger 예시 드롭다운 값. 고르면 입력칸이 채워지고, 이름의 괄호는 기대 응답이다.
 */
final class AddressApiExamples {

    static final String ACCOUNT_ID_DESCRIPTION = "계정 uuid. Gateway를 거치면 토큰의 계정으로 채워지고,"
            + " 서비스에 바로 호출할 때만 직접 넣는다.";
    static final String ROLE_DESCRIPTION = "MEMBER / SELLER / MANAGER. Gateway가 채운다. MANAGER는 403 PROFILE4030";

    static final String UNAUTHORIZED = "X-Account-Id가 없거나 uuid 형식이 아님(COMMON4010)."
            + " 내부 토큰 검증 모드가 ENFORCE면 Gateway 서명(X-Internal-Token)이 없는 요청도 401이다.";
    static final String FORBIDDEN = "X-User-Role이 MANAGER(PROFILE4030)";
    static final String PROFILE_NOT_FOUND = "프로필이 아직 없음(PROFILE4040)";

    static final String ACCOUNT_ID = "11111111-1111-4111-8111-111111111111";
    static final String ADDRESS_ID = "22222222-2222-4222-8222-222222222222";

    static final String FULL = """
            {
              "kind": "HOME",
              "label": "우리집",
              "recipientName": "홍길동",
              "phone": "010-1234-5678",
              "zipCode": "06236",
              "address1": "서울특별시 강남구 테헤란로 1",
              "address2": "101동 1001호",
              "deliveryMemo": "문 앞 부재 시 경비실 위탁",
              "isDefault": true
            }
            """;

    static final String REQUIRED_ONLY = """
            {
              "kind": "OFFICE",
              "label": "회사",
              "recipientName": "홍길동",
              "phone": "01012345678",
              "zipCode": "06236",
              "address1": "서울특별시 강남구 테헤란로 2"
            }
            """;

    static final String INVALID_ZIP = """
            {
              "kind": "HOME",
              "label": "우리집",
              "recipientName": "홍길동",
              "phone": "010-1234-5678",
              "zipCode": "1234",
              "address1": "서울특별시 강남구 테헤란로 1"
            }
            """;

    private AddressApiExamples() {
    }
}
