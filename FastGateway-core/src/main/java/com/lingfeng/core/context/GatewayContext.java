package com.lingfeng.core.context;

import com.ling.common.config.Rule;
import com.ling.common.utils.AssertUtil;
import com.lingfeng.core.request.GatewayRequest;
import com.lingfeng.core.response.GatewayResponse;
import io.micrometer.core.instrument.Timer;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.ReferenceCountUtil;
import lombok.Getter;
import lombok.Setter;

/**
 * @author Lingfeng Su
 * @date 2026/1/10
 * @description 网关上下文信息
 */
public class GatewayContext extends BasicContext {
    /**
     * 上下文状态
     *
     */
    protected volatile int status = IContext.RUNNING;

    /**
     * 网关请求
     *
     */
    private GatewayRequest request;


    /**
     * 网关响应
     *
     */
    private GatewayResponse response;

    private int currentRetryTimes;


    /**
     * 网关规则
     *
     */
    private Rule rule;

    @Setter
    @Getter
    private boolean gray;

    @Setter
    @Getter
    private Timer.Sample timerSample;

    /**
     * 构造函数
     *
     * @param protocol          协议
     * @param nettyCtx          netty上下文
     * @param keepAlive         是否保持长连接
     * @param request           网关请求
     * @param rule              网关规则
     * @param currentRetryTimes 当前重试次数
     */
    public GatewayContext(String protocol, ChannelHandlerContext nettyCtx, boolean keepAlive,
                          GatewayRequest request, Rule rule, int currentRetryTimes) {
        super(protocol, nettyCtx, keepAlive);
    }

    public static class Builder {
        private String protocol;
        private ChannelHandlerContext nettyCtx;
        private boolean keepAlive;
        private GatewayRequest request;
        private Rule rule;

        private Builder() {
        }

        public Builder protocol(String protocol) {
            this.protocol = protocol;
            return this;
        }

        public Builder nettyCtx(ChannelHandlerContext nettyCtx) {
            this.nettyCtx = nettyCtx;
            return this;
        }

        public Builder keepAlive(boolean keepAlive) {
            this.keepAlive = keepAlive;
            return this;
        }

        public Builder request(GatewayRequest request) {
            this.request = request;
            return this;
        }

        public Builder rule(Rule rule) {
            this.rule = rule;
            return this;
        }

        public GatewayContext build() {
            AssertUtil.notNull(protocol, "protocol 不能为空");

            AssertUtil.notNull(nettyCtx, "nettyCtx 不能为空");

            AssertUtil.notNull(request, "request 不能为空");

            AssertUtil.notNull(rule, "rule 不能为空");
            return new GatewayContext(protocol, nettyCtx, keepAlive, request, rule, 0);
        }

    }
    @Override
    public GatewayRequest getRequest() {
        return request;
    }

    public void setRequest(GatewayRequest request) {
        this.request = request;
    }

    @Override
    public GatewayResponse getResponse() {
        return response;
    }

    public void setResponse(Object response) {
        this.response = (GatewayResponse) response;
    }

    @Override
    public Rule getRule() {
        return rule;
    }

    public void setRule(Rule rule) {
        this.rule = rule;
    }

    public int getCurrentRetryTimes() {
        return currentRetryTimes;
    }

    public void setCurrentRetryTimes(int currentRetryTimes) {
        this.currentRetryTimes = currentRetryTimes;
    }

    /**
     * 根据过滤器ID获取对应的过滤器配置信息
     * @param filterId
     * @return
     */
    public Rule.FilterConfig getFilterConfig(String filterId){
        return  rule.getFilterConfig(filterId);
    }

    public String getUniqueId(){
        return request.getUniqueId();
    }

    /**
     * 重写父类释放资源方法，用于正在释放资源
     * release() 方法通常减少对象的引用计数。当计数达到零时，资源被释放。
     */
    public void releaseRequest(){
        if(requestReleased.compareAndSet(false,true)){
            ReferenceCountUtil.release(request.getFullHttpRequest());
        }
    }

    /**
     * 获取原始的请求对象
     * @return
     */
    public GatewayRequest getOriginRequest(){
        return  request;
    }
}
