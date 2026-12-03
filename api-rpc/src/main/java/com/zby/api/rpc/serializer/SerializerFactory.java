package com.zby.api.rpc.serializer;

public final class SerializerFactory {

    private static final RpcSerializer JSON = new JsonRpcSerializer();
    private static final RpcSerializer JDK = new JdkRpcSerializer();

    private SerializerFactory() {
    }

    public static RpcSerializer byName(String name) {
        if ("jdk".equalsIgnoreCase(name)) {
            return JDK;
        }
        return JSON;
    }

    public static RpcSerializer byCode(byte code) {
        if (code == JdkRpcSerializer.CODE) {
            return JDK;
        }
        if (code == JsonRpcSerializer.CODE) {
            return JSON;
        }
        throw new IllegalArgumentException("不支持的序列化编码: " + code);
    }
}
