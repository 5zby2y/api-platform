package com.zby.api.rpc.protocol;

/**
 * 自定义二进制 RPC 协议常量（固定 20 字节帧头）
 * [2B MAGIC][1B VERSION][1B SERIALIZER][1B MSG_TYPE][3B RESERVED][8B REQUEST_ID][4B BODY_LENGTH][BODY]
 */
public final class RpcProtocolConstants {

    public static final short MAGIC = (short) 0xCAFE;
    public static final byte VERSION = 1;
    public static final int HEADER_LENGTH = 20;
    public static final int LENGTH_FIELD_OFFSET = 16;
    public static final int LENGTH_FIELD_LENGTH = 4;
    public static final int MAX_FRAME_LENGTH = 10 * 1024 * 1024;

    public static final byte MSG_TYPE_REQUEST = 1;
    public static final byte MSG_TYPE_RESPONSE = 2;
    public static final byte MSG_TYPE_HEARTBEAT_PING = 3;
    public static final byte MSG_TYPE_HEARTBEAT_PONG = 4;

    private RpcProtocolConstants() {
    }
}
