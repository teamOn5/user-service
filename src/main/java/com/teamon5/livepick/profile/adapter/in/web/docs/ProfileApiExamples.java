package com.teamon5.livepick.profile.adapter.in.web.docs;

/**
 * Swagger 예시 드롭다운 값. 고르면 입력칸이 채워지고, 이름의 괄호는 기대 응답이다.
 */
final class ProfileApiExamples {

    static final String ACCOUNT_ID_DESCRIPTION = "계정 uuid. Gateway를 거치면 토큰의 계정으로 채워지고,"
            + " 서비스에 바로 호출할 때만 직접 넣는다.";

    static final String UNAUTHORIZED = "X-Account-Id가 없거나 uuid 형식이 아님(COMMON4010)."
            + " 내부 토큰 검증 모드가 ENFORCE면 Gateway 서명(X-Internal-Token)이 없는 요청도 401이다.";

    static final String ROLE_DESCRIPTION = "MEMBER(구매자) / SELLER(판매자). Gateway가 채운다."
            + " 없으면 MEMBER, MANAGER와 모르는 값은 403 PROFILE4030";

    static final String FORBIDDEN = "X-User-Role이 MANAGER이거나 모르는 값(PROFILE4030)";

    static final String ACCOUNT_ID = "11111111-1111-4111-8111-111111111111";
    static final String INVALID_ACCOUNT_ID = "not-a-uuid";

    static final String UPDATE_FULL = """
            { "nickname": "구매자01", "displayName": "홍길동" }
            """;

    static final String UPDATE_DISPLAY_NAME_ONLY = """
            { "displayName": "홍길동" }
            """;

    static final String UPDATE_INVALID_NICKNAME = """
            { "nickname": "a", "displayName": "홍길동" }
            """;

    static final String OPEN = """
            {
              "accountUuid": "11111111-1111-4111-8111-111111111111",
              "accountRole": "MEMBER",
              "nickname": "구매자01",
              "displayName": "홍길동",
              "contact": "010-1234-5678"
            }
            """;

    static final String OPEN_SELLER = """
            {
              "accountUuid": "22222222-2222-4222-8222-222222222222",
              "accountRole": "SELLER",
              "nickname": "판매자01",
              "displayName": "라이브픽 상점"
            }
            """;

    static final String OPEN_NO_ROLE = """
            {
              "accountUuid": "11111111-1111-4111-8111-111111111111",
              "nickname": "구매자01",
              "displayName": "홍길동"
            }
            """;

    static final String OPEN_MANAGER = """
            {
              "accountUuid": "33333333-3333-4333-8333-333333333333",
              "accountRole": "MANAGER",
              "nickname": "관리자01",
              "displayName": "관리자"
            }
            """;

    private ProfileApiExamples() {
    }
}
