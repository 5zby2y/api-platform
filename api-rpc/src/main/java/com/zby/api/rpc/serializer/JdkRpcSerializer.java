package com.zby.api.rpc.serializer;

import java.io.*;

/**
 * JDK 原生二进制序列化器
 */
public class JdkRpcSerializer implements RpcSerializer {

    public static final byte CODE = 2;

    @Override
    public byte getCode() {
        return CODE;
    }

    @Override
    public byte[] serialize(Object obj) {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream(); ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(obj);
            return bos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("JDK 序列化失败: " + e.getMessage(), e);
        }
    }

    @Override
    public <T> T deserialize(byte[] bytes, Class<T> clazz) {
        try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes); ObjectInputStream ois = new ObjectInputStream(bis)) {
            return clazz.cast(ois.readObject());
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("JDK 反序列化失败: " + e.getMessage(), e);
        }
    }
}
