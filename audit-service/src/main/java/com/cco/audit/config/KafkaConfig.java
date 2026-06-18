package com.cco.audit.config;

import com.cco.events.risk.RiskStateTransition;
import com.cco.events.tms.TmsActionExecuted;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.KafkaConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ConsumerFactory<String, RiskStateTransition> riskStateConsumerFactory(
            ObjectProvider<KafkaConnectionDetails> details) {
        return typedConsumerFactory(details, RiskStateTransition.class);
    }

    @Bean
    public ConsumerFactory<String, TmsActionExecuted> actionExecutedConsumerFactory(
            ObjectProvider<KafkaConnectionDetails> details) {
        return typedConsumerFactory(details, TmsActionExecuted.class);
    }

    @Bean
    public ConsumerFactory<String, JsonNode> jsonNodeConsumerFactory(
            ObjectProvider<KafkaConnectionDetails> details) {
        return typedConsumerFactory(details, JsonNode.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, RiskStateTransition> riskStateKafkaListenerContainerFactory(
            ConsumerFactory<String, RiskStateTransition> riskStateConsumerFactory,
            CommonErrorHandler kafkaErrorHandler) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, RiskStateTransition>();
        factory.setConsumerFactory(riskStateConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TmsActionExecuted> actionExecutedKafkaListenerContainerFactory(
            ConsumerFactory<String, TmsActionExecuted> actionExecutedConsumerFactory,
            CommonErrorHandler kafkaErrorHandler) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, TmsActionExecuted>();
        factory.setConsumerFactory(actionExecutedConsumerFactory);
        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, JsonNode> auditJsonKafkaListenerContainerFactory(
            ConsumerFactory<String, JsonNode> jsonNodeConsumerFactory,
            CommonErrorHandler kafkaErrorHandler) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, JsonNode>();
        factory.setConsumerFactory(jsonNodeConsumerFactory);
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
        jsonDeserializer.addTrustedPackages("com.cco.events", "com.cco.agent.domain.model", "java.util", "java.time");
        jsonDeserializer.setUseTypeHeaders(false);
        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                new ErrorHandlingDeserializer<>(jsonDeserializer)
        );
    }

    private String consumerBootstrapServers(ObjectProvider<KafkaConnectionDetails> connectionDetails) {
        KafkaConnectionDetails details = connectionDetails.getIfAvailable();
        if (details == null || details.getConsumer().getBootstrapServers().isEmpty()) {
            return bootstrapServers;
        }
        return String.join(",", details.getConsumer().getBootstrapServers());
    }
}
