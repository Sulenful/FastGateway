package com.lingfeng.core.filter;

import com.lingfeng.core.context.GatewayContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Lingfeng Su
 * @date 2026/1/10
 * @description
 */
@Slf4j(topic = "GatewayFilterChain")
public class GatewayFilterChain {
    private List<Filter> filters = new ArrayList<>(10);

    /**
     * 添加过滤器
     *
     * @param filter
     * @return
     */
    public GatewayFilterChain addFilter(Filter filter) {
        filters.add(filter);
        return this;
    }

    /**
     * 添加过滤器列表
     *
     * @param filters
     * @return
     */
    public GatewayFilterChain addFilterList(List<Filter>  filters) {
        this.filters.addAll(filters);
        return this;
    }

    /**
     * 执行过滤器处理流程
     *
     * @param ctx
     * @return
     * @throws Exception
     */
    public GatewayContext doFilter(GatewayContext ctx) throws Exception {
        if (CollectionUtils.isEmpty(this.filters)) {
            return ctx;
        }

        try {
            for (Filter filter : this.filters) {
                // 遍历过滤器链
                filter.doFilter(ctx);
                if (ctx.isTerminated()) {
                    break;
                }
            }
        } catch (Exception e) {
            log.error("执行过滤器发送异常，异常信息: {}", e.getMessage());
            throw e;
        }
        return ctx;
    }
}
