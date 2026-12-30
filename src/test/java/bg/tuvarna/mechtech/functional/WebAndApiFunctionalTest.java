package bg.tuvarna.mechtech.functional;

import bg.tuvarna.mechtech.AbstractIntegrationTest;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.repository.CustomerRepository;
import bg.tuvarna.mechtech.service.UserService;
import bg.tuvarna.mechtech.web.form.UserForm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Функционални тестове - HTTP заявки към целия апликейшън (MockMvc) с истинската
 * сигурност и база: вход, права по роли, формите от интерфейса и REST API-то.
 */
@AutoConfigureMockMvc
class WebAndApiFunctionalTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired UserService userService;
    @Autowired CustomerRepository customers;

    @BeforeEach
    void createStaff() {
        userService.createStaff(staff("maria", Role.RECEPTIONIST, null));
        userService.createStaff(staff("ivan", Role.MECHANIC, Specialization.BRAKES));
    }

    private static UserForm staff(String username, Role role, Specialization spec) {
        UserForm f = new UserForm();
        f.setUsername(username);
        f.setPassword("secret1");
        f.setFullName(username);
        f.setRole(role);
        f.setSpecialization(spec);
        f.setHourlyRate(new BigDecimal("40"));
        return f;
    }

    @Nested
    class Login {

        @Test
        void anonymousIsRedirectedToLogin() throws Exception {
            mvc.perform(get("/orders")).andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
        }

        @Test
        void loginPageIsPublic() throws Exception {
            mvc.perform(get("/login")).andExpect(status().isOk())
                    .andExpect(content().string(containsString("MechTech")));
        }

        @Test
        void correctPasswordLogsIn() throws Exception {
            mvc.perform(formLogin().user("maria").password("secret1"))
                    .andExpect(authenticated().withRoles("RECEPTIONIST"))
                    .andExpect(redirectedUrl("/"));
        }

        @Test
        void sessionIsKeptInTheDatabase() throws Exception {
            var cookie = mvc.perform(formLogin().user("maria").password("secret1"))
                    .andReturn().getResponse().getCookie("SESSION");
            assertThat(cookie).isNotNull();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM spring_session WHERE principal_name = 'maria'", Long.class))
                    .isPositive();
            mvc.perform(get("/orders").cookie(cookie)).andExpect(status().isOk());
        }

        @Test
        void wrongPasswordIsRejected() throws Exception {
            mvc.perform(formLogin().user("maria").password("wrong"))
                    .andExpect(unauthenticated())
                    .andExpect(redirectedUrl("/login?error"));
        }
    }

    @Nested
    class RoleAccess {

        @Test
        void mechanicCannotOpenAdminOrReports() throws Exception {
            mvc.perform(get("/admin/users").with(user("ivan").roles("MECHANIC"))).andExpect(status().isForbidden());
            mvc.perform(get("/reports/revenue").with(user("ivan").roles("MECHANIC"))).andExpect(status().isForbidden());
            mvc.perform(get("/customers").with(user("ivan").roles("MECHANIC"))).andExpect(status().isForbidden());
        }

        @Test
        void receptionistSeesReportsButNotAdmin() throws Exception {
            mvc.perform(get("/reports/revenue").with(user("maria").roles("RECEPTIONIST")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Натовареност на механиците")));
            mvc.perform(get("/admin/users").with(user("maria").roles("RECEPTIONIST"))).andExpect(status().isForbidden());
        }

        @Test
        void mechanicHomeRedirectsToOwnOrders() throws Exception {
            mvc.perform(get("/").with(user("ivan").roles("MECHANIC")))
                    .andExpect(redirectedUrl("/orders/my"));
            mvc.perform(get("/orders/my").with(user("ivan").roles("MECHANIC"))).andExpect(status().isOk());
        }
    }

    @Nested
    class Forms {

        @Test
        void receptionistRegistersCustomer() throws Exception {
            mvc.perform(post("/customers").with(user("maria").roles("RECEPTIONIST")).with(csrf())
                            .param("firstName", "Петър").param("lastName", "Петров").param("phone", "0888123456"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("/customers/*/cars/new"));
            assertThat(customers.findAll()).singleElement()
                    .satisfies(c -> assertThat(c.getFullName()).isEqualTo("Петър Петров"));
        }

        @Test
        void invalidFormShowsErrors() throws Exception {
            mvc.perform(post("/customers").with(user("maria").roles("RECEPTIONIST")).with(csrf())
                            .param("firstName", "").param("lastName", "X").param("phone", "abc"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Невалиден телефонен номер")));
            assertThat(customers.count()).isZero();
        }

        @Test
        void postWithoutCsrfIsRejected() throws Exception {
            mvc.perform(post("/customers").with(user("maria").roles("RECEPTIONIST"))
                    .param("firstName", "A").param("lastName", "B").param("phone", "0888123456"))
                    .andExpect(status().isForbidden());
        }

        @Test
        void adminCreatesMechanic() throws Exception {
            mvc.perform(post("/admin/users").with(user("admin").roles("ADMIN")).with(csrf())
                            .param("role", "MECHANIC").param("username", "petko").param("password", "secret1")
                            .param("fullName", "Петко").param("specialization", "ENGINE")
                            .param("hourlyRate", "50").param("maxActiveOrders", "3"))
                    .andExpect(redirectedUrl("/admin/users"));
            mvc.perform(get("/mechanics").with(user("admin").roles("ADMIN")))
                    .andExpect(content().string(containsString("Петко")));
        }
    }

    @Nested
    class Pages {

        @Test
        void navigationDependsOnRoleAndMarksCurrentSection() throws Exception {
            String admin = html("/customers", "admin", "ADMIN");
            assertThat(StringUtils.countOccurrencesOf(admin, "class=\"dropdown-item")).isEqualTo(5);
            assertThat(admin).contains("class=\"nav-link dropdown-toggle active\"")
                    .contains("class=\"dropdown-item active\" href=\"/customers\"");

            String reception = html("/orders", "maria", "RECEPTIONIST");
            assertThat(StringUtils.countOccurrencesOf(reception, "class=\"dropdown-item")).isEqualTo(3);
            assertThat(reception).contains("class=\"nav-link active\" href=\"/orders\"").doesNotContain("/admin/users");

            String mechanic = html("/mechanics/me", "ivan", "MECHANIC");
            assertThat(mechanic).doesNotContain("dropdown-item")
                    .contains("class=\"nav-link active\" href=\"/mechanics/me\"");
        }

        @Test
        void orderPageShowsEuroAndProgressForEveryStatus() throws Exception {
            jdbc.update("INSERT INTO customer (id, first_name, last_name, phone) VALUES (1, 'Петър', 'Петров', '0888123456')");
            jdbc.update("INSERT INTO car (id, owner_id, license_plate, make, model) VALUES (1, 1, 'B1234AB', 'VW', 'Golf')");
            jdbc.update("""
                    INSERT INTO repair_order (id, car_id, mileage, problem_description, priority, status, required_specialization, due_date, total_amount)
                    VALUES (1, 1, 1000, 'Скърцат спирачки', 'NORMAL', 'NEW', 'BRAKES', now(), 43.72)
                    """);
            for (OrderStatus s : OrderStatus.values()) {
                jdbc.update("UPDATE repair_order SET status = ? WHERE id = 1", s.name());
                String page = html("/orders/1", "maria", "RECEPTIONIST");
                assertThat(StringUtils.countOccurrencesOf(page, "aria-current=\"step\"")).as(s.name())
                        .isEqualTo(s == OrderStatus.CANCELLED ? 0 : 1);
                assertThat(page).containsPattern("43[.,]72 €");
            }
            for (String page : new String[]{"/", "/orders", "/cars", "/cars/1", "/customers/1", "/mechanics", "/parts",
                    "/reports/orders", "/reports/car-history?carId=1", "/reports/parts", "/reports/revenue"}) {
                assertThat(html(page, "maria", "RECEPTIONIST")).as(page).doesNotContain(" лв");
            }
        }

        private String html(String page, String username, String role) throws Exception {
            return mvc.perform(get(page).with(user(username).roles(role))).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
        }
    }

    @Nested
    class RestApi {

        @Test
        void requiresAuthentication() throws Exception {
            mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        }

        @Test
        void basicAuthWorksAndRolesAreChecked() throws Exception {
            mvc.perform(get("/api/orders").with(httpBasic("maria", "secret1")))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
            mvc.perform(get("/api/orders").with(httpBasic("ivan", "secret1"))).andExpect(status().isForbidden());
        }

        @Test
        void createOrderThroughApi() throws Exception {
            jdbc.update("insert into customer(first_name, last_name, phone) values ('Иван','Петров','0888')");
            jdbc.update("insert into car(owner_id, license_plate, make, model, current_mileage) values (1, 'B0001AA', 'Opel', 'Astra', 1000)");

            mvc.perform(post("/api/orders").with(httpBasic("maria", "secret1"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"carId":1,"mileage":1500,"problemDescription":"Скърцат спирачките",
                                     "priority":"HIGH","requiredSpecialization":"BRAKES"}"""))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("ASSIGNED"))
                    .andExpect(jsonPath("$.mechanic").value("ivan"));
        }

        @Test
        void businessErrorsReturnProblemJson() throws Exception {
            jdbc.update("insert into customer(first_name, last_name, phone) values ('Иван','Петров','0888')");
            jdbc.update("insert into car(owner_id, license_plate, make, model, current_mileage) values (1, 'B0001AA', 'Opel', 'Astra', 1000)");

            mvc.perform(post("/api/orders").with(httpBasic("maria", "secret1"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"carId\":1,\"mileage\":5,\"problemDescription\":\"x\",\"priority\":\"LOW\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Невалидна операция"));
            mvc.perform(get("/api/orders/999").with(httpBasic("maria", "secret1")))
                    .andExpect(status().isNotFound());
        }

        @Test
        void aiAssistantFallsBackWhenModelIsDisabled() throws Exception {
            mvc.perform(post("/api/ai/diagnose").with(httpBasic("maria", "secret1"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"problemDescription\":\"Скърцат спирачките при спиране\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.specialization").value("BRAKES"))
                    .andExpect(jsonPath("$.source").value("fallback"));
        }

        @Test
        void metricsAreOnlyForAdmin() throws Exception {
            mvc.perform(get("/actuator/health")).andExpect(status().isOk());
            mvc.perform(get("/actuator/metrics").with(httpBasic("maria", "secret1"))).andExpect(status().isForbidden());
            mvc.perform(get("/actuator/metrics").with(httpBasic("admin", "admin123"))).andExpect(status().isOk());
        }

        @Test
        void everyResponseHasRequestId() throws Exception {
            mvc.perform(get("/login").header("X-Request-Id", "abc-1")).andExpect(header().string("X-Request-Id", "abc-1"));
            mvc.perform(get("/login").header("X-Request-Id", "лош номер"))
                    .andExpect(header().string("X-Request-Id", org.hamcrest.Matchers.matchesPattern("[0-9a-f-]{36}")));
        }

        @Test
        void apiDocumentationIsPublic() throws Exception {
            mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                    .andExpect(content().string(containsString("MechTech")));
        }
    }
}
