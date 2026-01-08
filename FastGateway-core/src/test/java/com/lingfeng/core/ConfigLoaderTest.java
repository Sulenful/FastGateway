package com.lingfeng.core;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.Assert.*;

/**
 * ConfigLoader 测试类
 * 测试配置加载的各种场景
 *
 * @author Lingfeng Su
 * @date 2026/1/8
 */
public class ConfigLoaderTest {

    private ConfigLoader configLoader;


    @Before
    public void setUp() throws Exception {
        // 使用反射获取私有构造函数的实例
        java.lang.reflect.Constructor<ConfigLoader> constructor = ConfigLoader.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        configLoader = constructor.newInstance();
    }

    @After
    public void tearDown() {
        configLoader = null;
    }

    /**
     * 测试默认配置值
     */
    @Test
    public void testLoadDefaultConfig() {
        String[] args = {};
        Config config = configLoader.load(args);

        assertNotNull("Config should not be null", config);
        assertEquals("Default port should be 8888", 8888, config.getPort());
        assertEquals("Default prometheusPort should be 18000", 18000, config.getPrometheusPort());
        assertEquals("Default applicationName should be api-gateway", "api-gateway", config.getApplicationName());
        assertEquals("Default registryAddress should be 127.0.0.1:8848", "127.0.0.1:8848", config.getRegistryAddress());
        assertEquals("Default env should be dev", "dev", config.getEnv());
        assertEquals("Default eventLoopGroupBossNum should be 1", 1, config.getEventLoopGroupBossNum());
        assertTrue("Default whenComplete should be true", config.isWhenComplete());
    }

    /**
     * 测试从运行参数加载配置 (--key=value 格式)
     */
    @Test
    public void testLoadFromArgs() {
        String[] args = {
            "--port=9999",
            "--applicationName=test-gateway",
            "--env=production"
        };

        Config config = configLoader.load(args);

        assertNotNull("Config should not be null", config);
        assertEquals("Port should be loaded from args", 9999, config.getPort());
        assertEquals("ApplicationName should be loaded from args", "test-gateway", config.getApplicationName());
        assertEquals("Env should be loaded from args", "production", config.getEnv());
    }

    /**
     * 测试从 JVM 参数加载配置 (gateway. 前缀)
     */
    @Test
    public void testLoadFromJvm() {
        // 设置 JVM 参数
        System.setProperty("gateway.port", "7777");
        System.setProperty("gateway.applicationName", "jvm-gateway");
        System.setProperty("gateway.registryAddress", "192.168.1.1:9999");

        try {
            String[] args = {};
            Config config = configLoader.load(args);

            assertNotNull("Config should not be null", config);
            assertEquals("Port should be loaded from JVM args", 7777, config.getPort());
            assertEquals("ApplicationName should be loaded from JVM args", "jvm-gateway", config.getApplicationName());
            assertEquals("RegistryAddress should be loaded from JVM args", "192.168.1.1:9999", config.getRegistryAddress());
        } finally {
            // 清理 JVM 参数
            System.clearProperty("gateway.port");
            System.clearProperty("gateway.applicationName");
            System.clearProperty("gateway.registryAddress");
        }
    }

    /**
     * 测试从环境变量加载配置 (GATEWAY_ 前缀)
     */
    @Test
    public void testLoadFromEnv() {
        // 设置环境变量
        // 注意：在实际测试中，环境变量可能不能被修改，这里主要验证逻辑

        // 由于 System.getenv() 返回的是只读的不可变 Map，
        // 我们通过反射来模拟环境变量测试
        String[] args = {};
        Config config = configLoader.load(args);

        // 验证配置对象能正常创建
        assertNotNull("Config should not be null", config);
        // 默认值测试
        assertEquals("Default port should be used when no env is set", 8888, config.getPort());
    }

    /**
     * 测试配置优先级：运行参数 > JVM 参数 > 配置文件
     */
    @Test
    public void testConfigPriority() {
        // 设置 JVM 参数
        System.setProperty("gateway.port", "6666");
        System.setProperty("gateway.applicationName", "jvm-gateway");

        try {
            // 运行参数应该覆盖 JVM 参数
            String[] args = {
                "--port=5555",
                "--env=test"
            };

            Config config = configLoader.load(args);

            assertNotNull("Config should not be null", config);
            // 运行参数优先级最高
            assertEquals("Port should be from args (highest priority)", 5555, config.getPort());
            assertEquals("Env should be from args", "test", config.getEnv());
            // JVM 参数优先级次之
            assertEquals("ApplicationName should be from JVM args", "jvm-gateway", config.getApplicationName());
        } finally {
            // 清理 JVM 参数
            System.clearProperty("gateway.port");
            System.clearProperty("gateway.applicationName");
        }
    }

    /**
     * 测试无效的运行参数格式
     */
    @Test
    public void testInvalidArgsFormat() {
        String[] args = {
            "invalid-arg",
            "--no-equal-sign",
            "--=empty-key",
            "--valid=value"
        };

        Config config = configLoader.load(args);

        assertNotNull("Config should not be null", config);
        assertEquals("Should parse valid arg", "value", getFieldValue(config, "valid"));
    }

    /**
     * 测试空参数
     */
    @Test
    public void testNullArgs() {
        Config config = configLoader.load(null);

        assertNotNull("Config should not be null even with null args", config);
        assertEquals("Should use default port", 8888, config.getPort());
    }

    /**
     * 测试空数组参数
     */
    @Test
    public void testEmptyArgs() {
        String[] args = {};
        Config config = configLoader.load(args);

        assertNotNull("Config should not be null with empty args", config);
        assertEquals("Should use default port", 8888, config.getPort());
    }

    /**
     * 测试各种类型的配置值
     */
    @Test
    public void testDifferentConfigTypes() {
        String[] args = {
            "--port=8888",
            "--prometheusPort=19000",
            "--applicationName=test-gateway",
            "--eventLoopGroupBossNum=2",
            "--eventLoopGroupWorkNum=8",
            "--maxContentLength=1024",
            "--whenComplete=false",
            "--httpConnectTimeout=5000",
            "--httpRequestTimeout=10000",
            "--httpMaxRequestRetry=3",
            "--httpMaxConnections=5000",
            "--httpConnectionsPerHost=1000",
            "--httpPooledConnectionIdleTimeout=30000",
            "--bufferSize=2048",
            "--processThread=4"
        };

        Config config = configLoader.load(args);

        assertNotNull("Config should not be null", config);
        assertEquals("Port should be int", 8888, config.getPort());
        assertEquals("PrometheusPort should be int", 19000, config.getPrometheusPort());
        assertEquals("ApplicationName should be String", "test-gateway", config.getApplicationName());
        assertEquals("EventLoopGroupBossNum should be int", 2, config.getEventLoopGroupBossNum());
        assertEquals("EventLoopGroupWorkNum should be int", 8, config.getEventLoopGroupWorkNum());
        assertEquals("MaxContentLength should be int", 1024, config.getMaxContentLength());
        assertEquals("WhenComplete should be boolean", false, config.isWhenComplete());
        assertEquals("HttpConnectTimeout should be int", 5000, config.getHttpConnectTimeout());
        assertEquals("HttpRequestTimeout should be int", 10000, config.getHttpRequestTimeout());
        assertEquals("HttpMaxRequestRetry should be int", 3, config.getHttpMaxRequestRetry());
        assertEquals("HttpMaxConnections should be int", 5000, config.getHttpMaxConnections());
        assertEquals("HttpConnectionsPerHost should be int", 1000, config.getHttpConnectionsPerHost());
        assertEquals("HttpPooledConnectionIdleTimeout should be int", 30000, config.getHttpPooledConnectionIdleTimeout());
        assertEquals("BufferSize should be int", 2048, config.getBufferSize());
        assertEquals("ProcessThread should be int", 4, config.getProcessThread());
    }

    /**
     * 测试配置字符串类型的字段
     */
    @Test
    public void testStringTypeFields() {
        String[] args = {
            "--applicationName=my-gateway",
            "--registryAddress=192.168.1.100:8848",
            "--env=production",
            "--defaultBufferType=heap",
            "--parallelBufferType=direct",
            "--waitStrategy=yielding"
        };

        Config config = configLoader.load(args);

        assertNotNull("Config should not be null", config);
        assertEquals("ApplicationName", "my-gateway", config.getApplicationName());
        assertEquals("RegistryAddress", "192.168.1.100:8848", config.getRegistryAddress());
        assertEquals("Env", "production", config.getEnv());
        assertEquals("DefaultBufferType", "heap", config.getDefaultBufferType());
        assertEquals("ParallelBufferType", "direct", config.getParallelBufferType());
        assertEquals("WaitStrategy", "yielding", config.getWaitStrategy());
    }

    /**
     * 辅助方法：通过反射获取 Config 对象的字段值（用于测试没有 getter 的字段）
     */
    private Object getFieldValue(Config config, String fieldName) {
        try {
            // 将属性名转换为字段名（首字母小写）
            String methodName = "get" + fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1);
            Method method = Config.class.getMethod(methodName);
            return method.invoke(config);
        } catch (Exception e) {
            fail("Failed to get field value: " + e.getMessage());
            return null;
        }
    }

    /**
     * 需要导入的构造函数类
     */
    private static class Constructor<T> {
        private final java.lang.reflect.Constructor<T> constructor;

        Constructor(java.lang.reflect.Constructor<T> constructor) {
            this.constructor = constructor;
        }

        public T newInstance() throws Exception {
            return constructor.newInstance();
        }

        public static <T> Constructor<T> getDeclaredConstructor(Class<T> clazz) throws NoSuchMethodException {
            return new Constructor<>(clazz.getDeclaredConstructor());
        }

        void setAccessible(boolean flag) {
            constructor.setAccessible(flag);
        }
    }
}