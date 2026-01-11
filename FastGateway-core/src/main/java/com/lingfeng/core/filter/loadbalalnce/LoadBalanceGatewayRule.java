package com.lingfeng.core.filter.loadbalalnce;

import com.ling.common.config.ServiceInstance;
import com.lingfeng.core.context.GatewayContext;

/**
 * @author Lingfeng Su
 * @date 2026/1/10
 * @description
 */
public interface LoadBalanceGatewayRule {


    /**
     * 通过服务ID拿到对应的服务实例
     * @param serviceId
     * @param gray
     * @return
     */
    ServiceInstance choose(String serviceId, boolean gray);
}
