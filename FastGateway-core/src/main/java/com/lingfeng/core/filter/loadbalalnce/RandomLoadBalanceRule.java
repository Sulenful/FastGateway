package com.lingfeng.core.filter.loadbalalnce;

import com.ling.common.config.ServiceInstance;

/**
 * @author Lingfeng Su
 * @date 2026/1/10
 * @description 随机负载均衡
 */
public class RandomLoadBalanceRule implements LoadBalanceGatewayRule{
    @Override
    public ServiceInstance choose(String serviceId, boolean gray) {
        return null;
    }
}
