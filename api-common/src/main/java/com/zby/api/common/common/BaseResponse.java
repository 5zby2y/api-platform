package com.zby.api.common.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BaseResponse<T>
        implements Serializable {

    private Integer code;

    private T data;

    private String message;

    public static <T> BaseResponse<T> success(T data) {

        return new BaseResponse<>(
                0,
                data,
                "ok"
        );
    }

    public static <T> BaseResponse<T> error(
            String message
    ) {

        return new BaseResponse<>(
                500,
                null,
                message
        );
    }
}