package com.teamon5.livepick.profile.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;

public record GradeLabel(String value) {

    public GradeLabel {
        if (value != null && (value.isBlank() || value.length() > 50 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0)) {
            throw new BusinessException(ProfileErrorCode.INVALID_GRADE_LABEL, "grade label");
        }
    }

    public static GradeLabel of(String raw) {
        if (raw == null || raw.isBlank()) {
            return new GradeLabel(null);
        }
        return new GradeLabel(raw.trim());
    }
}
