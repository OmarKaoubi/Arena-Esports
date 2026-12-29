package com.esport.coaching.payment;

import com.esport.coaching.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimulatedPaymentServiceTest {

    private final ApplicationContextRunner spring = new ApplicationContextRunner()
            .withUserConfiguration(StripePaymentService.class, SimulatedPaymentService.class);

    @Test
    @DisplayName("simulation demandée et aucune clé Stripe → paiement simulé")
    void simulatedWithoutKey() {
        spring.withPropertyValues("stripe.simulation=true", "stripe.secret-key=").run(c ->
                assertThat(c.getBean(StripePaymentService.class)).isInstanceOf(SimulatedPaymentService.class));
    }

    @Test
    @DisplayName("par défaut, ou dès qu'une clé Stripe existe → vrai Stripe")
    void realStripeOtherwise() {
        spring.run(c -> assertThat(c).doesNotHaveBean(SimulatedPaymentService.class));
        spring.withPropertyValues("stripe.simulation=true", "stripe.secret-key=sk_test_x").run(c ->
                assertThat(c).doesNotHaveBean(SimulatedPaymentService.class));
    }

    @Test
    @DisplayName("carte acceptée, carte refusée")
    void cards() {
        var payment = new SimulatedPaymentService();
        String id = payment.createPaymentIntent(new BigDecimal("30.00"), 1L, "p").getId();
        assertThat(id).startsWith(SimulatedPaymentService.PREFIX);
        assertThat(payment.confirm(id, "pm_card_visa").getStatus()).isEqualTo("succeeded");
        assertThatThrownBy(() -> payment.confirm(id, "pm_card_chargeDeclined")).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("remboursement simulé : aucun appel à Stripe")
    void refund() {
        var payment = new SimulatedPaymentService();
        assertThat(payment.refund("sim_1").getStatus()).isEqualTo("succeeded");
        assertThat(payment.retrieve("sim_1").getStatus()).isNotEqualTo("succeeded");   // pas payé tant que confirm() n'est pas appelé
    }
}
