package com.zby.api.rpc.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 统一 RPC 引擎配置（支持在 dubbo 与自研 custom RPC 之间一键切换）
 */
@Data
@ConfigurationProperties(prefix = "api.rpc")
public class ApiRpcProperties {

    /** RPC 引擎类型：dubbo | custom */
    private String type = "dubbo";

    /** 自研 RPC 服务端对外注册 IP */
    private String host = "127.0.0.1";

    /** 自研 RPC Netty 监听端口 */
    private int port = 29881;

    /** Nacos 注册中心地址 */
    private String registryAddress = "127.0.0.1:8848";

    /** 序列化策略：json | jdk */
    private String serializer = "json";

    /** 负载均衡策略：roundRobin | random */
    private String loadbalance = "roundRobin";

    /** 单次远程调用超时（毫秒） */
    private long timeoutMs = 3000;
}
