package com.zby.api.rpc.registry;

import java.util.List;

/**
 * RPC 服务注册与发现中心接口
 */
public interface ServiceRegistry {

    void register(String serviceName, String host, int port);

    List<ServiceInstance> discover(String serviceName);

    default void close() {
    }
}
