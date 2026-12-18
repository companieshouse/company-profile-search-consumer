package uk.gov.companieshouse.companyprofile.search.config;

import consumer.deserialization.AvroDeserializer;
import consumer.exception.TopicErrorInterceptor;
import consumer.serialization.AvroSerializer;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.kafka.autoconfigure.KafkaConfigBuilder;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.stream.ResourceChangedData;

@Configuration
@EnableKafka
@Profile("!test")
public class KafkaConfig {

    private final AvroSerializer serializer;
    private final AvroDeserializer<ResourceChangedData> deserializer;
    private final KafkaProperties properties;
    private final Logger logger;

    private final boolean isKafkaAuthenticationEnabled;

    /**
     * Constructor.
     */
    @Autowired
    public KafkaConfig(final AvroDeserializer<ResourceChangedData> deserializer,
            final AvroSerializer serializer,
            final KafkaProperties properties,
            final Logger logger,
            @Value("${spring.application.kafka-authentication-enabled}") final boolean isKafkaAuthenticationEnabled) {
        this.serializer = serializer;
        this.deserializer = deserializer;
        this.properties = properties;
        this.logger = logger;
        this.isKafkaAuthenticationEnabled = isKafkaAuthenticationEnabled;
    }

    /**
     * Kafka Consumer Factory.
     */
    @Bean
    public ConsumerFactory<@NonNull String, ResourceChangedData> consumerFactory() {
        logger.info("consumerFactory() method called.");

        Map<String, Object> configuration = consumerConfigs();

        return new DefaultKafkaConsumerFactory<>(configuration, new StringDeserializer(),
                new ErrorHandlingDeserializer<>(deserializer));
    }

    /**
     * Kafka Producer Factory.
     */
    @Bean
    public ProducerFactory<@NonNull String, Object> producerFactory() {
        logger.info("producerFactory() method called.");

        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, properties.getBootstrapServers());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, AvroSerializer.class);
        props.put(ProducerConfig.INTERCEPTOR_CLASSES_CONFIG, TopicErrorInterceptor.class.getName());

        // Add the kafka producer properties for the Kafka v4.x authentication and encryption configuration
        if (isKafkaAuthenticationEnabled) {
            logger.info("Kafka authentication enabled, adding producer properties for Kafka v4.x authentication!");

            props.putAll(KafkaConfigBuilder.of(properties).producer().build());
        }


        return new DefaultKafkaProducerFactory<>(props, new StringSerializer(), serializer);
    }

    @Bean
    public KafkaTemplate<@NonNull String, @NonNull Object> kafkaTemplate(final ProducerFactory<String, Object> producerFactory) {
        logger.info("kafkaTemplate() method called.");

        return new KafkaTemplate<>(producerFactory);
    }

    /**
     * Kafka Listener Container Factory.
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<@NonNull String, @NonNull ResourceChangedData> listenerContainerFactory() {
        logger.info("listenerContainerFactory() method called.");

        var factory = new ConcurrentKafkaListenerContainerFactory<@NonNull String, @NonNull ResourceChangedData>();
        factory.setConsumerFactory(consumerFactory());
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);

        return factory;
    }

    private Map<String, Object> consumerConfigs() {
        logger.info("consumerConfigs() method called.");

        Map<String, Object> props = new HashMap<>();

        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, properties.getBootstrapServers());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS, StringDeserializer.class);
        props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, AvroDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        props.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");

        // Add the kafka consumer properties for the Kafka v4.x authentication and encryption configuration
        if (isKafkaAuthenticationEnabled) {
            logger.info("Kafka authentication enabled, adding consumer properties for Kafka v4.x authentication!");

            props.putAll(KafkaConfigBuilder.of(properties).consumer().build());
        }

        return props;
    }
}