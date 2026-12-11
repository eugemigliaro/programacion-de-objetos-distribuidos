package ar.edu.itba.pod.kafka.kafkademo.consumer;

import ar.edu.itba.pod.kafka.kafkademo.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class UserConsumer {
    private final Logger logger = LoggerFactory.getLogger(UserConsumer.class);

    @KafkaListener(
            topics = "${kafka.topic.users}",
            groupId = "${kafka.group.simple}",
            containerFactory = "userKafkaListenerContainerFactory"
    )
    public void consume(User user) throws IOException {
        logger.info(String.format("#### -> Consumed user -> %s", user));
    }
}
