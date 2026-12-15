package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.PaymentMethod;
import com.ninelives.safepaws.model.TagColor;
import com.ninelives.safepaws.model.TagShape;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The validation rules of POST /api/tag-orders, without Spring.
 */
class TagOrderRequestTest {

    private static final CardDetails CARD = new CardDetails("4242424242424242", "SafePaws Demo", 12, 2030, "123");

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private static TagOrderRequest request(String petName, Integer quantity, String email, String phone,
                                           String county, String postalCode) {
        return new TagOrderRequest(petName, TagShape.HEART, TagColor.GOLD, quantity, "Ana Pop", email, phone,
                "Str. Lalelelor 5", "Cluj-Napoca", county, postalCode, PaymentMethod.CARD, CARD);
    }

    private static TagOrderRequest valid() {
        return request("Mira", 2, "ana@example.com", "0712345678", "Cluj", "400001");
    }

    private static List<String> errors(TagOrderRequest request) {
        return validator.validate(request).stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .sorted()
                .toList();
    }

    @Test
    void aValidRequestHasNoErrors() {
        assertThat(errors(valid())).isEmpty();
    }

    @Test
    void everythingMissingGivesOneRequiredErrorEach() {
        TagOrderRequest empty = new TagOrderRequest(null, null, null, null, null, null, null, null, null, null,
                null, null, null);

        assertThat(errors(empty)).containsExactly(
                "address: Address is required",
                "city: City is required",
                "color: Color is required",
                "county: County is required",
                "fullName: Full name is required",
                "paymentMethod: Payment method is required",
                "petName: Pet name is required",
                "phone: Phone is required",
                "postalCode: Postal code is required",
                "quantity: Quantity is required",
                "shape: Shape is required");
    }

    @Test
    void blankTextsOnlyGetTheRequiredError() {
        TagOrderRequest blank = new TagOrderRequest(" ", TagShape.ROUND, TagColor.SILVER, 1, " ", " ", " ", " ",
                " ", " ", " ", PaymentMethod.CASH_ON_DELIVERY, null);

        assertThat(errors(blank)).containsExactly(
                "address: Address is required",
                "city: City is required",
                "county: County is required",
                "fullName: Full name is required",
                "petName: Pet name is required",
                "phone: Phone is required",
                "postalCode: Postal code is required");
    }

    @Test
    void petNameIs1To12CharactersAfterTrimming() {
        assertThat(errors(request("M", 1, null, "0712345678", "Cluj", "400001"))).isEmpty();
        assertThat(errors(request("  Abcdefghijkl  ", 1, null, "0712345678", "Cluj", "400001"))).isEmpty();
        assertThat(errors(request("Abcdefghijklm", 1, null, "0712345678", "Cluj", "400001")))
                .containsExactly("petName: Pet name must be at most 12 characters");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6, -1})
    void quantityOutside1To5IsRejected(int quantity) {
        assertThat(errors(request("Mira", quantity, null, "0712345678", "Cluj", "400001")))
                .containsExactly("quantity: Quantity must be between 1 and 5");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5})
    void quantityOf1And5IsAccepted(int quantity) {
        assertThat(errors(request("Mira", quantity, null, "0712345678", "Cluj", "400001"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0612345678", "071234567", "07123456789", "+40712345678", "0712 345 678", "07a2345678"})
    void phoneMustBe07Plus8Digits(String phone) {
        assertThat(errors(request("Mira", 1, null, phone, "Cluj", "400001")))
                .containsExactly("phone: Phone must be a Romanian mobile number: 07 followed by 8 digits");
    }

    @ParameterizedTest
    @ValueSource(strings = {"40000", "4000011", "40000a", "400 001"})
    void postalCodeMustBe6Digits(String postalCode) {
        assertThat(errors(request("Mira", 1, null, "0712345678", "Cluj", postalCode)))
                .containsExactly("postalCode: Postal code must have 6 digits");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Cluj", "cluj", "IASI", "Iași", "Bistrita-Nasaud", "bucurești", "Satu Mare", "Timiş"})
    void countyIsAcceptedIgnoringCaseAndDiacritics(String county) {
        assertThat(errors(request("Mira", 1, null, "0712345678", county, "400001"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Cluj-Napoca", "Budapest", "Bucharest", "Sector 1"})
    void anythingElseIsNotACounty(String county) {
        assertThat(errors(request("Mira", 1, null, "0712345678", county, "400001")))
                .containsExactly("county: County must be a Romanian county");
    }

    @Test
    void emailIsOptionalAndBlankMeansNone() {
        assertThat(request("Mira", 1, null, "0712345678", "Cluj", "400001").email()).isNull();
        TagOrderRequest blank = request("Mira", 1, "   ", "0712345678", "Cluj", "400001");
        assertThat(blank.email()).isNull();
        assertThat(errors(blank)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana", "ana@", "ana@example", "ana pop@example.com"})
    void aGivenEmailMustBeValid(String email) {
        assertThat(errors(request("Mira", 1, email, "0712345678", "Cluj", "400001")))
                .containsExactly("email: Email must be a valid email address");
    }

    @Test
    void textsLoseTheirSpacesAtTheEnds() {
        TagOrderRequest request = new TagOrderRequest(" Mira ", TagShape.ROUND, TagColor.SILVER, 1, " Ana Pop ",
                " ana@example.com ", " 0712345678 ", " Str. Lalelelor 5 ", " Cluj-Napoca ", " Cluj ", " 400001 ",
                PaymentMethod.CASH_ON_DELIVERY, null);

        assertThat(request.petName()).isEqualTo("Mira");
        assertThat(request.fullName()).isEqualTo("Ana Pop");
        assertThat(request.email()).isEqualTo("ana@example.com");
        assertThat(request.phone()).isEqualTo("0712345678");
        assertThat(request.address()).isEqualTo("Str. Lalelelor 5");
        assertThat(request.city()).isEqualTo("Cluj-Napoca");
        assertThat(request.county()).isEqualTo("Cluj");
        assertThat(request.postalCode()).isEqualTo("400001");
        assertThat(errors(request)).isEmpty();
    }

    @Test
    void toStringNeverShowsTheCardOrTheBuyer() {
        assertThat(valid().toString()).doesNotContain("4242", "123", "Ana Pop", "0712345678");
    }
}
