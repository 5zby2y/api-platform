package com.zby.api.rpc;

import com.zby.api.common.dto.UserAuthDTO;
import com.zby.api.common.dto.UserDTO;
import com.zby.api.common.service.UserRpcService;
import com.zby.api.rpc.loadbalance.LoadBalancerFactory;
import com.zby.api.rpc.proxy.RpcClientProxyFactory;
import com.zby.api.rpc.registry.LocalServiceRegistry;
import com.zby.api.rpc.serializer.SerializerFactory;
import com.zby.api.rpc.transport.NettyRpcClient;
import com.zby.api.rpc.transport.NettyRpcServer;
import com.zby.api.rpc.transport.ServiceProviderRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class CustomRpcEndToEndTest {

    @Test
    void testJsonAndJdkSerializersOverRealNettyTcp() throws Exception {
        LocalServiceRegistry registry = new LocalServiceRegistry();
        ServiceProviderRegistry providerRegistry = new ServiceProviderRegistry();
        providerRegistry.addService(UserRpcService.class, new StubUserRpcService());

        NettyRpcServer server = new NettyRpcServer("127.0.0.1", 0, providerRegistry, registry);
        server.start();
        assertTrue(server.getBoundPort() > 0);

        NettyRpcClient jsonClient = new NettyRpcClient(SerializerFactory.byName("json").getCode(), 3000);
        NettyRpcClient jdkClient = new NettyRpcClient(SerializerFactory.byName("jdk").getCode(), 3000);
        try {
            UserRpcService jsonProxy = new RpcClientProxyFactory(registry, LoadBalancerFactory.create("roundRobin"), jsonClient).create(UserRpcService.class);
            UserAuthDTO auth = jsonProxy.getUserAuthByAccessKey("ak_1");
            assertNotNull(auth);
            assertEquals("sk_1", auth.getSecretKey());
            assertTrue(jsonProxy.validateAccessKey("ak_1"));
            assertNull(jsonProxy.getUserAuthByAccessKey("ak_missing"));

            // 验证 JDK 序列化 + 20 线程并发粘包拆包与 requestId 精准匹配
            UserRpcService jdkProxy = new RpcClientProxyFactory(registry, LoadBalancerFactory.create("random"), jdkClient).create(UserRpcService.class);
            ExecutorService pool = Executors.newFixedThreadPool(8);
            List<Future<UserDTO>> futures = new ArrayList<>();
            for (long i = 1; i <= 20; i++) {
                final long uid = i;
                futures.add(pool.submit(() -> jdkProxy.getUserById(uid)));
            }
            for (int i = 0; i < 20; i++) {
                UserDTO dto = futures.get(i).get(5, TimeUnit.SECONDS);
                assertEquals(Long.valueOf(i + 1), dto.getId());
                assertEquals("user_" + (i + 1), dto.getUsername());
            }
            pool.shutdown();
        } finally {
            jsonClient.close();
            jdkClient.close();
            server.stop();
        }
    }

    static class StubUserRpcService implements UserRpcService {
        @Override
        public UserDTO getUserById(Long userId) {
            UserDTO dto = new UserDTO();
            dto.setId(userId);
            dto.setUsername("user_" + userId);
            dto.setRole("USER");
            dto.setStatus(1);
            return dto;
        }

        @Override
        public UserDTO getUserByAccessKey(String accessKey) {
            return "ak_1".equals(accessKey) ? getUserById(1L) : null;
        }

        @Override
        public UserAuthDTO getUserAuthByAccessKey(String accessKey) {
            if (!"ak_1".equals(accessKey)) {
                return null;
            }
            UserAuthDTO dto = new UserAuthDTO();
            dto.setId(1L);
            dto.setUsername("admin");
            dto.setAccessKey("ak_1");
            dto.setSecretKey("sk_1");
            dto.setStatus(1);
            return dto;
        }

        @Override
        public UserAuthDTO getUserAuthById(Long userId) {
            return getUserAuthByAccessKey("ak_1");
        }

        @Override
        public boolean validateAccessKey(String accessKey) {
            return "ak_1".equals(accessKey);
        }
    }
}
