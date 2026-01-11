package com.lingfeng.core.filter.loadbalalnce;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ling.common.config.Rule;
import com.lingfeng.core.context.GatewayContext;
import com.lingfeng.core.filter.Filter;
import com.lingfeng.core.filter.FilterAspect;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.ling.common.constant.FilterConst.*;

/**
 * @author Lingfeng Su
 * @date 2026/1/10
 * @description
 */
@Slf4j(topic = "LoadBalanceFilter")
@FilterAspect(
        id = LOAD_BALANCE_FILTER_ID,
        name = LOAD_BALANCE_FILTER_NAME,
        order = LOAD_BALANCE_FILTER_ORDER
)
public class LoadBalanceFilter implements Filter {
    @Override
    public void doFilter(GatewayContext ctx) throws Exception {

    }

    /**
     * 获取负载均衡规则
     *
     * @param ctx
     * @return
     */
    public LoadBalanceGatewayRule getLoadBalanceRule(GatewayContext ctx) {
        LoadBalanceGatewayRule loadBalanceRule = null;
        Rule configRule = ctx.getRule();
        if (Objects.nonNull(configRule)) {
            Set<Rule.FilterConfig> filterConfigs = configRule.getFilterConfigs();
            Iterator<Rule.FilterConfig> iterator = filterConfigs.iterator();
            Rule.FilterConfig filterConfig;
            while (iterator.hasNext()) {
                filterConfig = iterator.next();
                if (Objects.isNull(filterConfig)) {
                    continue;
                }
                String filterId = filterConfig.getId();
                if (LOAD_BALANCE_FILTER_ID.equals(filterId)) {
                    // 匹配负载均衡过滤器
                    String config = filterConfig.getConfig();
                    // 默认使用权重负载均衡过滤器
                    String strategy = LOAD_BALANCE_STRATEGY_WEIGHT;
                    if (StringUtils.isNotEmpty(config)) {
                        Map<String, String> configMap = JSON.parseObject(config, Map.class);
                        strategy = configMap.getOrDefault(LOAD_BALANCE_KEY, strategy);
                    }
                    switch (strategy) {
                        case LOAD_BALANCE_STRATEGY_RANDOM:
                            break;
//                            loadBalanceRule =
                    }
                }
            }
        }
        return null;
    }


}
