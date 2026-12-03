package com.zby.api.rpc.proxy;

import com.zby.api.rpc.loadbalance.LoadBalancer;
import com.zby.api.rpc.model.RpcRequest;
import com.zby.api.rpc.model.RpcResponse;
import com.zby.api.rpc.registry.ServiceInstance;
import com.zby.api.rpc.registry.ServiceRegistry;
import com.zby.api.rpc.transport.NettyRpcClient;

import java.lang.reflect.Proxy;
import java.util.List;

/**
 * 客户端 JDK 动态代理工厂：让业务代码像调用本地接口一样发起自研 Netty RPC 调用
 */
public class RpcClientProxyFactory {

    private final ServiceRegistry serviceRegistry;
    private final LoadBalancer loadBalancer;
    private final NettyRpcClient nettyRpcClient;

    public RpcClientProxyFactory(ServiceRegistry serviceRegistry, LoadBalancer loadBalancer, NettyRpcClient nettyRpcClient) {
        this.serviceRegistry = serviceRegistry;
        this.loadBalancer = loadBalancer;
        this.nettyRpcClient = nettyRpcClient;
    }

    @SuppressWarnings("unchecked")
    public <T> T create(Class<T> interfaceClass) {
        return (T) Proxy.newProxyInstance(interfaceClass.getClassLoader(), new Class<?>[]{interfaceClass}, (proxy, method, args) -> {
            if (Object.class.equals(method.getDeclaringClass())) {
                return method.invoke(this, args);
            }
            String serviceName = interfaceClass.getName();
            List<ServiceInstance> instances = serviceRegistry.discover(serviceName);
            ServiceInstance target = loadBalancer.select(instances, serviceName);
            if (target == null) {
                throw new IllegalStateException("未发现可用自研 RPC 提供者: " + serviceName);
            }
            RpcRequest request = new RpcRequest(0L, serviceName, method.getName(), method.getParameterTypes(), args);
            RpcResponse response = nettyRpcClient.sendRequest(target, request);
            if (response == null || response.getCode() != 0) {
                throw new RuntimeException("远程 RPC 执行异常: " + (response == null ? "响应为空" : response.getMessage()));
            }
            return response.getData();
        });
    }
}
