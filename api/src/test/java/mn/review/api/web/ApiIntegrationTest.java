package mn.review.api.web;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Функцийн (end-to-end) тест: REST API-г бодит PostgreSQL-тэй ажиллуулж юзкейсийн үндсэн урсгалыг шалгана.
 * Хөгжүүлэлтийн PostgreSQL (localhost:5433) ажиллаж байх шаардлагатай; эс бөгөөс тестийг алгасна.
 * Тест бүрт reviewdb_test өгөгдлийн санг шинээр үүсгэнэ.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiIntegrationTest {
    static final String ADMIN_PHONE = "99000001";
    static final String BASE_DB = "jdbc:postgresql://localhost:5433/";
    static Path storage;

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) throws Exception {
        try (Connection c = DriverManager.getConnection(BASE_DB + "postgres", "postgres", "postgres")) {
            c.createStatement().execute("DROP DATABASE IF EXISTS reviewdb_test WITH (FORCE)");
            c.createStatement().execute("CREATE DATABASE reviewdb_test");
        } catch (Exception e) {
            Assumptions.abort("PostgreSQL (localhost:5433) ажиллахгүй байна: " + e.getMessage());
        }
        storage = Files.createTempDirectory("review-storage");
        r.add("spring.datasource.url", () -> BASE_DB + "reviewdb_test");
        r.add("app.admin-phones", () -> ADMIN_PHONE);
        r.add("app.seed-demo", () -> "false");
        r.add("app.storage-dir", storage::toString);
    }

    @Autowired
    Environment env;

    final HttpClient http = HttpClient.newHttpClient();
    final JsonMapper json = JsonMapper.builder().build();
    String admin, rep, slug, companyId, disputedId;
    final List<String> users = new ArrayList<>();

    record Res(int status, JsonNode body) {
        String error() {
            return body.path("error").asString();
        }
    }

    String url(String path) {
        return "http://localhost:" + env.getProperty("local.server.port") + path;
    }

    Res send(String method, String path, Object body, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url(path)))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return new Res(r.statusCode(), r.body().isEmpty() ? json.createObjectNode() : json.readTree(r.body()));
    }

    Res multipart(String method, String path, Map<String, String> fields, Map<String, byte[]> files, String token) throws Exception {
        String boundary = "----test" + UUID.randomUUID();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (var f : fields.entrySet())
            out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + f.getKey() + "\"\r\n\r\n" + f.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
        for (var f : files.entrySet()) {
            out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + f.getKey() + "\"; filename=\"" + f.getKey()
                    + ".pdf\"\r\nContent-Type: application/pdf\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(f.getValue());
            out.write("\r\n".getBytes(StandardCharsets.UTF_8));
        }
        out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest req = HttpRequest.newBuilder(URI.create(url(path)))
                .method(method, HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("Authorization", "Bearer " + token).build();
        HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
        return new Res(r.statusCode(), json.readTree(r.body()));
    }

    String login(String phone) throws Exception {
        Res code = send("POST", "/api/auth/code", Map.of("phone", phone), null);
        assertEquals(200, code.status());
        Res ok = send("POST", "/api/auth/verify", Map.of("phone", phone, "code", code.body().get("devCode").asString(), "token", code.body().get("token").asString()), null);
        assertEquals(200, ok.status(), ok.body().toString());
        return ok.body().get("accessToken").asString();
    }

    Map<String, Object> review(int stars, String pros) {
        Map<String, Integer> ratings = new LinkedHashMap<>();
        for (String k : List.of("payLevel", "payOnTime", "contractFairness", "workHours", "management", "growth", "safety"))
            ratings.put(k, k.equals("payLevel") ? stars : Math.max(1, stars - 2)); // шалгуур бүр өөр дундажтай байхаар
        return Map.of("ratings", ratings, "jobTitle", "Инженер", "employmentStatus", "CURRENT", "pros", pros,
                "cons", "Илүү цаг их байдаг, ачаалал өндөр.", "anonymous", true);
    }

    @Test
    @Order(1)
    @DisplayName("F-01 UC-02 Нэвтрэх: буруу код татгалзаж, зөв кодоор JWT олгоно; админ дугаарт ADMIN эрх")
    void login() throws Exception {
        Res code = send("POST", "/api/auth/code", Map.of("phone", "12345678"), null);
        assertEquals(400, code.status());
        code = send("POST", "/api/auth/code", Map.of("phone", ADMIN_PHONE), null);
        Res wrong = send("POST", "/api/auth/verify", Map.of("phone", ADMIN_PHONE, "code", "000000", "token", code.body().get("token").asString()), null);
        assertEquals(400, wrong.status());
        Res ok = send("POST", "/api/auth/verify", Map.of("phone", ADMIN_PHONE, "code", code.body().get("devCode").asString(), "token", code.body().get("token").asString()), null);
        assertEquals("ADMIN", ok.body().at("/user/role").asString());
        admin = ok.body().get("accessToken").asString();
        Res reuse = send("POST", "/api/auth/verify", Map.of("phone", ADMIN_PHONE, "code", code.body().get("devCode").asString(), "token", code.body().get("token").asString()), null);
        assertEquals(400, reuse.status(), "Нэг кодыг дахин ашиглах боломжгүй");
        for (int i = 0; i < 6; i++) users.add(login("8800000" + i));
    }

    @Test
    @Order(2)
    @DisplayName("F-02 Эрхийн хяналт: токенгүй 401, энгийн хэрэглэгч админ хэсэгт 403")
    void security() throws Exception {
        assertEquals(401, send("GET", "/api/admin/users", null, null).status());
        assertEquals(403, send("GET", "/api/admin/users", null, users.get(0)).status());
        assertEquals(200, send("GET", "/api/admin/users", null, admin).status());
    }

    @Test
    @Order(3)
    @DisplayName("F-03 UC-01/UC-03 Админ байгууллага нэмж, хайлт ба дэлгэрэнгүйд харагдана")
    void addAndSearchCompany() throws Exception {
        Res c = send("POST", "/api/admin/companies", Map.of("name", "Туршилт Софт ХХК", "industry", "Мэдээллийн технологи", "location", "Улаанбаатар"), admin);
        assertEquals(201, c.status(), c.body().toString());
        slug = c.body().get("slug").asString();
        companyId = c.body().get("id").asString();
        Res found = send("GET", "/api/companies?q=туршилт", null, null);
        assertEquals(1, found.body().size());
        Res detail = send("GET", "/api/companies/" + slug, null, null);
        assertFalse(detail.body().at("/breakdown/visible").asBoolean());
    }

    @Test
    @Order(4)
    @DisplayName("F-04 UC-04/UC-15 5 үнэлгээ хүрмэгц оноо харагдаж, шалгуур тус бүрийн дундаж тооцогдоно")
    void reviewsProduceScore() throws Exception {
        for (int i = 0; i < 4; i++)
            assertEquals("PUBLISHED", send("POST", "/api/companies/" + slug + "/reviews", review(4, "Хамт олон сайн, цалин цагтаа."), users.get(i)).body().get("status").asString());
        assertFalse(send("GET", "/api/companies/" + slug, null, null).body().at("/breakdown/visible").asBoolean());
        send("POST", "/api/companies/" + slug + "/reviews", review(5, "Хамт олон сайн, цалин цагтаа."), users.get(4));
        JsonNode b = send("GET", "/api/companies/" + slug, null, null).body().get("breakdown");
        assertTrue(b.get("visible").asBoolean());
        assertEquals(5, b.get("reviewCount").asInt());
        assertTrue(b.get("stars").asDouble() > 1 && b.get("stars").asDouble() < 5);
    }

    @Test
    @Order(5)
    @DisplayName("F-05 UC-04 Хувийн мэдээлэлтэй бичвэр DISPUTED болж оноонд тооцогдохгүй")
    void filterDisputes() throws Exception {
        double before = send("GET", "/api/companies/" + slug, null, null).body().at("/breakdown/stars").asDouble();
        Res r = send("POST", "/api/companies/" + slug + "/reviews", review(1, "Дарга руу 99112233 залгаад асуу."), users.get(5));
        assertEquals("DISPUTED", r.body().get("status").asString());
        disputedId = r.body().get("id").asString();
        assertEquals(before, send("GET", "/api/companies/" + slug, null, null).body().at("/breakdown/stars").asDouble(), 1e-9);
    }

    @Test
    @Order(6)
    @DisplayName("F-06 UC-04 Нэг байгууллагад жилд нэг үнэлгээ: дахин бичихэд өмнөхийг архивлана")
    void oneReviewPerYear() throws Exception {
        Res ctx = send("GET", "/api/companies/" + slug + "/contribution/review", null, users.get(0));
        assertFalse(ctx.body().get("thisYear").isNull());
        send("POST", "/api/companies/" + slug + "/reviews", review(2, "Дахин бичсэн үнэлгээ, өөрчлөлт гарсан."), users.get(0));
        JsonNode me = send("GET", "/api/me", null, users.get(0)).body();
        assertEquals(1, me.get("reviews").size());
        assertEquals(5, send("GET", "/api/companies/" + slug, null, null).body().at("/breakdown/reviewCount").asInt());
    }

    @Test
    @Order(7)
    @DisplayName("F-07 UC-13 Админ маргаантай мэдээллийг хүчингүй болгож, зохиогчийн эрхийг хаана")
    void moderateAndBlock() throws Exception {
        assertEquals(1, send("GET", "/api/admin/moderation", null, admin).body().get("reviews").size());
        Res m = send("POST", "/api/admin/moderation/review/" + disputedId, Map.of("decision", "block"), admin);
        assertEquals("Хүчингүй болгож, зохиогчийн эрхийг хаалаа.", m.body().get("message").asString());
        Res blocked = send("POST", "/api/companies/" + slug + "/salaries", Map.of("jobCategory", "Борлуулалт", "experience", "1–3 жил",
                "monthlySalary", 2_000_000, "contractType", "PERMANENT"), users.get(5));
        assertEquals(403, blocked.status(), "UC-16: эрх хаагдсан хэрэглэгч мэдээлэл оруулах боломжгүй");
    }

    @Test
    @Order(8)
    @DisplayName("F-08 UC-05 Цалингийн статистик 5-аас цөөн мэдээлэлтэй үед нуугдана")
    void salaryAnonymity() throws Exception {
        for (int i = 0; i < 5; i++) {
            Res s = send("POST", "/api/companies/" + slug + "/salaries", Map.of("jobCategory", "Борлуулалт", "experience", "1–3 жил",
                    "monthlySalary", 1_500_000 + i * 100_000, "contractType", "PERMANENT"), users.get(i));
            assertEquals(201, s.status(), s.body().toString());
            JsonNode stat = send("GET", "/api/companies/" + slug + "/salaries", null, null).body().at("/stats/0");
            assertEquals(i == 4, stat.get("visible").asBoolean());
        }
        assertEquals(1_700_000, send("GET", "/api/companies/" + slug + "/salaries", null, null).body().at("/stats/0/median").asInt());
        assertEquals(400, send("POST", "/api/companies/" + slug + "/salaries", Map.of("jobCategory", "Борлуулалт", "experience", "1–3 жил",
                "monthlySalary", 5_000, "contractType", "PERMANENT"), users.get(0)).status());
    }

    @Test
    @Order(9)
    @DisplayName("F-09 UC-09/UC-12 Байгууллагын хүсэлт: баримт, и-мэйл код, админ зөвшөөрөхөд төлөөлөгч болж баримт устна")
    void companyRequestFlow() throws Exception {
        rep = users.get(1);
        Map<String, String> form = new LinkedHashMap<>(Map.of("companyId", companyId, "registerNumber", "1234567",
                "officialEmail", "hr@gmail.com", "registryIssuedAt", LocalDate.now().minusDays(3).toString(), "authDocType", "ID_CARD"));
        Map<String, byte[]> docs = Map.of("registryDoc", "%PDF-1.4 test".getBytes(), "authDoc", "%PDF-1.4 test".getBytes());
        assertEquals(400, multipart("POST", "/api/business/requests", form, docs, rep).status(), "Хувийн и-мэйл хүлээн авахгүй");
        form.put("officialEmail", "hr@turshilt.mn");
        Res req = multipart("POST", "/api/business/requests", form, docs, rep);
        assertEquals(201, req.status(), req.body().toString());
        String id = req.body().get("requestId").asString();
        assertEquals(0, send("GET", "/api/admin/requests", null, admin).body().get("pending").size(), "Баталгаажаагүй хүсэлт админд харагдахгүй");
        send("POST", "/api/business/requests/" + id + "/verify", Map.of("code", req.body().get("devCode").asString(), "token", req.body().get("token").asString()), rep);
        assertEquals(1, send("GET", "/api/admin/requests", null, admin).body().get("pending").size());
        try (var files = Files.walk(storage.resolve("private"))) {
            assertEquals(2, files.filter(Files::isRegularFile).count());
        }
        Res d = send("POST", "/api/admin/requests/" + id + "/decision", Map.of("decision", "approve"), admin);
        assertEquals(200, d.status(), d.body().toString());
        try (var files = Files.walk(storage.resolve("private"))) {
            assertEquals(0, files.filter(Files::isRegularFile).count(), "Шийдвэрийн дараа баримт устах ёстой");
        }
        JsonNode user = send("GET", "/api/me/user", null, rep).body();
        assertEquals("COMPANY_REP", user.get("role").asString());
        assertTrue(send("GET", "/api/companies/" + slug, null, null).body().at("/company/isVerified").asBoolean());
    }

    @Test
    @Order(10)
    @DisplayName("F-10 UC-11 Төлөөлөгч үнэлгээнд хариу бичнэ; хувийн мэдээлэлтэй хариуг хүлээн авахгүй")
    void respond() throws Exception {
        JsonNode dash = send("GET", "/api/business", null, rep).body();
        String reviewId = dash.at("/reviews/0/id").asString();
        assertEquals(400, send("PUT", "/api/business/reviews/" + reviewId + "/response", Map.of("body", "hr@turshilt.mn хаягаар холбогдоно уу."), rep).status());
        assertEquals(200, send("PUT", "/api/business/reviews/" + reviewId + "/response", Map.of("body", "Санал хүсэлтэд баярлалаа."), rep).status());
        JsonNode reviews = send("GET", "/api/companies/" + slug + "/reviews", null, null).body().get("items");
        boolean found = false;
        for (JsonNode r : reviews) found |= r.path("response").path("body").asString("").equals("Санал хүсэлтэд баярлалаа.");
        assertTrue(found);
        assertEquals(403, send("GET", "/api/business", null, users.get(2)).status());
    }

    @Test
    @Order(11)
    @DisplayName("F-11 UC-14 Нийцгүй матриц (CR ≥ 0.1) хадгалагдахгүй, нийцтэй матрицаар бүх оноо дахин тооцогдоно")
    void criteriaWeights() throws Exception {
        double[][] bad = {
                {1, 9, 1 / 9.0, 1, 1, 1, 1}, {1 / 9.0, 1, 9, 1, 1, 1, 1}, {9, 1 / 9.0, 1, 1, 1, 1, 1},
                {1, 1, 1, 1, 1, 1, 1}, {1, 1, 1, 1, 1, 1, 1}, {1, 1, 1, 1, 1, 1, 1}, {1, 1, 1, 1, 1, 1, 1}};
        Res r = send("PUT", "/api/admin/criteria", Map.of("matrix", bad), admin);
        assertEquals(400, r.status());
        assertTrue(r.error().startsWith("Нийцлийн харьцаа CR"));
        double before = send("GET", "/api/companies/" + slug, null, null).body().at("/breakdown/stars").asDouble();
        double[][] payFirst = new double[7][7];
        for (int i = 0; i < 7; i++)
            for (int j = 0; j < 7; j++) payFirst[i][j] = i == j ? 1 : i == 0 ? 3 : j == 0 ? 1 / 3.0 : 1;
        Res ok = send("PUT", "/api/admin/criteria", Map.of("matrix", payFirst), admin);
        assertEquals(200, ok.status(), ok.body().toString());
        assertTrue(ok.body().get("cr").asDouble() < 0.1);
        assertEquals(1, ok.body().get("recalculated").asInt());
        assertNotEquals(before, send("GET", "/api/companies/" + slug, null, null).body().at("/breakdown/stars").asDouble(), 1e-6);
    }

    @Test
    @Order(12)
    @DisplayName("F-12 UC-08 Бүртгэл устгахад нэрээ харуулсан мэдээлэл нэрээ нууцалсан болж, статистикт үлдэнэ")
    void deleteAccount() throws Exception {
        String u = users.get(3);
        Res i = send("POST", "/api/companies/" + slug + "/interviews", Map.of("position", "Инженер", "stages", "Анкет, ярилцлага",
                "questions", "Өөрийгөө танилцуул.", "difficulty", 3, "result", "OFFER", "anonymous", false, "displayName", "Бат"), u);
        assertEquals(201, i.status(), i.body().toString());
        assertEquals("Бат", send("GET", "/api/companies/" + slug + "/interviews", null, null).body().at("/0/authorName").asString());
        assertEquals(400, send("POST", "/api/me/delete/code", Map.of("phone", "88000000"), u).status(), "Өөр хүний дугаар");
        Res code = send("POST", "/api/me/delete/code", Map.of("phone", "88000003"), u);
        assertEquals(204, send("POST", "/api/me/delete/confirm", Map.of("code", code.body().get("devCode").asString(), "token", code.body().get("token").asString()), u).status());
        JsonNode list = send("GET", "/api/companies/" + slug + "/interviews", null, null).body();
        assertEquals(1, list.size());
        assertTrue(list.at("/0/isAnonymous").asBoolean());
        assertTrue(list.at("/0/authorName").isNull());
        assertEquals(401, send("GET", "/api/me", null, u).status());
    }
}
