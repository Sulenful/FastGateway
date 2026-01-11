package com.lingfeng.core.filter;

import com.lingfeng.core.context.GatewayContext;

public interface Filter {
    void doFilter(GatewayContext ctx) throws Exception;

    default int getOrder() {
        FilterAspect annotation = this.getClass().getAnnotation(FilterAspect.class);
        return annotation != null ? annotation.order() : 0;
    }
}
