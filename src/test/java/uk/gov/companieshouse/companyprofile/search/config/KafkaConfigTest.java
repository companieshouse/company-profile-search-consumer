package uk.gov.companieshouse.companyprofile.search.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import consumer.deserialization.AvroDeserializer;
import consumer.serialization.AvroSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.stream.ResourceChangedData;

@ExtendWith(MockitoExtension.class)
class KafkaConfigTest {

    @Mock
    private AvroDeserializer<ResourceChangedData> deserializer;

    @Mock
    private AvroSerializer serializer;

    @Mock
    private KafkaProperties properties;

    @Mock
    private Logger logger;

    @Mock
    ProducerFactory<String, Object> producerFactory;

    KafkaConfig kafkaConfigWithoutAuth;
    KafkaConfig kafkaConfigWithAuth;

    @BeforeEach
    void setUp() {
        kafkaConfigWithoutAuth = new KafkaConfig(deserializer, serializer, properties, logger, false);
        kafkaConfigWithAuth = new KafkaConfig(deserializer, serializer, properties, logger, true);
    }

    @Test
    void givenAuthNotEnabled_whenGetKafkaConsumerFactory_thenIsNotNull() {
        ConsumerFactory<String, ResourceChangedData> result = kafkaConfigWithoutAuth.consumerFactory();

        assertNotNull(result);
        assertNotNull(result.getConfigurationProperties());

        assertEquals(8, result.getConfigurationProperties().size());
        verify(logger, times(1)).info("consumerFactory() method called.");

        // Make sure that the authentication properties are not set when authentication is disabled
        verify(logger, times(0)).info("Kafka authentication enabled, adding producer properties for Kafka v4.x authentication!");
    }

    @Test
    void givenAuthEnabled_whenGetKafkaConsumerFactory_thenIsNotNull() {
        KafkaProperties.Ssl ssl = mock(KafkaProperties.Ssl.class);
        when(ssl.getKeyStoreKey()).thenReturn("test-keystore-key");
        when(ssl.getKeyStorePassword()).thenReturn("test-keystore-password");
        when(ssl.getKeyStoreType()).thenReturn("test-keystore-type");
        when(properties.getSsl()).thenReturn(ssl);

        KafkaProperties.Security security = mock(KafkaProperties.Security.class);
        when(properties.getSecurity()).thenReturn(security);

        KafkaProperties.Consumer consumer = mock(KafkaProperties.Consumer.class);
        when(consumer.getSsl()).thenReturn(ssl);
        when(consumer.getSecurity()).thenReturn(security);
        when(properties.getConsumer()).thenReturn(consumer);

        when(security.getProtocol()).thenReturn("SASL_PLAINTEXT");

        ConsumerFactory<String, ResourceChangedData> result = kafkaConfigWithAuth.consumerFactory();

        assertNotNull(result);
        assertNotNull(result.getConfigurationProperties());

        assertEquals(17, result.getConfigurationProperties().size());
        verify(logger, times(1)).info("consumerFactory() method called.");

        // Make sure that the authentication properties are not set when authentication is disabled
        verify(logger, times(1)).info("Kafka authentication enabled, adding consumer properties for Kafka v4.x authentication!");
    }

    @Test
    void givenAuthNotEnabled_whenGetKafkaProducerFactory_thenIsNotNull() {
        ProducerFactory<String, Object> result = kafkaConfigWithoutAuth.producerFactory();

        assertNotNull(result);
        assertNotNull(result.getConfigurationProperties());

        assertEquals(4, result.getConfigurationProperties().size());
        verify(logger, times(1)).info("producerFactory() method called.");

        // Make sure that the authentication properties are not set when authentication is disabled
        verify(logger, times(0)).info("Kafka authentication enabled, adding producer properties for Kafka v4.x authentication!");
    }

    @Test
    void givenAuthEnabled_whenGetKafkaProducerFactory_thenIsNotNull() {
        KafkaProperties.Ssl ssl = mock(KafkaProperties.Ssl.class);
        when(ssl.getKeyStoreKey()).thenReturn("test-keystore-key");
        when(ssl.getKeyStorePassword()).thenReturn("test-keystore-password");
        when(ssl.getKeyStoreType()).thenReturn("test-keystore-type");
        when(properties.getSsl()).thenReturn(ssl);

        KafkaProperties.Security security = mock(KafkaProperties.Security.class);
        when(properties.getSecurity()).thenReturn(security);

        KafkaProperties.Producer producer = mock(KafkaProperties.Producer.class);
        when(producer.getSsl()).thenReturn(ssl);
        when(producer.getSecurity()).thenReturn(security);
        when(properties.getProducer()).thenReturn(producer);

        when(security.getProtocol()).thenReturn("SASL_PLAINTEXT");

        ProducerFactory<String, Object> result = kafkaConfigWithAuth.producerFactory();

        assertNotNull(result);
        assertNotNull(result.getConfigurationProperties());

        assertEquals(9, result.getConfigurationProperties().size());
        verify(logger, times(1)).info("producerFactory() method called.");

        // Make sure that the authentication properties are not set when authentication is disabled
        verify(logger, times(1)).info("Kafka authentication enabled, adding producer properties for Kafka v4.x authentication!");
    }


    @Test
    void givenAuthNotEnabled_whenGetKafkaTemplate_thenIsNotNull() {
        KafkaTemplate<String, Object> result = kafkaConfigWithoutAuth.kafkaTemplate(producerFactory);

        assertNotNull(result);
        verify(logger, times(1)).info("kafkaTemplate() method called.");
    }

    @Test
    void givenAuthNotEnabled_whenGetListenerContainerFactory_thenIsNotNull() {
        ConcurrentKafkaListenerContainerFactory<String, ResourceChangedData> result = kafkaConfigWithoutAuth.listenerContainerFactory();

        assertNotNull(result);
        verify(logger, times(1)).info("listenerContainerFactory() method called.");
    }
}
