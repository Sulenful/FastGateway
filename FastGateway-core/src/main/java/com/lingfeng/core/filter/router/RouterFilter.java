package com.lingfeng.core.filter.router;

import com.ling.common.ResponseCode;
import com.ling.common.config.Rule;
import com.lingfeng.core.ConfigLoader;
import com.lingfeng.core.context.GatewayContext;
import com.lingfeng.core.filter.Filter;
import com.lingfeng.core.filter.FilterAspect;
import com.lingfeng.core.helper.AsyncHttpHelper;
import com.lingfeng.core.response.GatewayResponse;
import com.netflix.hystrix.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.asynchttpclient.Request;
import org.asynchttpclient.Response;
import org.checkerframework.checker.units.qual.Time;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import static com.ling.common.constant.FilterConst.*;

/**
 * @author Lingfeng Su
 * @date 2026/1/11
 * @description
 */
@Slf4j(topic = "RouterFilter")
@FilterAspect(id = ROUTER_FILTER_ID,
        name = ROUTER_FILTER_NAME,
        order = ROUTER_FILTER_ORDER)
public class RouterFilter implements Filter {

    private static Logger accessLog = LoggerFactory.getLogger("accessLog");

    @Override
    public void doFilter(GatewayContext ctx) throws Exception {
        Optional<Rule.HystrixConfig> hystrixConfig = getHystrixConfig(ctx);
        if (hystrixConfig.isPresent()) {
            routeWithHystrix(ctx, hystrixConfig);
        } else {
            route(ctx, hystrixConfig);
        }
    }

    /**
     * 使用Hystrix进行路由
     *
     * @param ctx
     * @param hystrixConfig
     */
    private void routeWithHystrix(GatewayContext ctx, Optional<Rule.HystrixConfig> hystrixConfig) {
        // 熔断器参数
        HystrixCommand.Setter setter =
                HystrixCommand.Setter.withGroupKey(HystrixCommandGroupKey.Factory.asKey(ctx.getUniqueId()))
                        .andCommandKey(HystrixCommandKey.Factory.asKey(ctx.getRequest().getPath()))
                        .andThreadPoolPropertiesDefaults(HystrixThreadPoolProperties.Setter()
                                .withCoreSize(hystrixConfig.get().getThreadCoreSize()))
                        .andCommandPropertiesDefaults(HystrixCommandProperties.Setter()
                                // 使用线程隔离
                                .withExecutionIsolationStrategy(HystrixCommandProperties.ExecutionIsolationStrategy.THREAD)
                                // 超时时间，超时后触发熔断
                                .withExecutionTimeoutInMilliseconds(hystrixConfig.get().getTimeoutInMilliseconds())
                                // 发生超时时，中断执行线程
                                .withExecutionIsolationThreadInterruptOnTimeout(true)
                                // 启动超时机制
                                .withExecutionTimeoutEnabled(true));

        // 创建一个新的HystrixCommand，执行实际路由操作
        new HystrixCommand<>(setter) {

            @Override
            protected Object run() throws Exception {
                // 在Hystrix命令中执行路由
                route(ctx, hystrixConfig).get();
                return null;
            }

            @Override
            protected Object getFallback() {
                // 熔断发生时，执行降级处理
                if (isFailedExecution() && getFailedExecutionException() instanceof TimeoutException) {
                    // 设置自定义异常处理逻辑
                    ctx.setResponse(GatewayResponse.buildGatewayResponse(
                            ResponseCode.GATEWAY_FALLBACK
                    ));
                } else {
                    // 其他类型的熔断
                    ctx.setResponse(hystrixConfig.get().getFallbackResponse());
                }
                ctx.written();
                return null;
            }
        }.execute();  // 执行Hystrix命令
    }

    /**
     * 获取hystrix的配置
     *
     * @param gatewayContext
     * @return
     */
    private static Optional<Rule.HystrixConfig> getHystrixConfig(GatewayContext gatewayContext) {
        Rule rule = gatewayContext.getRule();
        Optional<Rule.HystrixConfig> hystrixConfig =
                rule.getHystrixConfigs().stream().filter(c -> StringUtils.equals(c.getPath(),
                        gatewayContext.getRequest().getPath())).findFirst();
        return hystrixConfig;
    }

    /**
     * 路由到目标服务
     *
     * @param gatewayContext
     * @param hystrixConfig
     * @return
     */
    private CompletableFuture<Response> route(GatewayContext gatewayContext,
                                              Optional<Rule.HystrixConfig> hystrixConfig) {
        // 获取异步请求对象
        Request request = gatewayContext.getRequest().build();
        // 执行请求（路由）
        CompletableFuture<Response> future = AsyncHttpHelper.getInstance().executeRequest(request);
        boolean whenComplete = ConfigLoader.getInstance().isWhenComplete();
        if (whenComplete) {
            // 同步执行回调
            future.whenComplete(((response, throwable) -> {
                complete(request, response, throwable, gatewayContext, hystrixConfig);
            }));
        } else {
            future.whenCompleteAsync((response, throwable) -> {
                complete(request, response, throwable, gatewayContext, hystrixConfig);
            });
        }
        return future;
    }

    /**
     * 处理响应
     *
     * @param request
     * @param response
     * @param throwable
     * @param gatewayContext
     * @param hystrixConfig
     */
    private void complete(Request request,
                          Response response,
                          Throwable throwable,
                          GatewayContext gatewayContext,
                          Optional<Rule.HystrixConfig> hystrixConfig) {
        // 请求已完成，释放请求资源
        gatewayContext.releaseRequest();
        // 获取规则
        Rule rule = gatewayContext.getRule();
        // 获取当前重试次数
        int currentRetryTimes = gatewayContext.getCurrentRetryTimes();
        // 获取最大重试次数
        int confRetryTimes = rule.getRetryConfig().getTimes();
        // throwable不为空，则说明请求失败
        // 连接超时，连接失败可重试
        if ((throwable instanceof TimeoutException || throwable instanceof IOException) &&
                currentRetryTimes <= confRetryTimes && hystrixConfig.isPresent())
            doRetry(gatewayContext, currentRetryTimes);

        try {
            if (Objects.nonNull(throwable)) {
                String url = request.getUrl();
                if (throwable instanceof TimeoutException) {
                    log.warn("请求超时，url: {}", url);
//                    gatewayContext.setThrowable(new ResponseException(ResponseCode.REQUEST_TIMEOUT));
                    gatewayContext.setResponse(GatewayResponse.buildGatewayResponse(ResponseCode.REQUEST_TIMEOUT));
                } else {
//                    gatewayContext.setThrowable(new ConnectException(throwable, gatewayContext.getUniqueId(), url,
//                            ResponseCode.HTTP_RESPONSE_ERROR));
                    gatewayContext.setResponse(GatewayResponse.buildGatewayResponse(ResponseCode.HTTP_RESPONSE_ERROR));
                }
            }
        } catch (Throwable t) {
//            gatewayContext.setThrowable(new ResponseException(ResponseCode.INTERNAL_ERROR));
            gatewayContext.setResponse(GatewayResponse.buildGatewayResponse(ResponseCode.INTERNAL_ERROR));
            log.error("complete error", t);
        } finally {
            gatewayContext.written();
//            ResponseHelper.writeResponse(gatewayContext);

            //增加日志记录
            accessLog.info("{} {} {} {} {} {} {}",
                    System.currentTimeMillis() - gatewayContext.getRequest().getBeginTime(),
                    gatewayContext.getRequest().getClientIp(),
                    gatewayContext.getRequest().getUniqueId(),
                    gatewayContext.getRequest().getMethod(),
                    gatewayContext.getRequest().getPath(),
                    gatewayContext.getResponse().getHttpResponseStatus().code(),
                    gatewayContext.getResponse().getFutureResponse().getResponseBodyAsBytes().length);

        }
    }

    private void doRetry(GatewayContext gatewayContext, int currentRetryTimes) {
        
    }
}
