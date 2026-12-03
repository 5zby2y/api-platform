package com.zby.api.rpc.protocol;

import com.zby.api.rpc.model.RpcRequest;
import com.zby.api.rpc.model.RpcResponse;
import com.zby.api.rpc.serializer.RpcSerializer;
import com.zby.api.rpc.serializer.SerializerFactory;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;

/**
 * 自定义协议解码器：基于 LengthFieldBasedFrameDecoder 彻底解决 TCP 粘包与半包问题
 */
public class RpcMessageDecoder extends LengthFieldBasedFrameDecoder {

    public RpcMessageDecoder() {
        super(RpcProtocolConstants.MAX_FRAME_LENGTH, RpcProtocolConstants.LENGTH_FIELD_OFFSET, RpcProtocolConstants.LENGTH_FIELD_LENGTH, 0, 0);
    }

    @Override
    protected Object decode(ChannelHandlerContext ctx, ByteBuf in) throws Exception {
        ByteBuf frame = (ByteBuf) super.decode(ctx, in);
        if (frame == null) {
            return null;
        }
        try {
            short magic = frame.readShort();
            if (magic != RpcProtocolConstants.MAGIC) {
                throw new IllegalArgumentException("非法 RPC 协议魔数: " + Integer.toHexString(magic));
            }
            byte version = frame.readByte();
            byte serializerType = frame.readByte();
            byte msgType = frame.readByte();
            frame.skipBytes(3);
            long requestId = frame.readLong();
            int bodyLength = frame.readInt();

            Object data = null;
            if (bodyLength > 0) {
                byte[] body = new byte[bodyLength];
                frame.readBytes(body);
                RpcSerializer serializer = SerializerFactory.byCode(serializerType);
                if (msgType == RpcProtocolConstants.MSG_TYPE_REQUEST) {
                    data = serializer.deserialize(body, RpcRequest.class);
                } else if (msgType == RpcProtocolConstants.MSG_TYPE_RESPONSE) {
                    data = serializer.deserialize(body, RpcResponse.class);
                }
            }
            return new RpcMessage(version, serializerType, msgType, requestId, data);
        } finally {
            frame.release();
        }
    }
}
