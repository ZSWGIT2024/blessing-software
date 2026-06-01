package com.itheima;


import com.itheima.config.JwtProperties;
import com.itheima.config.MediaProperties;
import com.itheima.config.OssProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;



@Slf4j
@SpringBootApplication
@EnableConfigurationProperties({
        MediaProperties.class,
        OssProperties.class,
        JwtProperties.class
})
public class BlessingSoftwareApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(BlessingSoftwareApplication.class, args);
        Environment env = context.getEnvironment();
        String[] activeProfiles = env.getActiveProfiles();
        log.info("BlessingSoftwareApplication 启动成功，Profile: {}", (Object) activeProfiles);
    }
}
