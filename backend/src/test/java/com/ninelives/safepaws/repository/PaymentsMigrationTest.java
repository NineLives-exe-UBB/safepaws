package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks the reward and boost columns, the demo cards, the tag orders and the payments from V10,
 * against a real PostgreSQL.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PaymentsMigrationTest {

    private static final String INSERT_ORDER = """
            INSERT INTO tag_order (user_id, pet_name, shape, color, quantity, full_name, email, phone, address, city,
                county, postal_code, payment_method, unit_price, subtotal, shipping, cod_fee, total)
            VALUES (?, ?, ?, ?, ?, 'Ana Pop', NULL, ?, 'Str. Florilor 1', 'Cluj-Napoca', 'Cluj', ?, ?, ?, ?, 15, ?, ?)
            """;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long ana;
    private long mitzi;

    @BeforeEach
    void findDemoRows() {
        ana = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = 'ana@safepaws.dev'", Long.class);
        mitzi = jdbcTemplate.queryForObject("SELECT id FROM announcement WHERE contact_phone = '0700000001'", Long.class);
    }

    private long count(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Long.class, args);
    }

    // A valid order: Heart, Gold, 2 tags, cash on delivery (42 × 2 + 15 + 5 = 104)
    private long insertOrder() {
        return insertOrder("Mira", "HEART", "GOLD", 2, "0712345678", "400000", "CASH_ON_DELIVERY", 42, 84, 5, 104);
    }

    private long insertOrder(String petName, String shape, String color, int quantity, String phone, String postalCode,
                             String paymentMethod, int unitPrice, int subtotal, int codFee, int total) {
        jdbcTemplate.update(INSERT_ORDER, ana, petName, shape, color, quantity, phone, postalCode, paymentMethod,
                unitPrice, subtotal, codFee, total);
        return jdbcTemplate.queryForObject("SELECT max(id) FROM tag_order", Long.class);
    }

    private void insertPayment(Long announcementId, Long tagOrderId, String amount, String cardLast4) {
        jdbcTemplate.update("""
                INSERT INTO payment (user_id, announcement_id, tag_order_id, amount, card_last4)
                VALUES (?, ?, ?, ?, ?)
                """, ana, announcementId, tagOrderId, new BigDecimal(amount), cardLast4);
    }

    @Test
    void everyLostPetHasARewardAndFoundOnesHaveNone() {
        assertThat(count("SELECT count(*) FROM announcement WHERE type = 'LOST' AND reward IS NULL")).isZero();
        assertThat(count("SELECT count(*) FROM announcement WHERE type = 'FOUND' AND reward IS NOT NULL")).isZero();
        assertThat(count("SELECT count(DISTINCT reward) FROM announcement")).isGreaterThanOrEqualTo(5);
        assertThat(count("SELECT count(*) FROM announcement WHERE reward <> trunc(reward) OR reward > 10000")).isZero();
    }

    @Test
    void atLeastFiveDemoAnnouncementsAreResolved() {
        assertThat(count("SELECT count(*) FROM announcement WHERE status = 'RESOLVED'")).isGreaterThanOrEqualTo(5);
    }

    @Test
    void noDemoAnnouncementIsBoosted() {
        assertThat(count("SELECT count(*) FROM announcement WHERE boosted_until IS NOT NULL")).isZero();
    }

    @ParameterizedTest
    @CsvSource({"0", "-1"})
    void rewardMustBePositive(String reward) {
        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE announcement SET reward = ? WHERE id = ?",
                new BigDecimal(reward), mitzi))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rewardAndBoostCanBeRemoved() {
        assertThatCode(() -> jdbcTemplate.update("""
                UPDATE announcement SET reward = NULL, boosted_until = LOCALTIMESTAMP + INTERVAL '7 days' WHERE id = ?
                """, mitzi)).doesNotThrowAnyException();
    }

    @Test
    void theFourTestCardsAreThere() {
        List<Map<String, Object>> cards = jdbcTemplate.queryForList("""
                SELECT card_number, exp_month, exp_year, cvc, balance, always_declined FROM demo_card ORDER BY card_number
                """);

        assertThat(cards).extracting(card -> card.get("card_number")).containsExactly(
                "4000000000000002", "4000000000000069", "4000000000009995", "4242424242424242");
        assertThat(count("SELECT count(*) FROM demo_card WHERE always_declined")).isEqualTo(1);
        assertThat(count("""
                SELECT count(*) FROM demo_card
                WHERE card_number = '4242424242424242' AND exp_month = 12 AND exp_year = 2030 AND cvc = '123'
                  AND balance = 1000 AND NOT always_declined
                """)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM demo_card WHERE card_number = '4000000000000002' AND always_declined"))
                .isEqualTo(1);
        assertThat(count("SELECT count(*) FROM demo_card WHERE card_number = '4000000000009995' AND balance = 5"))
                .isEqualTo(1);
        assertThat(count("""
                SELECT count(*) FROM demo_card WHERE card_number = '4000000000000069' AND exp_month = 12 AND exp_year = 2025
                """)).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({
            "4242424242424242, 12, 2030, 123",  // the number is already used
            "424242424242424, 12, 2030, 123",   // 15 digits
            "42424242424242AB, 12, 2030, 123",
            "1111222233334444, 13, 2030, 123",
            "1111222233334444, 12, 2030, 12"})
    void demoCardMustBeValid(String number, int month, int year, String cvc) {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO demo_card (card_number, holder_name, exp_month, exp_year, cvc, balance)
                VALUES (?, 'Test', ?, ?, ?, 10)
                """, number, month, year, cvc))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cardBalanceCannotGoBelowZero() {
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE demo_card SET balance = balance - 10 WHERE card_number = '4000000000009995'"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void orderGetsANumberAndIsPlaced() {
        long first = insertOrder();
        long second = insertOrder();

        String number = jdbcTemplate.queryForObject("SELECT order_number FROM tag_order WHERE id = ?", String.class, first);
        assertThat(number).matches("SP-\\d{4}-\\d{4,}");
        assertThat(jdbcTemplate.queryForObject("SELECT order_number FROM tag_order WHERE id = ?", String.class, second))
                .isNotEqualTo(number);
        assertThat(count("SELECT count(*) FROM tag_order WHERE id = ? AND status = 'PLACED' AND email IS NULL", first))
                .isEqualTo(1);
    }

    @Test
    void orderNumbersAreUnique() {
        long order = insertOrder();
        String number = jdbcTemplate.queryForObject("SELECT order_number FROM tag_order WHERE id = ?", String.class, order);

        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE tag_order SET order_number = ? WHERE id = ?",
                number, insertOrder()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cardOrderHasNoCashOnDeliveryFee() {
        assertThatCode(() -> insertOrder("Rex", "ROUND", "SILVER", 1, "0712345678", "400000", "CARD", 29, 29, 0, 44))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
            "'', HEART, GOLD, 2, 0712345678, 400000, CASH_ON_DELIVERY, 42, 84, 5, 104",
            "Mira, STAR, GOLD, 2, 0712345678, 400000, CASH_ON_DELIVERY, 42, 84, 5, 104",
            "Mira, HEART, BLUE, 2, 0712345678, 400000, CASH_ON_DELIVERY, 42, 84, 5, 104",
            "Mira, HEART, GOLD, 0, 0712345678, 400000, CASH_ON_DELIVERY, 42, 0, 5, 20",
            "Mira, HEART, GOLD, 6, 0712345678, 400000, CASH_ON_DELIVERY, 42, 252, 5, 272",
            "Mira, HEART, GOLD, 2, 0612345678, 400000, CASH_ON_DELIVERY, 42, 84, 5, 104",
            "Mira, HEART, GOLD, 2, 071234567, 400000, CASH_ON_DELIVERY, 42, 84, 5, 104",
            "Mira, HEART, GOLD, 2, 0712345678, 40000, CASH_ON_DELIVERY, 42, 84, 5, 104",
            "Mira, HEART, GOLD, 2, 0712345678, 400000, CHEQUE, 42, 84, 5, 104",
            "Mira, HEART, GOLD, 2, 0712345678, 400000, CASH_ON_DELIVERY, 42, 80, 5, 100",
            "Mira, HEART, GOLD, 2, 0712345678, 400000, CASH_ON_DELIVERY, 42, 84, 5, 99",
            "Mira, HEART, GOLD, 2, 0712345678, 400000, CARD, 42, 84, 5, 104",
            "Mira, HEART, GOLD, 2, 0712345678, 400000, CASH_ON_DELIVERY, 0, 0, 5, 20"})
    void orderMustBeValid(String petName, String shape, String color, int quantity, String phone, String postalCode,
                          String paymentMethod, int unitPrice, int subtotal, int codFee, int total) {
        assertThatThrownBy(() -> insertOrder(petName, shape, color, quantity, phone, postalCode, paymentMethod,
                unitPrice, subtotal, codFee, total))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void paymentKeepsOnlyTheLastFourDigits() {
        insertPayment(mitzi, null, "9.99", "4242");
        insertPayment(null, insertOrder(), "104.00", "4242");

        assertThat(count("SELECT count(*) FROM payment WHERE user_id = ?", ana)).isEqualTo(2);
        assertThatThrownBy(() -> insertPayment(mitzi, null, "9.99", "4242424242424242"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @CsvSource({"0", "-9.99"})
    void paymentAmountMustBePositive(String amount) {
        assertThatThrownBy(() -> insertPayment(mitzi, null, amount, "4242"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void paymentIsForABoostOrAnOrderNotBoth() {
        long order = insertOrder();

        assertThatThrownBy(() -> insertPayment(mitzi, order, "9.99", "4242"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void paymentStaysWhenTheBoostedAnnouncementIsDeleted() {
        insertPayment(mitzi, null, "9.99", "4242");

        jdbcTemplate.update("DELETE FROM announcement WHERE id = ?", mitzi);

        assertThat(count("SELECT count(*) FROM payment WHERE user_id = ? AND announcement_id IS NULL", ana)).isEqualTo(1);
    }

    @Test
    void paymentsAndOrdersAreIndexed() {
        List<String> indexes = jdbcTemplate.queryForList(
                "SELECT indexname FROM pg_indexes WHERE tablename IN ('payment', 'tag_order')", String.class);

        assertThat(indexes).contains("idx_payment_user_id", "idx_payment_announcement_id", "idx_payment_tag_order_id",
                "idx_tag_order_user_id");
    }
}
