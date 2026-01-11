package com.lingfeng.core.filter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.ling.common.config.Rule;
import com.ling.common.constant.FilterConst;
import com.lingfeng.core.context.GatewayContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.checkerframework.checker.index.qual.SameLen;
import org.checkerframework.checker.nullness.qual.PolyNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * @author Lingfeng Su
 * @date 2026/1/10
 * @description 网关过滤器链工厂
 */
@Slf4j(topic = "GatewayFilterChainFactory")
public final class GatewayFilterChainFactory implements FilterChainFactory{

    private GatewayFilterChainFactory() {
        // 加载所有过滤器
        ServiceLoader<Filter> serviceLoader = ServiceLoader.load(Filter.class);
        serviceLoader.stream().forEach(filterProvider -> {
            Filter filter = filterProvider.get();
            FilterAspect annotation = filter.getClass().getAnnotation(FilterAspect.class);
            String filterId = annotation.id();
            log.info("load filter success:{},{},{},{}", filter.getClass(), filterId, annotation.name(),
                    annotation.order());
            if (Objects.nonNull(annotation)) {
                if (StringUtils.isEmpty(filterId)) {
                    filterId = filter.getClass().getName();
                }
                processorFilterMap.put(filterId, filter);
            }
        });
    }

    private static class SingletonHolder {
        private static final GatewayFilterChainFactory INSTANCE = new GatewayFilterChainFactory();
    }

    public static GatewayFilterChainFactory getInstance() {
        return SingletonHolder.INSTANCE;
    }

    public static void main(String[] args) {
        GatewayFilterChainFactory instance = GatewayFilterChainFactory.getInstance();
        System.out.println();
    }

    /**
     * 过滤器链缓存，过期时间10分钟
     */
    private final Cache<String, GatewayFilterChain> chainCache = Caffeine.newBuilder()
            .recordStats()
            .expireAfterWrite(10, TimeUnit.MINUTES)
            .build();

    /**
     * 过滤器存储映射
     *
     */
    private final Map<String, Filter> processorFilterMap = new ConcurrentHashMap<>();

    @Override
    public GatewayFilterChain buildFilterChain(GatewayContext ctx) throws Exception {
        // 获取缓存值，没有则创建
        return chainCache.get(ctx.getRule().getId(), k -> doBuildFilterChain(ctx.getRule()));
    }

    /**
     * 构建过滤器链
     *
     * @param rule
     * @return
     */
    private GatewayFilterChain doBuildFilterChain(Rule rule) {
        GatewayFilterChain chain = new GatewayFilterChain();
        List<Filter> filters = new ArrayList<>();
        // 手动添加过滤器
        filters.add(getFilterInfo(FilterConst.GRAY_FILTER_ID));
        filters.add(getFilterInfo(FilterConst.MOCK_FILTER_ID));
        if (rule != null) {
            Set<Rule.FilterConfig> filterConfigs = rule.getFilterConfigs();
            Iterator<Rule.FilterConfig> iterator = filterConfigs.iterator();
            Rule.FilterConfig filterConfig;
            while (iterator.hasNext()) {
                filterConfig = iterator.next();
                if (Objects.isNull(filterConfig)) {
                    continue;
                }
                String filterId = filterConfig.getId();
                if (StringUtils.isNotEmpty(filterId) && Objects.nonNull(getFilterInfo(filterId))) {
                    Filter filter = getFilterInfo(filterId);
                    filters.add(filter);
                }
            }
        }

        // 添加路由过滤器
        filters.add(getFilterInfo(FilterConst.ROUTER_FILTER_ID));
        // 排序
        filters.sort(Comparator.comparingInt(Filter::getOrder));
        // 添加到链表中
        chain.addFilterList(filters);
        return chain;
    }

    /**
     * 获取过滤器信息
     *
     * @param filterId
     * @return
     */
    @Override
    @SuppressWarnings("unchecked")
    public Filter getFilterInfo(String filterId) {
        return processorFilterMap.get(filterId);
    }
}
