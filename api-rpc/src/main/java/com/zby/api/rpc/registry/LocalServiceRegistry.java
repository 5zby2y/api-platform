package com.zby.api.rpc.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 内存注册中心（供本地单元测试与无 Nacos 环境验证使用）
 */
public class LocalServiceRegistry implements ServiceRegistry {

    private final Map<String, List<ServiceInstance>> registry = new ConcurrentHashMap<>();

    @Override
    public void register(String serviceName, String host, int port) {
        registry.computeIfAbsent(serviceName, k -> new CopyOnWriteArrayList<>()).add(new ServiceInstance(host, port));
    }

    @Override
    public List<ServiceInstance> discover(String serviceName) {
        List<ServiceInstance> list = registry.get(serviceName);
        return list == null ? Collections.emptyList() : new ArrayList<>(list);
    }
}
