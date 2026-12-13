package com.teamon5.livepick.profile.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum ProfileErrorCode implements ErrorCode {

    ACCOUNT_ID_REQUIRED(HttpStatus.BAD_REQUEST, "PROFILE4001", "계정 식별자가 필요합니다."),
    ACCOUNT_ID_INVALID(HttpStatus.BAD_REQUEST, "PROFILE4002", "계정 식별자 형식이 올바르지 않습니다."),
    INVALID_NICKNAME(HttpStatus.BAD_REQUEST, "PROFILE4003", "닉네임은 2자 이상 20자 이하의 한글, 영문, 숫자여야 합니다."),
    INVALID_DISPLAY_NAME(HttpStatus.BAD_REQUEST, "PROFILE4004", "표시 이름은 1자 이상 50자 이하여야 합니다."),
    INVALID_IMAGE(HttpStatus.BAD_REQUEST, "PROFILE4005", "이미지 참조 형식이 올바르지 않습니다."),
    INVALID_CONTACT(HttpStatus.BAD_REQUEST, "PROFILE4006", "연락처 형식이 올바르지 않습니다."),
    INVALID_ACCOUNT_ROLE(HttpStatus.BAD_REQUEST, "PROFILE4007", "프로필을 만들 수 없는 계정 역할입니다."),
    MYPAGE_FORBIDDEN_ROLE(HttpStatus.FORBIDDEN, "PROFILE4030", "마이페이지를 쓸 수 없는 계정입니다."),
    PROFILE_NOT_FOUND(HttpStatus.NOT_FOUND, "PROFILE4040", "프로필을 찾을 수 없습니다."),
    DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "PROFILE4090", "이미 사용 중인 닉네임입니다."),
    PROFILE_SAVE_CONFLICT(HttpStatus.CONFLICT, "PROFILE4091", "프로필을 저장할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ProfileErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    @Override
    public HttpStatus status() {
        return status;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public String message() {
        return message;
    }
}
