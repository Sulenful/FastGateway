package com.lingfeng.core.filter;

import com.lingfeng.core.context.GatewayContext;

/**
 * @author Lingfeng Su
 * @date 2026/1/10
 * @description 过滤器工厂
 */
public interface FilterChainFactory {

    /**
     * 构造过滤器链条
     *
     * @param ctx
     * @return
     * @throws Exception
     */
    GatewayFilterChain buildFilterChain(GatewayContext ctx) throws Exception;

    /**
     * 获取过滤器信息
     *
     * @param filterId 过滤器ID
     * @return
     * @param <T>
     * @throws Exception
     */
    <T> T getFilterInfo(String filterId) throws Exception;
}
