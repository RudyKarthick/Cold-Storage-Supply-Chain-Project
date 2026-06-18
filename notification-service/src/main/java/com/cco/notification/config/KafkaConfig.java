package com.cco.notification.config;

import com.cco.events.device.DeviceAlert;
import com.cco.events.risk.RiskStateTransition;
import com.cco.notification.messaging.in.TmsActionExecuted;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.KafkaConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<String, Object> producerFactory(ObjectProvider<KafkaConnectionDetails> details) {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, producerBootstrapServers(details));
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        return new DefaultKafkaProducerFactory<>(props);
    }

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public ConsumerFactory<String, RiskStateTransition> riskStateTransitionConsumerFactory(
            ObjectProvider<KafkaConnectionDetails> details) {
        return typedConsumerFactory(details, RiskStateTransition.class);
    }

    @Bean
    public ConsumerFactory<String, DeviceAlert> deviceAlertConsumerFactory(
            ObjectProvider<KafkaConnectionDetails> details) {
        return typedConsumerFactory(details, DeviceAlert.class);
    }

    @Bean
    public ConsumerFactory<String, TmsActionExecuted> tmsActionConsumerFactory(
            ObjectProvider<KafkaConnectionDetails> details) {
        return typedConsumerFactory(details, TmsActionExecuted.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, RiskStateTransition> riskStateKafkaListenerContainerFactory(
            ConsumerFactory<String, RiskStateTransition> riskStateTransitionConsumerFactory,
            CommonErrorHandler kafkaErrorHandler) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, RiskStateTransition>();
        factory.setConsumerFactory(riskStateTransitionConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, DeviceAlert> deviceAlertKafkaListenerContainerFactory(
            ConsumerFactory<String, DeviceAlert> deviceAlertConsumerFactory,
            CommonErrorHandler kafkaErrorHandler) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, DeviceAlert>();
        factory.setConsumerFactory(deviceAlertConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TmsActionExecuted> tmsActionKafkaListenerContainerFactory(
            ConsumerFactory<String, TmsActionExecuted> tmsActionConsumerFactory,
            CommonErrorHandler kafkaErrorHandler) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, TmsActionExecuted>();
        factory.setConsumerFactory(tmsActionConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public CommonErrorHandler kafkaErrorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(250L, 1L));
    }

    private <T> ConsumerFactory<String, T> typedConsumerFactory(ObjectProvider<KafkaConnectionDetails> details,
                                                               Class<T> targetType) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, consumerBootstrapServers(details));
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        JsonDeserializer<T> jsonDeserializer = new JsonDeserializer<>(targetType);
        jsonDeserializer.addTrustedPackages("com.cco.events", "com.cco.notification.messaging.in", "java.util", "java.time");
        jsonDeserializer.setUseTypeHeaders(false);
        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                new ErrorHandlingDeserializer<>(jsonDeserializer)
        );
    }

    private String producerBootstrapServers(ObjectProvider<KafkaConnectionDetails> connectionDetails) {
        KafkaConnectionDetails details = connectionDetails.getIfAvailable();
        if (details == null || details.getProducer().getBootstrapServers().isEmpty()) {
            return bootstrapServers;
        }
        return String.join(",", details.getProducer().getBootstrapServers());
    }

    private String consumerBootstrapServers(ObjectProvider<KafkaConnectionDetails> connectionDetails) {
        KafkaConnectionDetails details = connectionDetails.getIfAvailable();
        if (details == null || details.getConsumer().getBootstrapServers().isEmpty()) {
            return bootstrapServers;
        }
        return String.join(",", details.getConsumer().getBootstrapServers());
    }
}
