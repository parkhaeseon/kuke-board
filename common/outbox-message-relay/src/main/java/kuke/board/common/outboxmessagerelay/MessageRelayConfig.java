package kuke.board.common.outboxmessagerelay;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

@EnableAsync // 트랙잭션이 끝나면 카프카에 대한 이벤트 전송을 비동기 처리하기 위함
@Configuration
@ComponentScan("kuke.board.common.outboxmessagerelay") // 모듈 안에 class들을 작성할건데 작성되는 class들이 bean으로 등록되어야함
@EnableScheduling // 전송되지 않은 이벤트들을 주기적으로 폴링해서 카프카로 전송
public class MessageRelayConfig {
    @Value("${spring.kafka.bootstrap-servers}")
    private String bootStrapServers;

    @Bean
    public KafkaTemplate<String, String> messageRelayKafkaTemplate() {
        // 템플릿을 통해서 kafka로 프로듀서 애플리케이션들이 이벤트를 전송할 수 있음.

        // kafka에 대한 프로듀서 설정
        Map<String, Object> configProps = new HashMap<>();
        configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootStrapServers);
        /**
         * hot-article service의 yml 파일에 역직렬화를 String으로 하도록 설정했는데
         * 여기도 동일하게 String으로 설정
         */
        configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

        configProps.put(ProducerConfig.ACKS_CONFIG, "all"); // 이벤트 유실 방지

        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(configProps));
    }

    @Bean
    public Executor messageRelayPublishEventExecutor() {
        // 트랜잭션이 끝날떄마다 이벤트전송을 비동기로 전송하기 위해서 처리하는 쓰레드풀
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(20);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("mr-pub-event");
        return executor;
    }

    @Bean
    public Executor messageRelayPublicPendingEventExecutor() {
        // 이벤트 전송이 아직 되지 않은 것들 그게 10초 이후에 이벤트들을 주기적으로 보내기 위한 쓰레드풀.
        // 여기에서는 싱글쓰레드로만 미전송된 이벤트들을 전송
        return Executors.newSingleThreadScheduledExecutor();
    }
}
