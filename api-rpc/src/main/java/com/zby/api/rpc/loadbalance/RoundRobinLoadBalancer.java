package com.zby.api.rpc.loadbalance;

import com.zby.api.rpc.registry.ServiceInstance;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 原子轮询负载均衡
 */
public class RoundRobinLoadBalancer implements LoadBalancer {

    private final Map<String, AtomicInteger> counters = new ConcurrentHashMap<>();

    @Override
    public ServiceInstance select(List<ServiceInstance> instances, String serviceName) {
        if (instances == null || instances.isEmpty()) {
            return null;
        }
        AtomicInteger counter = counters.computeIfAbsent(serviceName, k -> new AtomicInteger(0));
        int index = (counter.getAndIncrement() & Integer.MAX_VALUE) % instances.size();
        return instances.get(index);
    }
}
