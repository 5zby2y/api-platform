package com.zby.api.rpc.protocol;

import com.zby.api.rpc.serializer.RpcSerializer;
import com.zby.api.rpc.serializer.SerializerFactory;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

/**
 * 自定义协议编码器：将 RpcMessage 编码为 20 字节帧头 + 序列化字节体
 */
public class RpcMessageEncoder extends MessageToByteEncoder<RpcMessage> {

    @Override
    protected void encode(ChannelHandlerContext ctx, RpcMessage msg, ByteBuf out) {
        out.writeShort(RpcProtocolConstants.MAGIC);
        out.writeByte(msg.getVersion());
        out.writeByte(msg.getSerializerType());
        out.writeByte(msg.getMsgType());
        out.writeZero(3);
        out.writeLong(msg.getRequestId());

        if (msg.getMsgType() == RpcProtocolConstants.MSG_TYPE_HEARTBEAT_PING
                || msg.getMsgType() == RpcProtocolConstants.MSG_TYPE_HEARTBEAT_PONG
                || msg.getData() == null) {
            out.writeInt(0);
            return;
        }
        RpcSerializer serializer = SerializerFactory.byCode(msg.getSerializerType());
        byte[] body = serializer.serialize(msg.getData());
        out.writeInt(body.length);
        out.writeBytes(body);
    }
}
