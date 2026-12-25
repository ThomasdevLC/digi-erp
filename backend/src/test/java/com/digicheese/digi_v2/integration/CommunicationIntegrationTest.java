package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.AddressInputDTO;
import com.digicheese.digi_v2.dtos.CustomerDTO;
import com.digicheese.digi_v2.dtos.CustomerInputDTO;
import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.OrderCreateDTO;
import com.digicheese.digi_v2.dtos.OrderLineInputDTO;
import com.digicheese.digi_v2.dtos.PackagingChoiceDTO;
import com.digicheese.digi_v2.dtos.ShipmentDTO;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Packaging;
import com.digicheese.digi_v2.models.ShippingFee;
import com.digicheese.digi_v2.models.Stock;
import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.ItemRepository;
import com.digicheese.digi_v2.repositories.PackagingRepository;
import com.digicheese.digi_v2.repositories.ShippingFeeRepository;
import com.digicheese.digi_v2.repositories.StockRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import com.digicheese.digi_v2.services.ICustomerService;
import com.digicheese.digi_v2.services.IOrderPackagingService;
import com.digicheese.digi_v2.services.IOrderService;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.GenericContainer;

// Emails are read back from a temporary Mailpit, the same test mailbox as in development
@IntegrationTest
@WithMockUser(username = "anna@example.com", roles = "ADMIN")
class CommunicationIntegrationTest {

    private static final int SMTP_PORT = 1025;
    private static final int API_PORT = 8025;
    private static final GenericContainer<?> MAILPIT =
            new GenericContainer<>("axllent/mailpit:v1.35.1").withExposedPorts(SMTP_PORT, API_PORT);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JavaMailSenderImpl mailSender;

    @Autowired
    private TownRepository townRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private PackagingRepository packagingRepository;

    @Autowired
    private ShippingFeeRepository shippingFeeRepository;

    @Autowired
    private ICustomerService customerService;

    @Autowired
    private IOrderService orderService;

    @Autowired
    private IOrderPackagingService orderPackagingService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Item mug;
    private Packaging box;

    @DynamicPropertySource
    static void useMailpit(DynamicPropertyRegistry registry) {
        MAILPIT.start();
        registry.add("app.mail.enabled", () -> true);
        registry.add("spring.mail.host", MAILPIT::getHost);
        registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(SMTP_PORT));
    }

    @BeforeEach
    void createData() throws Exception {
        mug = createItem("Tasse à fromage", 50);
        box = packagingRepository.save(new Packaging("Carton", 500, 500, 500, 100));
        shippingFeeRepository.save(new ShippingFee("10 kg", 10_000, 790));
        mailpit("DELETE", "/messages");
    }

    @AfterEach
    void deleteData() {
        jdbcTemplate.execute(
                "TRUNCATE inventory_lines, order_lines, orders, addresses, customers, stocks, items, towns,"
                        + " packagings, shipping_fees, history_entries");
        jdbcTemplate.update("UPDATE settings SET value = 10 WHERE code = 'STOCK_ALERT_THRESHOLD'");
    }

    @Test
    void previewsWithoutSendingThenSendsTheConfirmation() throws Exception {
        int id = createOrder("Zoé", "zoe@example.com");

        send(HttpMethod.GET, path(id, "confirmation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipient").value("zoe@example.com"))
                .andExpect(jsonPath("$.unavailableReason").isEmpty())
                .andExpect(jsonPath("$.subject").value("Confirmation de votre commande n° " + id));
        assertThat(sentEmails()).isZero();
        assertThat(history(id)).containsExactly("Commande créée");

        send(HttpMethod.POST, path(id, "confirmation") + "/envoi").andExpect(status().isOk());

        assertThat(sentEmails()).isEqualTo(1);
        String email = mailpit("GET", "/message/latest");
        assertThat(JsonPath.<List<String>>read(email, "$.To[*].Address")).containsExactly("zoe@example.com");
        assertThat(JsonPath.<String>read(email, "$.From.Address")).isEqualTo("ne-pas-repondre@digicheese.example");
        assertThat(JsonPath.<String>read(email, "$.Subject")).isEqualTo("Confirmation de votre commande n° " + id);
        assertThat(JsonPath.<String>read(email, "$.Text"))
                .contains("Bonjour Zoé Durand,", "- 2 × Tasse à fromage", "Total : 80 points", "44000 Nantes");
        assertThat(JsonPath.<String>read(email, "$.HTML")).isEmpty();
        assertThat(history(id)).containsExactly("Email envoyé : confirmation de commande", "Commande créée");
    }

    @Test
    void sendsTheShipmentNoticeOnceShippedOnly() throws Exception {
        int id = createOrder("Zoé", "zoe@example.com");
        for (String url : List.of("", "/courrier.pdf")) {
            send(HttpMethod.GET, path(id, "avis-expedition") + url).andExpect(status().isConflict());
        }
        send(HttpMethod.POST, path(id, "avis-expedition") + "/envoi").andExpect(status().isConflict());
        orderPackagingService.validate(id, new PackagingChoiceDTO(box.getId()));
        send(HttpMethod.POST, path(id, "avis-expedition") + "/envoi").andExpect(status().isConflict());
        orderService.ship(id, new ShipmentDTO(null));

        String withoutTracking = preview(id, "avis-expedition");
        assertThat(withoutTracking).contains("a été expédiée le").doesNotContain("suivi");
        jdbcTemplate.update("UPDATE orders SET tracking_number = 'LP-42'");
        send(HttpMethod.POST, path(id, "avis-expedition") + "/envoi").andExpect(status().isOk());

        assertThat(JsonPath.<String>read(mailpit("GET", "/message/latest"), "$.Text"))
                .contains("Numéro de suivi : LP-42");
        assertThat(history(id)).first().isEqualTo("Email envoyé : avis d'expédition");
        send(HttpMethod.GET, path(id, "confirmation")).andExpect(status().isOk());
    }

    @Test
    void keepsThePreviewAndTheLetterForACustomerWithoutEmail() throws Exception {
        int id = createOrder("Zoé", null);

        send(HttpMethod.GET, path(id, "confirmation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipient").isEmpty())
                .andExpect(jsonPath("$.unavailableReason").value("Ce client n'a pas d'adresse email"));
        send(HttpMethod.POST, path(id, "confirmation") + "/envoi")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Ce client n'a pas d'adresse email, envoyez-lui un courrier"));

        assertThat(readPdf(path(id, "confirmation") + "/courrier.pdf"))
                .contains("Confirmation de votre commande n° " + id, "Zoé Durand", "12 bis rue A", "44000 Nantes")
                .contains("Bonjour Zoé Durand,", "- 2 × Tasse à fromage", "La fromagerie DIGICHEESE");
        assertThat(history(id)).containsExactly("Commande créée");
    }

    @Test
    void recordsAFailureThenAcceptsANewAttempt() throws Exception {
        int id = createOrder("Zoé", "zoe@example.com");
        int port = mailSender.getPort();

        // A server which accepts the connection and never answers
        try (ServerSocket silent = new ServerSocket(0)) {
            mailSender.setPort(silent.getLocalPort());
            Instant start = Instant.now();
            send(HttpMethod.POST, path(id, "confirmation") + "/envoi")
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.message").value("L'email n'a pas pu être envoyé, réessayez plus tard"));
            assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(6));
        } finally {
            mailSender.setPort(port);
        }
        assertThat(history(id))
                .containsExactly("Échec de l'envoi de l'email : confirmation de commande", "Commande créée");

        send(HttpMethod.POST, path(id, "confirmation") + "/envoi").andExpect(status().isOk());
        assertThat(sentEmails()).isEqualTo(1);
        assertThat(history(id)).noneMatch(detail -> detail.contains("@"));
    }

    @Test
    void neverLetsAValueAddLinesHeadersOrRecipients() throws Exception {
        int id = createOrder("<b>Zoé</b>\r\nBcc: spy@example.com\r\n\r\nFaux", "zoe@example.com");
        send(HttpMethod.POST, path(id, "confirmation") + "/envoi").andExpect(status().isOk());

        String email = mailpit("GET", "/message/latest");
        assertThat(JsonPath.<String>read(email, "$.Text"))
                .contains("Bonjour <b>Zoé</b> Bcc: spy@example.com Faux Durand,");
        assertThat(JsonPath.<List<String>>read(email, "$.Bcc[*].Address")).isEmpty();
        assertThat(mailpit("GET", "/message/latest/headers"))
                .contains("text/plain")
                .doesNotContain("Bcc");

        for (String address : List.of("a@example.com, b@example.com", "a@example.com\r\nBcc: b@example.com", "abc")) {
            jdbcTemplate.update("UPDATE customers SET email = ?", address);
            send(HttpMethod.POST, path(id, "confirmation") + "/envoi").andExpect(status().isUnprocessableContent());
        }
        assertThat(sentEmails()).isEqualTo(1);
    }

    @Test
    void createsThePreparationSlipOnceThePackagingIsValidated() throws Exception {
        int id = createOrder("Zoé", null);
        send(HttpMethod.GET, "/commandes/" + id + "/bon-de-preparation.pdf").andExpect(status().isConflict());
        orderPackagingService.validate(id, new PackagingChoiceDTO(box.getId()));

        assertThat(readPdf("/commandes/" + id + "/bon-de-preparation.pdf"))
                .contains("Bon de préparation de la commande " + id, "Zoé Durand", "12 bis rue A", "44000 Nantes")
                .contains("Carton, 500 × 500 × 500 mm, poids total 300 g", "Commentaire : Fragile", "Tasse à fromage");
        orderService.ship(id, new ShipmentDTO(null));
        send(HttpMethod.GET, "/commandes/" + id + "/bon-de-preparation.pdf").andExpect(status().isOk());
    }

    @Test
    void refusesUnknownOrdersAndTypes() throws Exception {
        send(HttpMethod.GET, path(-1, "confirmation")).andExpect(status().isNotFound());
        send(HttpMethod.POST, path(-1, "confirmation") + "/envoi").andExpect(status().isNotFound());
        send(HttpMethod.GET, "/commandes/-1/bon-de-preparation.pdf").andExpect(status().isNotFound());
        send(HttpMethod.GET, path(createOrder("Zoé", null), "publicite")).andExpect(status().isBadRequest());
    }

    @Test
    void listsTheItemsToReplenish() throws Exception {
        createItem("Livre", 0);
        createItem("Sac", 9);
        createItem("Planche", 10);

        send(HttpMethod.GET, "/reapprovisionnement").andExpect(status().isOk());
        String body = JsonPath.read(content(HttpMethod.GET, "/reapprovisionnement"), "$.body");
        assertThat(body)
                .containsSubsequence(
                        "Articles en rupture :\n- Livre", "sous le seuil d'alerte de 10 :\n- Sac : 9 en stock")
                .doesNotContain("Planche", "Tasse");
        send(HttpMethod.PUT, "/parametres/STOCK_ALERT_THRESHOLD", "{\"value\": 11}")
                .andExpect(status().isOk());

        String file = content(HttpMethod.GET, "/reapprovisionnement/message.txt");
        assertThat(file).contains("- Planche : 10 en stock\r\n").doesNotContain("Tasse");
        send(HttpMethod.POST, "/reapprovisionnement/envoi", "{\"recipient\": \"fournisseur@example.com\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipient").value("fournisseur@example.com"));
        assertThat(JsonPath.<String>read(mailpit("GET", "/message/latest"), "$.Text"))
                .contains("- Livre", "- Planche : 10 en stock");
        for (String recipient : List.of("", "abc", "a@example.com, b@example.com", "a@example.com\\nBcc: b@b.fr")) {
            send(HttpMethod.POST, "/reapprovisionnement/envoi", "{\"recipient\": \"" + recipient + "\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.recipient").isNotEmpty());
        }
        assertThat(sentEmails()).isEqualTo(1);
    }

    @Test
    void refusesAnEmptyReplenishmentMessage() throws Exception {
        for (String url : List.of("", "/message.txt")) {
            send(HttpMethod.GET, "/reapprovisionnement" + url)
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.message")
                            .value("Aucun article à réapprovisionner : aucune rupture ni stock inférieur à 10"));
        }
        send(HttpMethod.POST, "/reapprovisionnement/envoi", "{\"recipient\": \"a@example.com\"}")
                .andExpect(status().isUnprocessableContent());
        assertThat(sentEmails()).isZero();
    }

    private Item createItem(String name, int quantity) {
        Item item = itemRepository.save(new Item(name, 100, 50, 50, 50, 40, 100));
        stockRepository.save(new Stock(item, quantity));
        return item;
    }

    private int createOrder(String firstname, String email) {
        Town town = townRepository.save(new Town("Nantes", "44000"));
        CustomerDTO customer = customerService.create(new CustomerInputDTO(
                null,
                "Durand",
                firstname,
                email,
                null,
                List.of(new AddressInputDTO(null, "12 bis", "rue A", null, null, null, town.getId()))));
        return orderService
                .create(new OrderCreateDTO(
                        customer.id(),
                        customer.addresses().getFirst().id(),
                        "Fragile",
                        List.of(new OrderLineInputDTO(mug.getId(), 2))))
                .id();
    }

    private List<String> history(int orderId) {
        return orderService.getHistory(orderId).stream()
                .map(HistoryEntryDTO::detail)
                .toList();
    }

    private String preview(int orderId, String type) throws Exception {
        return JsonPath.read(content(HttpMethod.GET, path(orderId, type)), "$.body");
    }

    private static String path(int orderId, String type) {
        return "/commandes/" + orderId + "/communications/" + type;
    }

    private String content(HttpMethod method, String url) throws Exception {
        return send(method, url)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private String readPdf(String url) throws Exception {
        PdfReader reader = new PdfReader(send(HttpMethod.GET, url)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray());
        try {
            return new PdfTextExtractor(reader).getTextFromPage(1);
        } finally {
            reader.close();
        }
    }

    private ResultActions send(HttpMethod method, String url) throws Exception {
        return send(method, url, "");
    }

    private ResultActions send(HttpMethod method, String url, String body) throws Exception {
        return mockMvc.perform(
                request(method, url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static int sentEmails() throws IOException, InterruptedException {
        return JsonPath.read(mailpit("GET", "/messages"), "$.total");
    }

    private static String mailpit(String method, String path) throws IOException, InterruptedException {
        URI uri = URI.create("http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(API_PORT) + "/api/v1" + path);
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                            HttpRequest.newBuilder(uri)
                                    .method(method, HttpRequest.BodyPublishers.noBody())
                                    .build(),
                            HttpResponse.BodyHandlers.ofString())
                    .body();
        }
    }
}
