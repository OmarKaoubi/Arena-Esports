package com.esport.coaching;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Test d'INTÉGRATION généré par Spring Initializr : il démarre toute l'application.
 * Désactivé car il a besoin de l'infrastructure (Config Server, Eureka, Keycloak, RabbitMQ).
 * Nos tests UNITAIRES (BookingTest, FeedbackServiceTest) tournent, eux, sans rien démarrer.
 */
@Disabled("Nécessite Config Server, Eureka, Keycloak et RabbitMQ démarrés")
@SpringBootTest
class CoachingServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}