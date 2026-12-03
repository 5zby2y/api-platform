package com.zby.api.rpc.transport;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 服务端本地暴露接口注册表：维护 interfaceName -> 本地 Spring Bean 映射
 */
public class ServiceProviderRegistry {

    private final Map<String, Object> services = new ConcurrentHashMap<>();

    public void addService(Class<?> interfaceClass, Object serviceBean) {
        services.put(interfaceClass.getName(), serviceBean);
    }

    public Object getService(String interfaceName) {
        return services.get(interfaceName);
    }

    public Set<String> getServiceNames() {
        return services.keySet();
    }
}
