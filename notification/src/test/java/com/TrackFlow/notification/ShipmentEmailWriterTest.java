package com.TrackFlow.notification;

import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import com.TrackFlow.notification.emails.Email;
import com.TrackFlow.notification.emails.EmailType;
import com.TrackFlow.notification.emails.ShipmentEmailWriter;
import com.TrackFlow.notification.entities.ReturnReason;
import com.TrackFlow.notification.entities.ShipmentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.util.HtmlUtils;

import java.time.Instant;

import static com.TrackFlow.notification.TestShipment.with;
import static org.assertj.core.api.Assertions.assertThat;

/** The 7 emails, with the real message files and the real template. */
@SpringBootTest
@ActiveProfiles("test")
class ShipmentEmailWriterTest {

    private static final String NUMBER = "TF-20261223-0000ABCD";

    @Autowired
    private ShipmentEmailWriter writer;

    @Test
    void inTransit_toAnAgency() {
        Email email = write(with(ShipmentStatus.IN_TRANSIT));

        assertThat(email.subject()).isEqualTo("Un colis est en route pour vous | طرد في الطريق إليك");
        assertInBoth(email,
                "Expéditeur", "Omar Client", "Ville de départ", "Marrakech", "Ville d’arrivée", "Casablanca",
                "26 décembre 2026", "À l’agence Maârif", "Vous le retirerez à l’agence.", "Suivre le colis",
                "المرسل", "مراكش", "الدار البيضاء", "26 دجنبر 2026", "في الوكالة Maârif", "ستتسلمه من الوكالة", "تتبع الطرد");
        assertLink(email, "http://front.test/track/" + NUMBER);
    }

    @Test
    void inTransit_toAHome() {
        Email email = write(with(ShipmentStatus.IN_TRANSIT).home());

        assertInBoth(email, "À domicile", "Il sera livré chez vous.", "في المنزل", "سيتم تسليمه في منزلك");
        assertThat(email.text()).doesNotContain("Maârif", "retirerez", "ستتسلمه");
    }

    @Test
    void outForDelivery() {
        Email email = write(with(ShipmentStatus.OUT_FOR_DELIVERY).home());

        assertThat(email.subject()).isEqualTo("Votre colis arrive aujourd’hui | طردك يصل اليوم");
        assertInBoth(email, "Il peut vous appeler", "Vous n’avez rien à payer.", "Omar Client",
                "يمكنه الاتصال بك", "ليس عليك أداء أي مبلغ.");
        assertLink(email, "http://front.test/track/" + NUMBER);
    }

    @Test
    void readyToCollect() {
        Email email = write(with(ShipmentStatus.READY_TO_COLLECT));

        assertThat(email.subject()).isEqualTo("Votre colis est prêt à retirer | طردك جاهز للاستلام");
        assertInBoth(email, "carte d’identité", "le même nom", "Maârif", "2 rue de l'Exemple", "+212500000002",
                "10 janvier 2027", "بطاقة التعريف الوطنية", "نفس الاسم", "10 يناير 2027");
        assertThat(email.text()).doesNotContain("Guéliz");
        assertLink(email, "http://front.test/track/" + NUMBER);
    }

    @Test
    void delivered() {
        Email email = write(with(ShipmentStatus.DELIVERED));

        assertThat(email.subject()).isEqualTo("Votre colis est livré | تم تسليم طردك");
        assertInBoth(email, "Hind Recipient", "26 décembre 2026 à 14:30", "Casablanca", "Voir mon envoi",
                "26 دجنبر 2026 على الساعة 14:30", "الدار البيضاء", "عرض شحنتي");
        assertLink(email, "http://front.test/customer/shipments/" + NUMBER);
    }

    @ParameterizedTest
    @CsvSource({
            "REFUSED, Le destinataire a refusé le colis., رفض المرسل إليه الطرد.",
            "NOT_COLLECTED, Le destinataire n’a pas retiré le colis à temps., لم يستلم المرسل إليه الطرد في الوقت المحدد."
    })
    void returning_saysWhy(ReturnReason reason, String french, String arabic) {
        Email email = write(with(ShipmentStatus.RETURNING).returnReason(reason));

        assertThat(email.subject()).isEqualTo("Votre colis revient vers vous | طردك في طريق العودة إليك");
        assertInBoth(email, french, arabic, "Guéliz", "Frais de retour", "35 MAD", "en espèces",
                "مصاريف الإرجاع", "35 درهما", "نقدا");
        assertLink(email, "http://front.test/customer/shipments/" + NUMBER);
    }

    @Test
    void returned() {
        Email email = write(with(ShipmentStatus.RETURNED).returnReason(ReturnReason.REFUSED));

        assertThat(email.subject()).isEqualTo("Votre colis vous attend à l’agence | طردك ينتظرك في الوكالة");
        assertInBoth(email, "carte d’identité", "Sans ce paiement, l’agence garde le colis.", "Guéliz",
                "1 rue de l'Exemple", "+212500000001", "35 MAD",
                "بطاقة التعريف الوطنية", "تحتفظ الوكالة بالطرد", "35 درهما");
        assertLink(email, "http://front.test/customer/shipments/" + NUMBER);
    }

    @Test
    void canceled_atTheAgency_andAtTheWarehouse() {
        Email atAgency = write(with(ShipmentStatus.CANCELED));

        assertThat(atAgency.subject()).isEqualTo("Votre envoi est annulé | تم إلغاء شحنتك");
        assertInBoth(atAgency, "carte d’identité", "L’argent vous est rendu en même temps que le colis.", "Guéliz",
                "Remboursement", "35 MAD", "بطاقة التعريف الوطنية", "يرد لك المال مع الطرد.", "35 درهما");
        assertThat(atAgency.text()).doesNotContain("entrepôt", "المستودع");
        assertLink(atAgency, "http://front.test/customer/shipments/" + NUMBER);

        assertInBoth(write(with(ShipmentStatus.CANCELED).atWarehouse()),
                "il revient d’abord à l’agence", "سيعود أولا إلى الوكالة");
    }

    // --- all the emails ---

    @ParameterizedTest
    @EnumSource(EmailType.class)
    void everyEmail_isComplete(EmailType type) {
        Email email = write(shipment(type));

        assertInBoth(email, NUMBER,
                "TrackFlow ne demande jamais un paiement ni un mot de passe par e-mail.",
                "لا تطلب TrackFlow أبدا أداء أو كلمة مرور عبر البريد الإلكتروني.");
        assertThat(email.text()).doesNotContain("null", "{", "}", "??", "<");
        assertThat(email.text().indexOf("Bonjour")).isLessThan(email.text().indexOf("السلام"));
        assertThat(email.html()).doesNotContain("null", "{", "}", "??", " th:", "<img", "<style", "<link", "<script")
                .contains("lang=\"fr\" dir=\"ltr\"", "lang=\"ar\" dir=\"rtl\"", "max-width:600px", "#12355B", "#16222F");
    }

    @ParameterizedTest
    @EnumSource(EmailType.class)
    void names_areEscaped_andNeverChangeTheSubject(EmailType type) {
        String subject = write(shipment(type)).subject();
        String name = "<script>alert('x')</script> {0} ${1+1} & Fils";

        Email email = write(shipment(type).names(name, name));

        assertThat(email.subject()).isEqualTo(subject);
        assertThat(email.html()).doesNotContain("<script");
        if (email.text().contains("Fils")) {
            assertThat(email.html()).contains("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt; {0} ${1+1} &amp; Fils");
            assertThat(email.text()).contains(name);
        }
    }

    // --- dates and amounts ---

    @ParameterizedTest
    @CsvSource({
            "01, janvier, يناير", "02, février, فبراير", "03, mars, مارس", "04, avril, أبريل", "05, mai, ماي",
            "06, juin, يونيو", "07, juillet, يوليوز", "08, août, غشت", "09, septembre, شتنبر",
            "10, octobre, أكتوبر", "11, novembre, نونبر", "12, décembre, دجنبر"
    })
    void months_haveTheirMoroccanNames(String number, String french, String arabic) {
        Email email = write(with(ShipmentStatus.DELIVERED).changedAt(Instant.parse("2027-" + number + "-15T10:00:00Z")));

        assertThat(email.text()).contains("15 " + french + " 2027 à", "15 " + arabic + " 2027 على الساعة");
    }

    /** Morocco was at UTC+1 on this date. */
    @Test
    void time_isTheOneOfCasablanca() {
        Email email = write(with(ShipmentStatus.DELIVERED).changedAt(Instant.parse("2026-07-31T23:30:00Z")));

        assertThat(email.text()).contains("1 août 2026 à 00:30", "1 غشت 2026 على الساعة 00:30");
    }

    @ParameterizedTest
    @CsvSource({"35, 35", "100.00, 100", "35.5, '35,50'", "0.00, 0"})
    void amounts_haveDecimalsOnlyWhenNeeded(String amount, String shown) {
        Email email = write(with(ShipmentStatus.CANCELED).amount(amount));

        assertThat(email.text()).contains(" : " + shown + " MAD", " : " + shown + " درهما");
    }

    // --- steps ---

    private static TestShipment shipment(EmailType type) {
        return with(ShipmentStatus.valueOf(type.name())).returnReason(ReturnReason.REFUSED);
    }

    private Email write(TestShipment testShipment) {
        ShipmentEmailData shipment = testShipment.build();
        return writer.write(EmailType.of(shipment.status()).orElseThrow(), shipment);
    }

    /** In the plain text and in the HTML. */
    private static void assertInBoth(Email email, String... texts) {
        assertThat(email.text()).contains(texts);
        assertThat(HtmlUtils.htmlUnescape(email.html())).contains(texts);
    }

    private static void assertLink(Email email, String url) {
        assertThat(email.text()).contains(" : " + url);
        assertThat(email.html()).contains("href=\"" + url + "\"");
    }
}
