package com.zby.api.rpc.registry;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServiceInstance {

    private String host;

    private int port;

    public String addressKey() {
        return host + ":" + port;
    }
}
