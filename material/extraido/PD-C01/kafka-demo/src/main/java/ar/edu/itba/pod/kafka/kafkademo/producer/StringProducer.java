package ar.edu.itba.pod.kafka.kafkademo.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class StringProducer {
    private static final Logger logger = LoggerFactory.getLogger(StringProducer.class);
    private final String topic;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    public StringProducer(
            @Value("${kafka.topic.strings}") final String topic,
            final KafkaTemplate<String, String> kafkaTemplate) {
        this.topic = topic;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendMessage(String message) {
        logger.info(String.format("#### -> Producing message -> %s", message));
        this.kafkaTemplate.send(topic, message);
    }
}
