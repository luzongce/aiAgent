package lzc.agent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.elasticsearch.ElasticsearchClientAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(exclude = {ElasticsearchClientAutoConfiguration.class})
@EnableScheduling
public class JavaAiAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(JavaAiAgentApplication.class, args);
        System.out.println("========================================");
        System.out.println("   Java AI Agent 启动成功！");
        System.out.println("   访问地址：http://localhost:8080");
        System.out.println("========================================");
    }
}
