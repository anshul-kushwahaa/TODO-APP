package com.todoapp;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class TodoApiIntegrationTests {

    @Autowired
    MockMvc mvc;

    // ---------- helpers ----------

    private String register(String username) throws Exception {
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String newUser() throws Exception {
        return register("u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
    }

    private ResultActions create(String token, String json) throws Exception {
        return mvc.perform(post("/api/todos").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long createId(String token, String json) throws Exception {
        String body = create(token, json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    // ---------- auth ----------

    @Test
    void requestsWithoutTokenAreRejected() throws Exception {
        mvc.perform(get("/api/todos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/todos").header("Authorization", "Bearer garbage"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerLoginAndDuplicateUsername() throws Exception {
        String name = "dup" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        register(name);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + name.toUpperCase() + "\",\"password\":\"password123\"}"))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + name + "\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + name + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationIsValidated() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    // ---------- todo CRUD ----------

    @Test
    void createReadUpdateDelete() throws Exception {
        String token = newUser();
        String due = LocalDate.now().plusDays(3).toString();
        long id = createId(token, "{\"title\":\"  Write tests \",\"priority\":\"HIGH\","
                + "\"dueDate\":\"" + due + "\",\"category\":\"Work\"}");

        mvc.perform(get("/api/todos/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Write tests"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.dueDate").value(due))
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.overdue").value(false));

        // PATCH only completed: other fields untouched, completedAt set
        mvc.perform(patch("/api/todos/" + id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.completedAt").isNotEmpty())
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.category").value("Work"));

        // PUT replaces everything (dueDate cleared)
        mvc.perform(put("/api/todos/" + id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Renamed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.dueDate").doesNotExist())
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.completedAt").doesNotExist());

        mvc.perform(delete("/api/todos/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/todos/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        String token = newUser();
        create(token, "{\"title\":\"   \"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());
        create(token, "{\"title\":\"x\",\"priority\":\"URGENT\"}").andExpect(status().isBadRequest());
        create(token, "{\"title\":\"x\",\"dueDate\":\"not-a-date\"}").andExpect(status().isBadRequest());
    }

    @Test
    void usersCannotSeeOrModifyEachOthersTodos() throws Exception {
        String alice = newUser();
        String bob = newUser();
        long id = createId(alice, "{\"title\":\"Alice's secret\"}");

        mvc.perform(get("/api/todos/" + id).header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/todos/" + id).header("Authorization", "Bearer " + bob)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/todos/" + id).header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/todos").header("Authorization", "Bearer " + bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    // ---------- list / filters / stats ----------

    @Test
    void filteringSearchSortingAndPagination() throws Exception {
        String token = newUser();
        String yesterday = LocalDate.now().minusDays(1).toString();
        createId(token, "{\"title\":\"Pay rent\",\"priority\":\"HIGH\",\"category\":\"Home\",\"dueDate\":\"" + yesterday + "\"}");
        createId(token, "{\"title\":\"Buy milk\",\"priority\":\"LOW\",\"category\":\"Home\"}");
        long done = createId(token, "{\"title\":\"Ship feature\",\"priority\":\"HIGH\",\"category\":\"Work\"}");
        mvc.perform(patch("/api/todos/" + done).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"));

        String auth = "Bearer " + token;
        mvc.perform(get("/api/todos").header("Authorization", auth))
                .andExpect(jsonPath("$.totalItems").value(3));
        mvc.perform(get("/api/todos?completed=true").header("Authorization", auth))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Ship feature"));
        mvc.perform(get("/api/todos?priority=HIGH&completed=false").header("Authorization", auth))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Pay rent"))
                .andExpect(jsonPath("$.items[0].overdue").value(true));
        mvc.perform(get("/api/todos?overdue=true").header("Authorization", auth))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/todos?category=home").header("Authorization", auth))
                .andExpect(jsonPath("$.totalItems").value(2));
        mvc.perform(get("/api/todos?q=MILK").header("Authorization", auth))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Buy milk"));
        mvc.perform(get("/api/todos?sortBy=title&dir=asc").header("Authorization", auth))
                .andExpect(jsonPath("$.items[0].title").value("Buy milk"));
        mvc.perform(get("/api/todos?size=2&page=1").header("Authorization", auth))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/todos/categories").header("Authorization", auth))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0]").value("Home"));
    }

    @Test
    void statsReflectTodoState() throws Exception {
        String token = newUser();
        String today = LocalDate.now().toString();
        String yesterday = LocalDate.now().minusDays(1).toString();
        createId(token, "{\"title\":\"a\",\"priority\":\"HIGH\",\"dueDate\":\"" + today + "\"}");
        createId(token, "{\"title\":\"b\",\"dueDate\":\"" + yesterday + "\"}");
        createId(token, "{\"title\":\"c\",\"completed\":true}");
        createId(token, "{\"title\":\"d\",\"completed\":true}");

        mvc.perform(get("/api/todos/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.completed").value(2))
                .andExpect(jsonPath("$.open").value(2))
                .andExpect(jsonPath("$.overdue").value(1))
                .andExpect(jsonPath("$.dueToday").value(1))
                .andExpect(jsonPath("$.highPriorityOpen").value(1))
                .andExpect(jsonPath("$.completionRate").value(50));
    }

    @Test
    void dueDateRangeFilterAndUpcomingStat() throws Exception {
        String token = newUser();
        String auth = "Bearer " + token;
        LocalDate today = LocalDate.now();
        createId(token, "{\"title\":\"today\",\"dueDate\":\"" + today + "\"}");
        createId(token, "{\"title\":\"in3\",\"dueDate\":\"" + today.plusDays(3) + "\"}");
        createId(token, "{\"title\":\"in30\",\"dueDate\":\"" + today.plusDays(30) + "\"}");
        createId(token, "{\"title\":\"nodue\"}");

        mvc.perform(get("/api/todos?dueFrom=" + today + "&dueTo=" + today).header("Authorization", auth))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].title").value("today"));
        mvc.perform(get("/api/todos?dueFrom=" + today.plusDays(1) + "&dueTo=" + today.plusDays(7))
                        .header("Authorization", auth))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].title").value("in3"));
        mvc.perform(get("/api/todos/stats").header("Authorization", auth))
                .andExpect(jsonPath("$.upcoming").value(1))
                .andExpect(jsonPath("$.mediumPriorityOpen").value(4));
    }

    @Test
    void activityIsZeroFilledAndCountsToday() throws Exception {
        String token = newUser();
        String auth = "Bearer " + token;
        long id = createId(token, "{\"title\":\"x\"}");
        mvc.perform(patch("/api/todos/" + id).header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"));

        mvc.perform(get("/api/todos/activity?days=7").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].created").value(0))
                .andExpect(jsonPath("$[6].date").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$[6].created").value(1))
                .andExpect(jsonPath("$[6].completed").value(1));
    }

    @Test
    void clearCompletedOnlyRemovesOwnCompletedTodos() throws Exception {
        String alice = newUser();
        String bob = newUser();
        createId(alice, "{\"title\":\"done1\",\"completed\":true}");
        createId(alice, "{\"title\":\"done2\",\"completed\":true}");
        createId(alice, "{\"title\":\"open\"}");
        createId(bob, "{\"title\":\"bob done\",\"completed\":true}");

        mvc.perform(delete("/api/todos/completed").header("Authorization", "Bearer " + alice))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deleted").value(2));
        mvc.perform(get("/api/todos").header("Authorization", "Bearer " + alice))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/todos").header("Authorization", "Bearer " + bob))
                .andExpect(jsonPath("$.totalItems").value(1));
    }
}
