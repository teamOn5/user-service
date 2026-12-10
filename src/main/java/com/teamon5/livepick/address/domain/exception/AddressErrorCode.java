package com.teamon5.livepick.address.domain.exception;

import com.msa.common.core.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum AddressErrorCode implements ErrorCode {

    INVALID_ADDRESS(HttpStatus.BAD_REQUEST, "ADDRESS4000", "배송지 입력값이 올바르지 않습니다."),
    ADDRESS_NOT_FOUND(HttpStatus.NOT_FOUND, "ADDRESS4040", "배송지를 찾을 수 없습니다."),
    ADDRESS_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "ADDRESS4090", "배송지는 최대 3개까지 등록할 수 있습니다."),
    DEFAULT_ADDRESS_NOT_DELETABLE(HttpStatus.CONFLICT, "ADDRESS4091",
            "기본 배송지는 삭제할 수 없습니다. 다른 배송지를 기본으로 바꿔 주세요."),
    ADDRESS_SAVE_CONFLICT(HttpStatus.CONFLICT, "ADDRESS4092", "배송지를 저장하지 못했습니다. 다시 시도해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    AddressErrorCode(HttpStatus status, String code, String message) {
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
