package com.billbridge.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthAndIdentityIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    static final String PASSWORD = "Str0ng-Passw0rd!";
    static final String ADMIN_EMAIL = "admin@billbridge.test";   // must match your seeded admin
    static final String ADMIN_PASSWORD = "change-me-admin-pw";   // must match your seeded admin

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    // ---------- registration ----------

    @Test
    void registrationDerivesCurrencyFromCountry() throws Exception {
        JsonNode np = register(email(), "NP", null, "DONOR");
        assertThat(np.get("currencyCode").asText()).isEqualTo("NPR");
        assertThat(np.get("roles")).extracting(JsonNode::asText).containsExactly("DONOR");

        assertThat(register(email(), "DE", null, "DONOR").get("currencyCode").asText()).isEqualTo("EUR");
        assertThat(register(email(), "US", null, "APPLICANT").get("currencyCode").asText()).isEqualTo("USD");
    }

    @Test
    void registrationCannotGrantAdmin() throws Exception {
        registerRaw(email(), "NP", null, "ADMIN").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROLE_NOT_ALLOWED"));
    }

    @Test
    void duplicateEmailIsRejectedCaseInsensitively() throws Exception {
        String email = email();
        register(email, "NP", null, "DONOR");
        registerRaw(email.toUpperCase(), "NP", null, "DONOR").andExpect(status().isConflict());
    }

    @Test
    void userCanChooseARegionOfTheirOwnCountryOnly() throws Exception {
        String nepalRegion = regionId("NP", "Bagmati");
        JsonNode user = register(email(), "NP", nepalRegion, "DONOR");
        assertThat(user.get("region").get("name").asText()).isEqualTo("Bagmati");

        registerRaw(email(), "IN", nepalRegion, "DONOR").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REGION_COUNTRY_MISMATCH"));
    }

    @Test
    void countriesAndRegionsArePublic() throws Exception {
        mvc.perform(get("/api/v1/regions").param("country", "NP")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));
        mvc.perform(get("/api/v1/countries")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code=='NP')].currency").value("NPR"));
    }

    // ---------- login / tokens ----------

    @Test
    void loginReturnsTokensAndMeWorks() throws Exception {
        String email = email();
        register(email, "NP", null, "APPLICANT");
        JsonNode auth = login(email, PASSWORD);

        mvc.perform(get("/api/v1/users/me").header("Authorization", bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.currencyCode").value("NPR"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void protectedEndpointsRequireAValidToken() throws Exception {
        mvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer not.a.jwt")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpointsAreForbiddenToOrdinaryUsers() throws Exception {
        String email = email();
        register(email, "NP", null, "DONOR");
        mvc.perform(get("/api/v1/admin/identity-verifications").header("Authorization", bearer(login(email, PASSWORD))))
                .andExpect(status().isForbidden());
    }

    @Test
    void wrongPasswordIsRejectedAndAccountLocksAfterRepeatedFailures() throws Exception {
        String email = email();
        register(email, "NP", null, "DONOR");
        for (int i = 0; i < 5; i++) {
            loginRaw(email, "wrong-password-" + i).andExpect(status().isUnauthorized());
        }
        // Locked: even the correct password is refused, with the same generic error.
        loginRaw(email, PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void refreshTokensRotateAndReuseRevokesTheWholeSession() throws Exception {
        String email = email();
        register(email, "NP", null, "DONOR");
        JsonNode first = login(email, PASSWORD);
        String rt1 = first.get("refreshToken").asText();

        JsonNode second = refresh(rt1).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()
                .transform(this::parse);
        String rt2 = second.get("refreshToken").asText();
        assertThat(rt2).isNotEqualTo(rt1);

        // Replaying the old token is treated as theft...
        refresh(rt1).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));
        // ...and the legitimate newer token in the same family is revoked too.
        refresh(rt2).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheSession() throws Exception {
        String email = email();
        register(email, "NP", null, "DONOR");
        String rt = login(email, PASSWORD).get("refreshToken").asText();
        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("refreshToken", rt)))).andExpect(status().isNoContent());
        refresh(rt).andExpect(status().isUnauthorized());
    }

    @Test
    void validationErrorsAreReportedPerField() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nope\",\"password\":\"short\",\"displayName\":\"\",\"countryCode\":\"N\",\"roles\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void profileUpdateAppliesPreferencesAndKeepsRegionInsideTheUsersCountry() throws Exception {
        String email = email();
        register(email, "NP", null, "DONOR");
        String token = bearer(login(email, PASSWORD));

        mvc.perform(patch("/api/v1/users/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Kind Donor\",\"anonymousByDefault\":true,\"regionId\":\""
                                + regionId("NP", "Gandaki") + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Kind Donor"))
                .andExpect(jsonPath("$.anonymousByDefault").value(true))
                .andExpect(jsonPath("$.region.name").value("Gandaki"));

        // A donor has no applicant settings.
        mvc.perform(patch("/api/v1/users/me").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shareStoryConsent\":true}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("NOT_AN_APPLICANT"));
    }

    // ---------- national ID verification ----------

    @Test
    void identityVerificationHappyPath() throws Exception {
        String email = email();
        register(email, "NP", null, "APPLICANT");
        String token = bearer(login(email, PASSWORD));
        String admin = bearer(login(ADMIN_EMAIL, ADMIN_PASSWORD));
        String idNumber = "27-01-" + (10000 + (int) (Math.random() * 89999));

        JsonNode submitted = submitIdentity(token, idNumber, png()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.idNumberLast4").exists())
                .andReturn().getResponse().getContentAsString().transform(this::parse);
        assertThat(submitted.toString()).doesNotContain(idNumber.replace("-", ""));
        String id = submitted.get("id").asText();

        mvc.perform(get("/api/v1/users/me").header("Authorization", token))
                .andExpect(jsonPath("$.identityStatus").value("PENDING"));

        mvc.perform(get("/api/v1/admin/identity-verifications").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[?(@.id=='" + id + "')]").exists());

        mvc.perform(get("/api/v1/admin/identity-verifications/" + id + "/document").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
        mvc.perform(post("/api/v1/admin/identity-verifications/" + id + "/approve").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));

        mvc.perform(get("/api/v1/users/me").header("Authorization", token))
                .andExpect(jsonPath("$.identityStatus").value("VERIFIED"));
        // Already reviewed: cannot be approved twice.
        mvc.perform(post("/api/v1/admin/identity-verifications/" + id + "/approve").header("Authorization", admin))
                .andExpect(status().isConflict());
    }

    @Test
    void sameIdCannotBeLinkedToTwoAccounts() throws Exception {
        String idNumber = "CIT/" + (100000 + (int) (Math.random() * 899999));
        String admin = bearer(login(ADMIN_EMAIL, ADMIN_PASSWORD));

        String emailA = email();
        register(emailA, "NP", null, "APPLICANT");
        String tokenA = bearer(login(emailA, PASSWORD));
        String idA = submitIdentity(tokenA, idNumber, png()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString().transform(this::parse).get("id").asText();
        mvc.perform(post("/api/v1/admin/identity-verifications/" + idA + "/approve").header("Authorization", admin))
                .andExpect(status().isOk());

        String emailB = email();
        register(emailB, "NP", null, "APPLICANT");
        submitIdentity(bearer(login(emailB, PASSWORD)), idNumber.toLowerCase(), png())
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ID_ALREADY_LINKED"));
    }

    @Test
    void identityDocumentMustBeARealImageOrPdf() throws Exception {
        String email = email();
        register(email, "NP", null, "APPLICANT");
        byte[] notAnImage = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
        // Claims to be a PNG via Content-Type and filename, but the bytes say otherwise.
        submitIdentity(bearer(login(email, PASSWORD)), "9988776655", notAnImage)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UNSUPPORTED_DOCUMENT"));
    }

    @Test
    void rejectionRecordsReasonAndLetsTheUserResubmit() throws Exception {
        String email = email();
        register(email, "NP", null, "APPLICANT");
        String token = bearer(login(email, PASSWORD));
        String admin = bearer(login(ADMIN_EMAIL, ADMIN_PASSWORD));
        String id = submitIdentity(token, "5544332211", png()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString().transform(this::parse).get("id").asText();

        mvc.perform(post("/api/v1/admin/identity-verifications/" + id + "/reject").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Photo is blurry\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        mvc.perform(get("/api/v1/identity-verifications/mine").header("Authorization", token))
                .andExpect(jsonPath("$.rejectionReason").value("Photo is blurry"));
        submitIdentity(token, "5544332211", png()).andExpect(status().isCreated());
    }

    // ---------- helpers ----------

    private static String email() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private static byte[] png() {
        byte[] b = new byte[64];
        Arrays.fill(b, (byte) 1);
        b[0] = (byte) 0x89; b[1] = 'P'; b[2] = 'N'; b[3] = 'G';
        return b;
    }

    private static String bearer(JsonNode auth) {
        return "Bearer " + auth.get("accessToken").asText();
    }

    private JsonNode parse(String body) {
        try {
            return json.readTree(body);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private ResultActions registerRaw(String email, String country, String regionId, String role) throws Exception {
        String regionJson = regionId == null ? "" : ",\"regionId\":\"" + regionId + "\"";
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Test User\","
                        + "\"countryCode\":\"" + country + "\",\"roles\":[\"" + role + "\"]" + regionJson + "}"));
    }

    private JsonNode register(String email, String country, String regionId, String role) throws Exception {
        return parse(registerRaw(email, country, regionId, role).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private ResultActions loginRaw(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))));
    }

    private JsonNode login(String email, String password) throws Exception {
        return parse(loginRaw(email, password).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("refreshToken", refreshToken))));
    }

    private String regionId(String country, String name) throws Exception {
        JsonNode regions = parse(mvc.perform(get("/api/v1/regions").param("country", country))
                .andReturn().getResponse().getContentAsString());
        for (JsonNode r : regions) {
            if (r.get("name").asText().equals(name)) return r.get("id").asText();
        }
        throw new AssertionError("region not found: " + name);
    }

    private ResultActions submitIdentity(String bearerToken, String idNumber, byte[] document) throws Exception {
        String data = json.writeValueAsString(Map.of("idType", "NATIONAL_ID", "idNumber", idNumber, "fullNameOnId", "Test User"));
        return mvc.perform(multipart("/api/v1/identity-verifications")
                .file(new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE, data.getBytes(StandardCharsets.UTF_8)))
                .file(new MockMultipartFile("document", "id.png", MediaType.IMAGE_PNG_VALUE, document))
                .header("Authorization", bearerToken));
    }
}