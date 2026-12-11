package ar.edu.itba.pod.kafka.kafkademo.consumer;

import ar.edu.itba.pod.kafka.kafkademo.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class FilteredUserConsumer {
    private final Logger logger = LoggerFactory.getLogger(FilteredUserConsumer.class);

    /**
     * This consumer uses a filter to only process messages where the user's age is greater than 30.
     * It uses a different groupId to demonstrate the fan-out/broadcast pattern.
     * The filter logic is applied via its specific container factory.
     */
    @KafkaListener(
            topics = "${kafka.topic.users}",
            groupId = "${kafka.group.filtered}",
            containerFactory = "filteredUserKafkaListenerContainerFactory" // Use the factory WITH the filter
    )
    public void consume(User user) {
        logger.info(String.format("#### -> [Filtered] Consumed user -> %s", user));
    }
}
