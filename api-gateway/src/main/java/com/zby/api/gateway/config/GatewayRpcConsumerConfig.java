package com.zby.api.gateway.config;

import com.zby.api.common.service.InterfaceRpcService;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.rpc.config.ApiRpcProperties;
import com.zby.api.rpc.loadbalance.LoadBalancerFactory;
import com.zby.api.rpc.proxy.RpcClientProxyFactory;
import com.zby.api.rpc.registry.NacosServiceRegistry;
import com.zby.api.rpc.registry.ServiceRegistry;
import com.zby.api.rpc.serializer.SerializerFactory;
import com.zby.api.rpc.transport.NettyRpcClient;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

/**
 * 网关 RPC 消费端可插拔装配：
 * api.rpc.type=dubbo  -> 注入 Dubbo 远程代理
 * api.rpc.type=custom -> 注入自研 Netty RPC JDK 动态代理
 * 业务过滤器只面向 UserRpcService / InterfaceRpcService 编程，切换零侵入
 */
@Configuration
@EnableConfigurationProperties(ApiRpcProperties.class)
public class GatewayRpcConsumerConfig {

    @Configuration
    @EnableDubbo(scanBasePackages = "com.zby.api.gateway.config")
    @ConditionalOnProperty(prefix = "api.rpc", name = "type", havingValue = "dubbo", matchIfMissing = true)
    static class DubboConsumerMode {

        @Component
        static class DubboRefHolder {
            @DubboReference(check = false)
            private UserRpcService userRpcService;

            @DubboReference(check = false)
            private InterfaceRpcService interfaceRpcService;

            public UserRpcService getUserRpcService() { return userRpcService; }
            public InterfaceRpcService getInterfaceRpcService() { return interfaceRpcService; }
        }

        @Bean
        public UserRpcService userRpcService(DubboRefHolder holder) {
            return holder.getUserRpcService();
        }

        @Bean
        public InterfaceRpcService interfaceRpcService(DubboRefHolder holder) {
            return holder.getInterfaceRpcService();
        }
    }

    @Configuration
    @ConditionalOnProperty(prefix = "api.rpc", name = "type", havingValue = "custom")
    static class CustomRpcConsumerMode {

        @Bean(destroyMethod = "close")
        public ServiceRegistry customServiceRegistry(ApiRpcProperties props) {
            return new NacosServiceRegistry(props.getRegistryAddress());
        }

        @Bean(destroyMethod = "close")
        public NettyRpcClient customNettyRpcClient(ApiRpcProperties props) {
            return new NettyRpcClient(SerializerFactory.byName(props.getSerializer()).getCode(), props.getTimeoutMs());
        }

        @Bean
        public RpcClientProxyFactory customRpcProxyFactory(ApiRpcProperties props, ServiceRegistry registry, NettyRpcClient client) {
            return new RpcClientProxyFactory(registry, LoadBalancerFactory.create(props.getLoadbalance()), client);
        }

        @Bean
        public UserRpcService userRpcService(RpcClientProxyFactory factory) {
            return factory.create(UserRpcService.class);
        }

        @Bean
        public InterfaceRpcService interfaceRpcService(RpcClientProxyFactory factory) {
            return factory.create(InterfaceRpcService.class);
        }
    }
}
