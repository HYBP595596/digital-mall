package org.example.biyeshejibackend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 上下文启动冒烟测试。
 * <p>
 * 使用 test profile：连接 H2 内存库，不依赖本机 MySQL，
 * 这样换机器或没装数据库时 {@code mvn test} 也能通过。
 */
@SpringBootTest
@ActiveProfiles("test")
class BiyeshejiBackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
