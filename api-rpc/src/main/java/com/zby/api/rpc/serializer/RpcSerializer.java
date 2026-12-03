package com.zby.api.rpc.serializer;

/**
 * 可扩展序列化器接口
 */
public interface RpcSerializer {

    byte getCode();

    byte[] serialize(Object obj);

    <T> T deserialize(byte[] bytes, Class<T> clazz);
}
