package com.lingfeng.core.filter;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
public @interface FilterAspect {

    /**
     * 过滤器id
     *
     * @return
     */
    String id();

    /**
     * 过滤器名称
     *
     */
    String name() default "";


    /**
     * 过滤器顺序
     */
    int order() default 0;
}
