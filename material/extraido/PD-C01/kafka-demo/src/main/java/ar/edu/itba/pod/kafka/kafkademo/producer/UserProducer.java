package ar.edu.itba.pod.kafka.kafkademo.producer;

import ar.edu.itba.pod.kafka.kafkademo.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class UserProducer {
    private static final Logger logger = LoggerFactory.getLogger(UserProducer.class);
    private final String topic;
    private final KafkaTemplate<String, User> kafkaTemplate;

    @Autowired
    public UserProducer(@Value("${kafka.topic.users}") final String topic, final KafkaTemplate<String, User> kafkaTemplate) {
        this.topic = topic;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendMessage(User user) {
        logger.info(String.format("#### -> Producing user -> %s", user));
        this.kafkaTemplate.send(topic, user);
    }
}
