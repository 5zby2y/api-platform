package com.zby.api.rpc.transport;

import com.zby.api.rpc.model.RpcRequest;
import com.zby.api.rpc.model.RpcResponse;
import com.zby.api.rpc.protocol.RpcMessage;
import com.zby.api.rpc.protocol.RpcMessageDecoder;
import com.zby.api.rpc.protocol.RpcMessageEncoder;
import com.zby.api.rpc.protocol.RpcProtocolConstants;
import com.zby.api.rpc.registry.ServiceRegistry;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 自研 RPC Netty 服务端：支持自定义二进制协议、空闲读超时检测、心跳回复与业务线程池反射调用
 */
@Slf4j
public class NettyRpcServer {

    private final String host;
    private final int port;
    private final ServiceProviderRegistry providerRegistry;
    private final ServiceRegistry serviceRegistry;
    private final ExecutorService bizExecutor = Executors.newFixedThreadPool(Math.max(4, Runtime.getRuntime().availableProcessors() * 2));

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private int boundPort;

    public NettyRpcServer(String host, int port, ServiceProviderRegistry providerRegistry, ServiceRegistry serviceRegistry) {
        this.host = host;
        this.port = port;
        this.providerRegistry = providerRegistry;
        this.serviceRegistry = serviceRegistry;
    }

    public void start() {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();
        try {
            ServerBootstrap bootstrap = new ServerBootstrap()
                    .group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 128)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline()
                                    .addLast(new IdleStateHandler(60, 0, 0, TimeUnit.SECONDS))
                                    .addLast(new RpcMessageDecoder())
                                    .addLast(new RpcMessageEncoder())
                                    .addLast(new ServerHandler());
                        }
                    });
            ChannelFuture future = bootstrap.bind(port).sync();
            serverChannel = future.channel();
            boundPort = ((InetSocketAddress) serverChannel.localAddress()).getPort();
            log.info("自研 RPC Netty 服务端已启动，监听端口: {}", boundPort);

            for (String serviceName : providerRegistry.getServiceNames()) {
                serviceRegistry.register(serviceName, host, boundPort);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("启动 NettyRpcServer 失败", e);
        }
    }

    public int getBoundPort() {
        return boundPort;
    }

    public void stop() {
        if (serverChannel != null) {
            serverChannel.close();
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
        bizExecutor.shutdown();
    }

    private class ServerHandler extends SimpleChannelInboundHandler<RpcMessage> {

        @Override
        protected void channelRead0(ChannelHandlerContext ctx, RpcMessage msg) {
            if (msg.getMsgType() == RpcProtocolConstants.MSG_TYPE_HEARTBEAT_PING) {
                ctx.writeAndFlush(new RpcMessage(RpcProtocolConstants.VERSION, msg.getSerializerType(), RpcProtocolConstants.MSG_TYPE_HEARTBEAT_PONG, msg.getRequestId(), null));
                return;
            }
            if (msg.getMsgType() != RpcProtocolConstants.MSG_TYPE_REQUEST || !(msg.getData() instanceof RpcRequest)) {
                return;
            }
            RpcRequest request = (RpcRequest) msg.getData();
            bizExecutor.execute(() -> {
                RpcResponse response = invokeLocal(request);
                RpcMessage respMsg = new RpcMessage(RpcProtocolConstants.VERSION, msg.getSerializerType(), RpcProtocolConstants.MSG_TYPE_RESPONSE, msg.getRequestId(), response);
                ctx.writeAndFlush(respMsg);
            });
        }

        private RpcResponse invokeLocal(RpcRequest request) {
            Object serviceBean = providerRegistry.getService(request.getInterfaceName());
            if (serviceBean == null) {
                return RpcResponse.fail(request.getRequestId(), "未找到目标 RPC 服务: " + request.getInterfaceName());
            }
            try {
                Class<?> interfaceClass = Class.forName(request.getInterfaceName());
                Method method = interfaceClass.getMethod(request.getMethodName(), request.getParamTypes());
                Object result = method.invoke(serviceBean, request.getArgs());
                return RpcResponse.ok(request.getRequestId(), result);
            } catch (InvocationTargetException e) {
                Throwable target = e.getTargetException() != null ? e.getTargetException() : e;
                return RpcResponse.fail(request.getRequestId(), target.getMessage());
            } catch (Exception e) {
                return RpcResponse.fail(request.getRequestId(), "反射调用失败: " + e.getMessage());
            }
        }

        @Override
        public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
            if (evt instanceof IdleStateEvent && ((IdleStateEvent) evt).state() == IdleState.READER_IDLE) {
                log.debug("客户端长时间无心跳，关闭空闲连接: {}", ctx.channel().remoteAddress());
                ctx.close();
            } else {
                super.userEventTriggered(ctx, evt);
            }
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
            log.warn("NettyRpcServer 连接异常: {}", cause.getMessage());
            ctx.close();
        }
    }
}
