package ar.edu.itba.pod.kafka.kafkademo.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class StringConsumer {
    private final Logger logger = LoggerFactory.getLogger(StringConsumer.class);

    @KafkaListener(
            topics = "${kafka.topic.strings}",
            groupId = "${kafka.group.simple}",
            containerFactory = "stringKafkaListenerContainerFactory"
    )
    public void consume(String message) throws IOException {
        logger.info(String.format("#### -> Consumed string -> %s", message));
    }
}
