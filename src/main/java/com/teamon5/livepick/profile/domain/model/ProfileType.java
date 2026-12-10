package com.teamon5.livepick.profile.domain.model;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;

// 구매자는 user_profiles, 판매자는 seller_profiles 에 저장한다 (D-1, D-2).
public enum ProfileType {
    BUYER("MEMBER"),
    SELLER("SELLER");

    private final String role;

    ProfileType(String role) {
        this.role = role;
    }

    // X-User-Role 이 없으면(서비스 직접 호출) 구매자로 본다. MANAGER 와 모르는 값은 프로필이 없다.
    public static ProfileType fromRole(String role) {
        if (role == null || role.isBlank()) {
            return BUYER;
        }
        for (ProfileType type : values()) {
            if (type.role.equals(role)) {
                return type;
            }
        }
        throw new BusinessException(ProfileErrorCode.MYPAGE_FORBIDDEN_ROLE, "role");
    }

    public String role() {
        return role;
    }
}
