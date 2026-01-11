package com.lingfeng.core.helper;

import com.alibaba.nacos.shaded.io.grpc.netty.shaded.io.netty.handler.codec.http.HttpHeaderNames;
import com.ling.common.constant.BasicConst;
import com.ling.common.constant.GatewayConst;
import com.lingfeng.core.context.GatewayContext;
import com.lingfeng.core.request.GatewayRequest;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.*;
import org.apache.commons.lang3.StringUtils;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;

/**
 * @author Lingfeng Su
 * @date 2026/1/10
 * @description
 */
public class RequestHelper {
    public static GatewayContext doContext(FullHttpRequest request, ChannelHandlerContext ctx) {
        // 构造请求对象GatewayRequest
        GatewayRequest gatewayRequest = doRequest(request, ctx);

        // 根据uniqueId获取服务定义

        // todo	根据请求对象获取服务定义对应的方法调用，然后获取对应的规则


        // 获取规则
        return null;

    }

    /**
     * 构造网关请求
     *
     * @param request
     * @param ctx
     * @return
     */
    private static GatewayRequest doRequest(FullHttpRequest request, ChannelHandlerContext ctx) {
        HttpHeaders headers = request.headers();
        String uniqueId = headers.get(GatewayConst.UNIQUE_ID);
        HttpMethod method = request.getMethod();
        String host = headers.get(HttpHeaderNames.HOST);
        String uri = request.getUri();
        // 获取客户端ip
        String clientIp = getClientIp(ctx, request);
//        String contentType = HttpUtil

        return null;
    }

    /**
     * 获取客户端ip
     *
     * @param ctx
     * @param request
     * @return
     */
    private static String getClientIp(ChannelHandlerContext ctx, FullHttpRequest request) {
        String xForwardedValue = request.headers().get(BasicConst.HTTP_FORWARD_SEPARATOR);

        String clientIp = null;
        if (StringUtils.isNotEmpty(xForwardedValue)) {
            List<String> values = Arrays.asList(xForwardedValue.split(","));
            if (values.size() >= 1 && StringUtils.isNotBlank(values.get(0))) {
                clientIp = values.get(0);
            }
        }
        if (clientIp == null) {
            InetSocketAddress inetSocketAddress = (InetSocketAddress) ctx.channel().remoteAddress();
            clientIp = inetSocketAddress.getAddress().getHostAddress();
        }
        return clientIp;
    }
}
