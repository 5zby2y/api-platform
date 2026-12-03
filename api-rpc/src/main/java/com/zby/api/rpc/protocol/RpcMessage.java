package com.zby.api.rpc.protocol;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RpcMessage {

    private byte version;

    private byte serializerType;

    private byte msgType;

    private long requestId;

    private Object data;
}
