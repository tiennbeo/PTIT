package vn.pims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.pims.exception.ApiError;
import vn.pims.model.Actor;
import vn.pims.util.Maps;
import vn.pims.service.AuthService;
import vn.pims.service.ProjectService;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PimsIntegrationTest {

    static final EmbeddedPostgres PG = start();
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    TestDb db;
    @Autowired
    ProjectService projects;
    @Autowired
    AuthService auth;

    static EmbeddedPostgres start() {
        try {
            return EmbeddedPostgres.builder()
                    .setPort(0)
                    .setServerConfig("unix_socket_directories", "")
                    .start();
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", () -> PG.getJdbcUrl("postgres", "postgres"));
        r.add("spring.datasource.username", () -> "postgres");
        r.add("spring.datasource.password", () -> "");
        r.add("app.jwt-secret", () ->
                "integration-test-only-secret-at-least-32-characters"
        );
        r.add("app.demo-seed", () -> true);
    }

    String token(String user) throws Exception {
        return node(
                mvc
                        .perform(
                                post("/api/v1/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                json.writeValueAsString(
                                                        Maps.params("username", user, "password", "Demo@12345")
                                                )
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        )
                .get("accessToken")
                .asText();
    }

    JsonNode node(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    MockHttpServletRequestBuilder signed(
            MockHttpServletRequestBuilder b,
            String t
    ) {
        return b.header("Authorization", "Bearer " + t);
    }

    long user(String name) {
        return Maps.id(
                db.one("SELECT id FROM users WHERE username=:u", Maps.params("u", name)),
                "id"
        );
    }

    long freshProject(String suffix) throws Exception {
        long c = Maps.id(
                db.one(
                        "SELECT id FROM customers WHERE department_id=1 ORDER BY id LIMIT 1",
                        Collections.emptyMap()
                ),
                "id"
        );
        return node(
                mvc
                        .perform(
                                signed(post("/api/v1/projects"), token("lead1"))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                json.writeValueAsString(
                                                        Maps.params(
                                                                "name",
                                                                "Integration " + suffix,
                                                                "customer_id",
                                                                c,
                                                                "start_date",
                                                                "2026-01-01",
                                                                "due_date",
                                                                "2026-12-31",
                                                                "priority",
                                                                "MEDIUM"
                                                        )
                                                )
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        )
                .get("id")
                .asLong();
    }

    JsonNode details(String token, long id) throws Exception {
        return node(
                mvc
                        .perform(signed(get("/api/v1/projects/" + id), token))
                        .andExpect(status().isOk())
                        .andReturn()
        ).get("project");
    }

    void postOk(String path, String t, Map<String, Object> b) throws Exception {
        mvc
                .perform(
                        signed(post("/api/v1" + path), t)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsString(b))
                )
                .andExpect(status().isOk());
    }

    @Test
    @Order(1)
    void migrationsAndRoleScopeAreRealPostgres() throws Exception {
        assertEquals(
                2,
                db.count("SELECT count(*) FROM departments", Collections.emptyMap())
        );
        String leader = token("leader1");
        JsonNode rows = node(
                mvc
                        .perform(signed(get("/api/v1/projects?size=100"), leader))
                        .andExpect(status().isOk())
                        .andReturn()
        ).get("items");
        assertTrue(rows.size() > 0);
        for (JsonNode r : rows) assertEquals(1, r.get("department_id").asInt());
        long foreign = Maps.id(
                db.one(
                        "SELECT id FROM projects WHERE department_id=2 AND deleted_at IS NULL LIMIT 1",
                        Collections.emptyMap()
                ),
                "id"
        );
        mvc
                .perform(signed(get("/api/v1/projects/" + foreign), leader))
                .andExpect(status().isNotFound());
        mvc
                .perform(signed(get("/api/v1/users"), token("nv1")))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(2)
    void employeeCannotReadOthersOrChangeMetadata() throws Exception {
        String nv = token("nv1");
        long foreign = Maps.id(
                db.one(
                        "SELECT id FROM projects WHERE assignee_id=:u AND deleted_at IS NULL LIMIT 1",
                        Maps.params("u", user("nv2"))
                ),
                "id"
        );
        mvc
                .perform(signed(get("/api/v1/projects/" + foreign), nv))
                .andExpect(status().isNotFound());
        mvc
                .perform(
                        signed(post("/api/v1/projects"), nv)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(3)
    void completeWorkflowWithVersionConflictAndSoftDelete() throws Exception {
        long id = freshProject("workflow");
        String lead = token("lead1"), nv = token("nv1");
        postOk(
                "/projects/" + id + "/assign",
                lead,
                Maps.params("version", 0, "assignee_id", user("nv1"))
        );
        JsonNode p = details(nv, id);
        postOk(
                "/projects/" + id + "/progress",
                nv,
                Maps.params(
                        "version",
                        p.get("version").asLong(),
                        "progress",
                        45,
                        "content",
                        "Đã hoàn thành giao diện"
                )
        );
        mvc
                .perform(
                        signed(post("/api/v1/projects/" + id + "/progress"), nv)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        json.writeValueAsString(
                                                Maps.params(
                                                        "version",
                                                        p.get("version").asLong(),
                                                        "progress",
                                                        60,
                                                        "content",
                                                        "Stale update"
                                                )
                                        )
                                )
                )
                .andExpect(status().isConflict());
        p = details(nv, id);
        postOk(
                "/projects/" + id + "/progress",
                nv,
                Maps.params(
                        "version",
                        p.get("version").asLong(),
                        "progress",
                        100,
                        "content",
                        "Chờ kiểm tra"
                )
        );
        assertEquals("PENDING_REVIEW", details(lead, id).get("status").asText());
        p = details(lead, id);
        postOk(
                "/projects/" + id + "/review",
                lead,
                Maps.params(
                        "version",
                        p.get("version").asLong(),
                        "accepted",
                        true,
                        "content",
                        "Đạt yêu cầu"
                )
        );
        assertEquals("COMPLETED", details(nv, id).get("status").asText());
        long request = node(
                mvc
                        .perform(
                                signed(post("/api/v1/projects/" + id + "/delete-requests"), nv)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"reason\":\"Dự án kiểm thử trùng\"}")
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        )
                .get("id")
                .asLong();
        mvc
                .perform(
                        signed(post("/api/v1/projects/" + id + "/delete-requests"), nv)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"reason\":\"Duplicate\"}")
                )
                .andExpect(status().isConflict());
        postOk(
                "/delete-requests/" + request + "/decision",
                lead,
                Maps.params("accepted", true, "review_note", "Đồng ý")
        );
        mvc
                .perform(
                        signed(post("/api/v1/delete-requests/" + request + "/decision"), lead)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"accepted\":true}")
                )
                .andExpect(status().isConflict());
        mvc
                .perform(signed(get("/api/v1/projects/" + id), lead))
                .andExpect(status().isNotFound());
        assertEquals(
                3,
                db.count(
                        "SELECT count(*) FROM project_progress_updates WHERE project_id=:id",
                        Maps.params("id", id)
                )
        );
        JsonNode report = node(
                mvc
                        .perform(signed(get("/api/v1/reports?q=Integration%20workflow"), lead))
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(0, report.get("total").asInt());
    }

    @Test
    @Order(4)
    void refreshRotationAndLogout() throws Exception {
        MvcResult login = mvc
                .perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"username\":\"nv1\",\"password\":\"Demo@12345\"}")
                )
                .andExpect(status().isOk())
                .andReturn();
        String raw = login
                .getResponse()
                .getHeader("Set-Cookie")
                .split(";", 2)[0].split("=", 2)[1];
        javax.servlet.http.Cookie cookie = new javax.servlet.http.Cookie(
                "pims_refresh",
                raw
        );
        mvc
                .perform(post("/api/v1/auth/refresh").cookie(cookie))
                .andExpect(status().isForbidden());
        MvcResult refresh = mvc
                .perform(
                        post("/api/v1/auth/refresh").header("X-PIMs", "web").cookie(cookie)
                )
                .andExpect(status().isOk())
                .andReturn();
        mvc
                .perform(
                        post("/api/v1/auth/refresh").header("X-PIMs", "web").cookie(cookie)
                )
                .andExpect(status().isUnauthorized());
        String rotated = refresh
                .getResponse()
                .getHeader("Set-Cookie")
                .split(";", 2)[0].split("=", 2)[1];
        cookie = new javax.servlet.http.Cookie("pims_refresh", rotated);
        mvc
                .perform(
                        post("/api/v1/auth/logout").header("X-PIMs", "web").cookie(cookie)
                )
                .andExpect(status().isOk());
        mvc
                .perform(
                        post("/api/v1/auth/refresh").header("X-PIMs", "web").cookie(cookie)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(5)
    void permissionChangeAndLockInvalidateImmediately() throws Exception {
        String nv = token("nv8");
        mvc.perform(signed(get("/api/v1/projects"), nv)).andExpect(status().isOk());
        db.update(
                "UPDATE users SET active=false WHERE id=:id",
                Maps.params("id", user("nv8"))
        );
        mvc
                .perform(signed(get("/api/v1/projects"), nv))
                .andExpect(status().isUnauthorized());
        db.update(
                "UPDATE users SET active=true WHERE id=:id",
                Maps.params("id", user("nv8"))
        );
        String admin = token("admin");
        mvc
                .perform(signed(get("/api/v1/reports"), admin))
                .andExpect(status().isForbidden());
        db.update(
                "INSERT INTO role_permissions(role,permission) VALUES('ADMIN','REPORT_VIEW')",
                Collections.emptyMap()
        );
        mvc
                .perform(signed(get("/api/v1/reports"), admin))
                .andExpect(status().isOk());
        db.update(
                "DELETE FROM role_permissions WHERE role='ADMIN' AND permission='REPORT_VIEW'",
                Collections.emptyMap()
        );
    }

    @Test
    @Order(6)
    void reportExportAndUnauthorizedMutation() throws Exception {
        MvcResult r = mvc
                .perform(signed(get("/api/v1/reports/excel"), token("leader1")))
                .andExpect(status().isOk())
                .andReturn();
        byte[] bytes = r.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 1000);
        assertEquals('P', bytes[0]);
        assertEquals('K', bytes[1]);
        mvc
                .perform(
                        signed(post("/api/v1/delete-requests/1/decision"), token("nv1"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"accepted\":true}")
                )
                .andExpect(status().isForbidden());
        mvc
                .perform(
                        signed(get("/api/v1/projects?sort=password_hash"), token("lead1"))
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    @Order(7)
    void simultaneousDeleteApprovalsHaveOneWinner() throws Exception {
        long id = freshProject("concurrent");
        Actor lead = auth.actor(user("lead1")), nv = auth.actor(user("nv1"));
        projects.assign(lead, id, Maps.params("version", 0, "assignee_id", nv.id));
        Map<?, ?> request = (Map<?, ?>) projects.requestDelete(
                nv,
                id,
                Maps.params("reason", "Concurrency test")
        );
        long rid = ((Number) request.get("id")).longValue();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        Callable<Boolean> attempt = () -> {
            latch.await();
            try {
                projects.decide(
                        lead,
                        rid,
                        Maps.params("accepted", true, "review_note", "Approved")
                );
                return true;
            } catch (ApiError e) {
                assertEquals(409, e.status);
                return false;
            }
        };
        Future<Boolean> a = pool.submit(attempt), b = pool.submit(attempt);
        latch.countDown();
        assertNotEquals(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        pool.shutdownNow();
        assertEquals(
                1,
                db.count(
                        "SELECT count(*) FROM audit_logs WHERE action='APPROVE_DELETE' AND entity_id=:id",
                        Maps.params("id", id)
                )
        );
    }
}
