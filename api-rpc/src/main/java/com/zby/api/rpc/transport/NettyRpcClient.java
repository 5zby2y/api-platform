package com.zby.api.rpc.transport;

import com.zby.api.rpc.model.RpcRequest;
import com.zby.api.rpc.model.RpcResponse;
import com.zby.api.rpc.protocol.RpcMessage;
import com.zby.api.rpc.protocol.RpcMessageDecoder;
import com.zby.api.rpc.protocol.RpcMessageEncoder;
import com.zby.api.rpc.protocol.RpcProtocolConstants;
import com.zby.api.rpc.registry.ServiceInstance;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 自研 RPC Netty 客户端：支持 Channel 长连接池复用、写空闲自动心跳保活与 CompletableFuture 异步转同步
 */
@Slf4j
public class NettyRpcClient {

    private final byte serializerCode;
    private final long timeoutMs;
    private final EventLoopGroup eventLoopGroup;
    private final Bootstrap bootstrap;
    private final Map<String, Channel> channelPool = new ConcurrentHashMap<>();
    private final Map<Long, CompletableFuture<RpcResponse>> pendingRequests = new ConcurrentHashMap<>();
    private final AtomicLong requestIdGenerator = new AtomicLong(1);

    public NettyRpcClient(byte serializerCode, long timeoutMs) {
        this.serializerCode = serializerCode;
        this.timeoutMs = timeoutMs;
        this.eventLoopGroup = new NioEventLoopGroup();
        this.bootstrap = new Bootstrap()
                .group(eventLoopGroup)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.TCP_NODELAY, true)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) Math.min(timeoutMs, 5000))
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ch.pipeline()
                                .addLast(new IdleStateHandler(0, 20, 0, TimeUnit.SECONDS))
                                .addLast(new RpcMessageDecoder())
                                .addLast(new RpcMessageEncoder())
                                .addLast(new ClientHandler());
                    }
                });
    }

    public RpcResponse sendRequest(ServiceInstance instance, RpcRequest request) {
        long reqId = requestIdGenerator.getAndIncrement();
        request.setRequestId(reqId);
        CompletableFuture<RpcResponse> future = new CompletableFuture<>();
        pendingRequests.put(reqId, future);

        try {
            Channel channel = getOrConnect(instance);
            RpcMessage msg = new RpcMessage(RpcProtocolConstants.VERSION, serializerCode, RpcProtocolConstants.MSG_TYPE_REQUEST, reqId, request);
            channel.writeAndFlush(msg).addListener((ChannelFutureListener) f -> {
                if (!f.isSuccess()) {
                    pendingRequests.remove(reqId);
                    future.completeExceptionally(f.cause());
                }
            });
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            pendingRequests.remove(reqId);
            throw new RuntimeException("自研 RPC 调用失败 (" + instance.addressKey() + "): " + e.getMessage(), e);
        }
    }

    private Channel getOrConnect(ServiceInstance instance) throws InterruptedException {
        String key = instance.addressKey();
        Channel existing = channelPool.get(key);
        if (existing != null && existing.isActive()) {
            return existing;
        }
        synchronized (this) {
            existing = channelPool.get(key);
            if (existing != null && existing.isActive()) {
                return existing;
            }
            Channel channel = bootstrap.connect(instance.getHost(), instance.getPort()).sync().channel();
            channelPool.put(key, channel);
            return channel;
        }
    }

    public void close() {
        channelPool.values().forEach(Channel::close);
        channelPool.clear();
        eventLoopGroup.shutdownGracefully();
    }

    private class ClientHandler extends SimpleChannelInboundHandler<RpcMessage> {

        @Override
        protected void channelRead0(ChannelHandlerContext ctx, RpcMessage msg) {
            if (msg.getMsgType() == RpcProtocolConstants.MSG_TYPE_HEARTBEAT_PONG) {
                return;
            }
            if (msg.getMsgType() == RpcProtocolConstants.MSG_TYPE_RESPONSE && msg.getData() instanceof RpcResponse) {
                CompletableFuture<RpcResponse> future = pendingRequests.remove(msg.getRequestId());
                if (future != null) {
                    future.complete((RpcResponse) msg.getData());
                }
            }
        }

        @Override
        public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
            if (evt instanceof IdleStateEvent && ((IdleStateEvent) evt).state() == IdleState.WRITER_IDLE) {
                RpcMessage ping = new RpcMessage(RpcProtocolConstants.VERSION, serializerCode, RpcProtocolConstants.MSG_TYPE_HEARTBEAT_PING, 0L, null);
                ctx.writeAndFlush(ping).addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
            } else {
                super.userEventTriggered(ctx, evt);
            }
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
            log.warn("NettyRpcClient 连接异常: {}", cause.getMessage());
            ctx.close();
        }
    }
}
