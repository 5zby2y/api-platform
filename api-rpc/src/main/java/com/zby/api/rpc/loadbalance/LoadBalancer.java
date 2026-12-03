package com.zby.api.rpc.loadbalance;

import com.zby.api.rpc.registry.ServiceInstance;

import java.util.List;

/**
 * 负载均衡策略接口
 */
public interface LoadBalancer {

    ServiceInstance select(List<ServiceInstance> instances, String serviceName);
}
