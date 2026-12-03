package com.zby.api.user.config;

import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.dto.UserDTO;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.rpc.config.ApiRpcProperties;
import com.zby.api.rpc.registry.NacosServiceRegistry;
import com.zby.api.rpc.registry.ServiceRegistry;
import com.zby.api.rpc.transport.NettyRpcServer;
import com.zby.api.rpc.transport.ServiceProviderRegistry;
import com.zby.api.user.rpc.UserRpcServiceImpl;
import org.apache.dubbo.config.annotation.DubboService;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 用户服务可插拔 RPC 暴露配置：通过 api.rpc.type=dubbo|custom 一键切换
 */
@Configuration
@EnableConfigurationProperties(ApiRpcProperties.class)
public class UserRpcConfig {

    @Configuration
    @EnableDubbo(scanBasePackages = "com.zby.api.user.config")
    @ConditionalOnProperty(prefix = "api.rpc", name = "type", havingValue = "dubbo", matchIfMissing = true)
    static class DubboProviderMode {

        @DubboService(interfaceClass = UserRpcService.class)
        static class DubboUserRpcExporter implements UserRpcService {
            private final UserRpcServiceImpl delegate;

            DubboUserRpcExporter(UserRpcServiceImpl delegate) {
                this.delegate = delegate;
            }

            @Override public UserDTO getUserById(Long userId) { return delegate.getUserById(userId); }
            @Override public UserDTO getUserByAccessKey(String accessKey) { return delegate.getUserByAccessKey(accessKey); }
            @Override public UserAuthDTO getUserAuthByAccessKey(String accessKey) { return delegate.getUserAuthByAccessKey(accessKey); }
            @Override public UserAuthDTO getUserAuthById(Long userId) { return delegate.getUserAuthById(userId); }
            @Override public boolean validateAccessKey(String accessKey) { return delegate.validateAccessKey(accessKey); }
        }
    }

    @Configuration
    @ConditionalOnProperty(prefix = "api.rpc", name = "type", havingValue = "custom")
    static class CustomRpcProviderMode {

        @Bean(destroyMethod = "close")
        public ServiceRegistry customServiceRegistry(ApiRpcProperties props) {
            return new NacosServiceRegistry(props.getRegistryAddress());
        }

        @Bean(initMethod = "start", destroyMethod = "stop")
        public NettyRpcServer customNettyRpcServer(ApiRpcProperties props, UserRpcServiceImpl userRpcService, ServiceRegistry registry) {
            ServiceProviderRegistry providerRegistry = new ServiceProviderRegistry();
            providerRegistry.addService(UserRpcService.class, userRpcService);
            return new NettyRpcServer(props.getHost(), props.getPort(), providerRegistry, registry);
        }
    }
}
