package org.example.biyeshejibackend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 数字商城后端启动类。
 * <p>
 * {@code @MapperScan} 扫描 Mapper 接口，省去在每个 Mapper 上写 {@code @Mapper}。
 */
@SpringBootApplication
@MapperScan("org.example.biyeshejibackend.mapper")
public class BiyeshejiBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(BiyeshejiBackendApplication.class, args);
    }

}
