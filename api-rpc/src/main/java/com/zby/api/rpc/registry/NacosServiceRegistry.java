package com.zby.api.rpc.registry;

import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.naming.NamingFactory;
import com.alibaba.nacos.api.naming.NamingService;
import com.alibaba.nacos.api.naming.listener.NamingEvent;
import com.alibaba.nacos.api.naming.pojo.Instance;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 基于 Nacos 的服务注册与发现实现（复用现有 Nacos，带本地缓存与 subscribe 变更监听）
 */
@Slf4j
public class NacosServiceRegistry implements ServiceRegistry {

    private static final String SERVICE_PREFIX = "custom-rpc:";
    private final NamingService namingService;
    private final Map<String, List<ServiceInstance>> localCache = new ConcurrentHashMap<>();
    private final Set<String> subscribedServices = ConcurrentHashMap.newKeySet();

    public NacosServiceRegistry(String serverAddr) {
        try {
            this.namingService = NamingFactory.createNamingService(serverAddr);
        } catch (NacosException e) {
            throw new IllegalStateException("连接 Nacos 注册中心失败: " + serverAddr, e);
        }
    }

    @Override
    public void register(String serviceName, String host, int port) {
        String nacosName = SERVICE_PREFIX + serviceName;
        try {
            namingService.registerInstance(nacosName, host, port);
            log.info("自研 RPC 服务已注册至 Nacos: {} -> {}:{}", nacosName, host, port);
        } catch (NacosException e) {
            throw new IllegalStateException("注册服务到 Nacos 失败: " + nacosName, e);
        }
    }

    @Override
    public List<ServiceInstance> discover(String serviceName) {
        String nacosName = SERVICE_PREFIX + serviceName;
        List<ServiceInstance> cached = localCache.get(nacosName);
        if (cached != null && !cached.isEmpty()) {
            return cached;
        }
        try {
            List<ServiceInstance> instances = convert(namingService.selectInstances(nacosName, true));
            localCache.put(nacosName, instances);
            if (subscribedServices.add(nacosName)) {
                namingService.subscribe(nacosName, event -> {
                    if (event instanceof NamingEvent) {
                        List<ServiceInstance> refreshed = convert(((NamingEvent) event).getInstances());
                        localCache.put(nacosName, refreshed);
                        log.info("Nacos 推送自研 RPC 实例变更: {} -> {} 个可用节点", nacosName, refreshed.size());
                    }
                });
            }
            return instances;
        } catch (NacosException e) {
            throw new IllegalStateException("从 Nacos 发现服务失败: " + nacosName, e);
        }
    }

    private List<ServiceInstance> convert(List<Instance> instances) {
        if (instances == null || instances.isEmpty()) {
            return Collections.emptyList();
        }
        return instances.stream()
                .filter(i -> i.isHealthy() && i.isEnabled())
                .map(i -> new ServiceInstance(i.getIp(), i.getPort()))
                .collect(Collectors.toList());
    }

    @Override
    public void close() {
        try {
            namingService.shutDown();
        } catch (NacosException e) {
            log.warn("关闭 Nacos NamingService 失败: {}", e.getMessage());
        }
    }
}
