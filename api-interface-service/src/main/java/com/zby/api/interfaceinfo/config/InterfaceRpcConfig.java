package com.zby.api.interfaceinfo.config;

import com.zby.api.common.dto.InterfaceInfoDTO;
import com.zby.api.common.dto.InvokeLogDTO;
import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.interfaceinfo.rpc.InterfaceRpcServiceImpl;
import com.zby.api.rpc.config.ApiRpcProperties;
import com.zby.api.rpc.loadbalance.LoadBalancerFactory;
import com.zby.api.rpc.proxy.RpcClientProxyFactory;
import com.zby.api.rpc.registry.NacosServiceRegistry;
import com.zby.api.rpc.registry.ServiceRegistry;
import com.zby.api.rpc.serializer.SerializerFactory;
import com.zby.api.rpc.transport.NettyRpcClient;
import com.zby.api.rpc.transport.NettyRpcServer;
import com.zby.api.rpc.transport.ServiceProviderRegistry;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.config.annotation.DubboService;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

/**
 * 接口服务可插拔 RPC 配置（同时管理本服务 Provider 暴露与 UserRpcService Consumer 消费）
 */
@Configuration
@EnableConfigurationProperties(ApiRpcProperties.class)
public class InterfaceRpcConfig {

    @Configuration
    @EnableDubbo(scanBasePackages = "com.zby.api.interfaceinfo.config")
    @ConditionalOnProperty(prefix = "api.rpc", name = "type", havingValue = "dubbo", matchIfMissing = true)
    static class DubboMode {

        @DubboService(interfaceClass = InterfaceRpcService.class)
        static class DubboInterfaceRpcExporter implements InterfaceRpcService {
            private final InterfaceRpcServiceImpl delegate;

            DubboInterfaceRpcExporter(InterfaceRpcServiceImpl delegate) {
                this.delegate = delegate;
            }

            @Override public InterfaceInfoDTO getPublishedInterface(String requestPath, String method) { return delegate.getPublishedInterface(requestPath, method); }
            @Override public boolean hasQuota(Long userId, Long interfaceId) { return delegate.hasQuota(userId, interfaceId); }
            @Override public boolean deductQuota(Long userId, Long interfaceId) { return delegate.deductQuota(userId, interfaceId); }
            @Override public void recordInvokeLog(InvokeLogDTO logDTO) { delegate.recordInvokeLog(logDTO); }
        }

        @Component
        static class DubboUserRefHolder {
            @DubboReference(check = false)
            private UserRpcService userRpcService;

            public UserRpcService getUserRpcService() {
                return userRpcService;
            }
        }

        @Bean
        public UserRpcService userRpcService(DubboUserRefHolder holder) {
            return holder.getUserRpcService();
        }
    }

    @Configuration
    @ConditionalOnProperty(prefix = "api.rpc", name = "type", havingValue = "custom")
    static class CustomRpcMode {

        @Bean(destroyMethod = "close")
        public ServiceRegistry customServiceRegistry(ApiRpcProperties props) {
            return new NacosServiceRegistry(props.getRegistryAddress());
        }

        @Bean(initMethod = "start", destroyMethod = "stop")
        public NettyRpcServer customNettyRpcServer(ApiRpcProperties props, InterfaceRpcServiceImpl interfaceRpcService, ServiceRegistry registry) {
            ServiceProviderRegistry providerRegistry = new ServiceProviderRegistry();
            providerRegistry.addService(InterfaceRpcService.class, interfaceRpcService);
            return new NettyRpcServer(props.getHost(), props.getPort(), providerRegistry, registry);
        }

        @Bean(destroyMethod = "close")
        public NettyRpcClient customNettyRpcClient(ApiRpcProperties props) {
            return new NettyRpcClient(SerializerFactory.byName(props.getSerializer()).getCode(), props.getTimeoutMs());
        }

        @Bean
        public UserRpcService userRpcService(ApiRpcProperties props, ServiceRegistry registry, NettyRpcClient client) {
            RpcClientProxyFactory factory = new RpcClientProxyFactory(registry, LoadBalancerFactory.create(props.getLoadbalance()), client);
            return factory.create(UserRpcService.class);
        }
    }
}
