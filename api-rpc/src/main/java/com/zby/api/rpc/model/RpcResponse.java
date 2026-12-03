package com.zby.api.rpc.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RpcResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private long requestId;

    /** 0 成功，非 0 失败 */
    private int code;

    private String message;

    private Object data;

    public static RpcResponse ok(long requestId, Object data) {
        return new RpcResponse(requestId, 0, "ok", data);
    }

    public static RpcResponse fail(long requestId, String message) {
        return new RpcResponse(requestId, 500, message, null);
    }
}
