package com.zby.api.rpc.loadbalance;

public final class LoadBalancerFactory {

    private LoadBalancerFactory() {
    }

    public static LoadBalancer create(String name) {
        if ("random".equalsIgnoreCase(name)) {
            return new RandomLoadBalancer();
        }
        return new RoundRobinLoadBalancer();
    }
}
