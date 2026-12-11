# Kafka Demo Project

This project is an educational demonstration of Apache Kafka using Spring Boot and Spring Kafka. It's designed to showcase various fundamental and advanced Kafka concepts in a simple, runnable application.

## Concepts Demonstrated

-   **Producer/Consumer Pattern**: Basic message production and consumption.
-   **Multiple Data Types**: Sending `String` messages and complex objects (`User`) serialized as JSON.
-   **Advanced Consumer Configuration**: Using `KafkaListenerContainerFactory` to handle different data types.
-   **Consumer Groups**: Demonstrating both "competing consumers" and "fan-out/broadcast" patterns.
-   **Message Filtering**: Using a `RecordFilterStrategy` to selectively process messages.
-   **Explicit Topic Creation**: Topics are defined in `docker-compose.yml`, and auto-creation is disabled, following best practices.
-   **Web UI (Kafdrop)**: A web interface to visualize topics, messages, and consumer groups.
-   **REST Controller**: A simple API to trigger the producers.
-   **Interactive Testing**: A `test.http` file to easily send requests.

## Architecture Diagram

```mermaid
graph TD
    subgraph "External Tools"
        U[User via Browser]
        T[User via test.http]
    end

    subgraph "Application Layer"
        C[Controller]
        P_Str(StringProducer)
        P_User(UserProducer)
    end

    subgraph "Kafka Cluster (Docker)"
        K_UI(Kafdrop UI <br> localhost:19000)
        B[Broker]
        T_Str[Topic: messages.string]
        T_User[Topic: users]
    end

    subgraph "Consumers"
        CS(StringConsumer <br> groupId: 'group_id')
        CU(UserConsumer <br> groupId: 'group_id')
        CF(FilteredUserConsumer <br> groupId: 'group_id_filtered' <br> <b>Filter: age > 30</b>)
    end

    T -- "/kafka/..." --> C
    C --> P_Str
    C --> P_User

    P_Str -- "StringSerializer" --> B
    P_User -- "JsonSerializer<User>" --> B

    B --> T_Str
    B --> T_User

    T_Str -- "StringDeserializer" --> CS
    T_User -- "JsonDeserializer<User>" --> CU
    T_User -- "JsonDeserializer<User>" --> CF

    U --> K_UI
    K_UI -- "Views" --> B
```

## How to Run the Project

### Prerequisites

-   Java 17+
-   Maven 3.6+
-   Docker and Docker Compose

### Steps

1.  **Start Kafka Environment**:
    The `docker-compose.yml` file includes Kafka, Zookeeper, and the Kafdrop UI.
    ```bash
    docker-compose up -d
    ```

2.  **Run the Spring Boot Application**:
    Use your IDE to run `KafkaDemoApplication.java` or run via Maven:
    ```bash
    mvn spring-boot:run
    ```

3.  **Explore and Send Messages**:
    -   **Visualize Kafka**: Open your browser and navigate to **http://localhost:19000** to see the Kafdrop UI. You can watch topics and consumer groups here.
    -   **Send Messages**: Open the `test/http/test.http` file in a compatible IDE (like IntelliJ or VS Code). Use the "run" icons to send messages and observe the results both in the application logs and in the Kafdrop UI.

