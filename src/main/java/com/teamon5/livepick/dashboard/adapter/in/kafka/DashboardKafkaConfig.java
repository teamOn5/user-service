package com.teamon5.livepick.dashboard.adapter.in.kafka;

import com.msa.common.core.error.BusinessException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.kafka.autoconfigure.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/** 대시보드 리스너 전용 설정. 다시 하면 되는 실패는 1초 간격으로 3번 더 시도하고, 그래도 실패하면 {topic}.dlq 로 옮긴다. */
@Configuration
public class DashboardKafkaConfig {

    public static final String LISTENER_CONTAINER_FACTORY = "dashboardListenerContainerFactory";
    static final String DLQ_SUFFIX = ".dlq";
    static final long RETRY_INTERVAL_MILLIS = 1_000L;
    static final long MAX_RETRIES = 3L;

    @Bean(LISTENER_CONTAINER_FACTORY)
    public ConcurrentKafkaListenerContainerFactory<Object, Object> dashboardListenerContainerFactory(
            ConcurrentKafkaListenerContainerFactoryConfigurer configurer,
            ConsumerFactory<Object, Object> consumerFactory,
            KafkaTemplate<Object, Object> kafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<Object, Object> factory = new ConcurrentKafkaListenerContainerFactory<>();
        configurer.configure(factory, consumerFactory);
        factory.setCommonErrorHandler(errorHandler(kafkaTemplate));
        return factory;
    }

    // 형식이 잘못된 이벤트(BusinessException)는 다시 해도 같으므로 재시도 없이 DLQ 로 보낸다.
    static DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, exception) -> new TopicPartition(record.topic() + DLQ_SUFFIX, -1));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer,
                new FixedBackOff(RETRY_INTERVAL_MILLIS, MAX_RETRIES));
        handler.addNotRetryableExceptions(BusinessException.class);
        return handler;
    }
}
