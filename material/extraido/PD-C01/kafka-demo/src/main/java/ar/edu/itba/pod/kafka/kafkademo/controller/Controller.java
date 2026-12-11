package ar.edu.itba.pod.kafka.kafkademo.controller;

import ar.edu.itba.pod.kafka.kafkademo.model.User;
import ar.edu.itba.pod.kafka.kafkademo.producer.StringProducer;
import ar.edu.itba.pod.kafka.kafkademo.producer.UserProducer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping(value = "/kafka")
public class Controller {

    private final UserProducer userProducer;
    private final StringProducer stringProducer;

    @Autowired
    public Controller(UserProducer userProducer, StringProducer stringProducer) {
        this.userProducer = userProducer;
        this.stringProducer = stringProducer;
    }

    /**
     * Publishes a User message to Kafka from the request body.
     * @param user The User object from the request body.
     */
    @PostMapping(value = "/publish/user")
    public void sendUserMessage(@RequestBody User user) {
        this.userProducer.sendMessage(user);
    }

    /**
     * Publishes a simple String message to Kafka.
     * @param message the string message to send
     */
    @PostMapping(value = "/publish/string")
    public void sendStringMessage(@RequestParam("message") String message) {
        this.stringProducer.sendMessage(message);
    }
}
