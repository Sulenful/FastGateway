package com.ling.common;

import java.lang.reflect.Method;
import java.util.Properties;

/**
 * @author Lingfeng Su
 * @date 2026/1/8
 * @description
 */
public class PropertiesUtils {
    /**
     * 将Properties文件内容注入到对象
     *
     * @param p 配置文件
     * @param object 目标对象
     * @param prefix 前缀
     */
    public static void properties2Object(final Properties p, final Object object, String prefix) {
        Method[] methods = object.getClass().getMethods();
        for (Method method : methods) {
            String mn = method.getName();
            if (mn.startsWith("set")) {
                try {
                    // set
                    String tmp = mn.substring(4);
                    //
                    String first = mn.substring(3, 4);

                    String key = prefix + first.toLowerCase() + tmp;
                    String property = p.getProperty(key);
                    // 通过反射注入值
                    if (property != null) {
                        Class<?>[] pt = method.getParameterTypes();
                        if (pt != null && pt.length > 0) {
                            String cn = pt[0].getSimpleName();
                            Object arg;
                            // 配置文件的数据类型： int long double boolean float String
                            if (cn.equals("int") || cn.equals("Integer")) {
                                arg = Integer.parseInt(property);
                            } else if (cn.equals("long") || cn.equals("Long")) {
                                arg = Long.parseLong(property);
                            } else if (cn.equals("double") || cn.equals("Double")) {
                                arg = Double.parseDouble(property);
                            } else if (cn.equals("boolean") || cn.equals("Boolean")) {
                                arg = Boolean.parseBoolean(property);
                            } else if (cn.equals("float") || cn.equals("Float")) {
                                arg = Float.parseFloat(property);
                            } else if (cn.equals("String")) {
                                arg = property;
                            } else {
                                continue;
                            }
                            method.invoke(object, arg);
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static void properties2Object(final Properties p, final Object object) {
        properties2Object(p, object, "");
    }
}
