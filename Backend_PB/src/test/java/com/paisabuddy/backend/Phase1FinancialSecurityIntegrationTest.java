package com.paisabuddy.backend;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Date;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.GoalContributionRepository;
import com.paisabuddy.backend.repository.GoalRepository;
import com.paisabuddy.backend.repository.BudgetRepository;
import com.paisabuddy.backend.repository.ReservedRepository;
import com.paisabuddy.backend.repository.TransactionRepository;
import com.paisabuddy.backend.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {"debug=false", "logging.level.root=ERROR", "spring.jpa.show-sql=false"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase1FinancialSecurityIntegrationTest {

    private static final String SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String PASSWORD = "test-password-123";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private TransactionRepository transactionRepository;
    @Autowired private ReservedRepository reservedRepository;
    @Autowired private GoalRepository goalRepository;
    @Autowired private BudgetRepository budgetRepository;
    @Autowired private GoalContributionRepository contributionRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String token;
    private Long userId;
    private String email;

    @BeforeEach
    void setUp() throws Exception {
        budgetRepository.deleteAll();
        reservedRepository.deleteAll();
        transactionRepository.deleteAll();
        contributionRepository.deleteAll();
        goalRepository.deleteAll();
        userRepository.deleteAll();
        email = "asha.phase1@example.in";
        JsonNode registered = register("Asha", email, "1000.00");
        userId = registered.get("id").asLong();
        token = login(email, PASSWORD);
    }

    @Test
    void registrationLoginAndProfileNeverExposePasswordHash() throws Exception {
        User stored = userRepository.findById(userId).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(stored.getPassword()).isNotEqualTo(PASSWORD);
        org.assertj.core.api.Assertions.assertThat(passwordEncoder.matches(PASSWORD, stored.getPassword())).isTrue();

        mvc.perform(get("/api/users/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.password").doesNotExist());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"incorrect-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jwtIsRequiredAndExpiredOrInvalidTokensAreRejected() throws Exception {
        mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dashboard").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());

        String expired = Jwts.builder().setSubject(email)
                .setExpiration(new Date(System.currentTimeMillis() - 5_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)), SignatureAlgorithm.HS256)
                .compact();
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(expired)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void transactionsAreValidatedOwnedAndCreditsKeepTheirExistingMeaning() throws Exception {
        createDebit(token, "100.00", "Food", "Lunch").andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DEBIT"));
        createCredit(token, "50.00", "Bonus").andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("CREDIT"));
        createCredit(token, "200.00", "Salary").andExpect(status().isCreated());

        mvc.perform(get("/api/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalance").value(1050.00))
                .andExpect(jsonPath("$.totalSpent").value(100.00))
                .andExpect(jsonPath("$.monthlyIncome").value(1050.00))
                .andExpect(jsonPath("$.availableBalance").value(950.00))
                .andExpect(jsonPath("$.monthlySavings").value(950.00))
                .andExpect(jsonPath("$.spendable").value(950.00));
        mvc.perform(get("/api/transaction").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));

        String otherToken = registerAndLogin("Bina", "bina.phase1@example.in", "1000.00");
        createDebit(otherToken, "25.00", "Travel", "Bus").andExpect(status().isCreated());
        mvc.perform(get("/api/transaction").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void incomeAndExpenseEntriesCanBeFilteredUpdatedAndDeletedWithoutCrossUserAccess() throws Exception {
        MvcResult creditResult = createCredit(token, "80.00", "Freelance").andExpect(status().isCreated()).andReturn();
        long creditId = objectMapper.readTree(creditResult.getResponse().getContentAsString()).get("id").asLong();
        createDebit(token, "25.00", "Food", "Lunch").andExpect(status().isCreated());

        mvc.perform(get("/api/transaction").param("type", "CREDIT").param("category", "freelance")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/transaction").param("type", "CREDIT")
                        .param("from", LocalDate.now().toString()).param("to", LocalDate.now().toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/transaction").param("from", LocalDate.now().plusDays(1).toString())
                        .param("to", LocalDate.now().toString()).header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/transaction/{id}", creditId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":\"95.50\",\"category\":\"Business\",\"description\":\"Client invoice\",\"date\":\"" + LocalDate.now() + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(95.50))
                .andExpect(jsonPath("$.category").value("Business"));

        mvc.perform(get("/api/transaction").param("search", "invoice").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        String otherToken = registerAndLogin("Bina", "bina.transaction@example.in", "1000.00");
        mvc.perform(delete("/api/transaction/{id}", creditId).header("Authorization", bearer(otherToken)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/transaction/{id}", creditId).header("Authorization", bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":\"1.00\",\"category\":\"Other\",\"description\":\"No access\",\"date\":\"" + LocalDate.now() + "\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/transaction/{id}", creditId).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/transaction").param("type", "CREDIT").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void expenseUpdateCannotIncreaseCurrentMonthSpendingPastAvailableBalance() throws Exception {
        MvcResult result = createDebit(token, "50.00", "Food", "Lunch")
                .andExpect(status().isCreated()).andReturn();
        long id = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(put("/api/transaction/{id}", id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":\"1100.00\",\"category\":\"Food\",\"description\":\"Corrected lunch\",\"date\":\"" + LocalDate.now() + "\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/transaction/{id}", id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":\"60.00\",\"category\":\"Food\",\"description\":\"Corrected lunch\",\"date\":\"" + LocalDate.now() + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(60.00));
    }

    @Test
    void budgetsUpsertUniquelyAndReportCategoryAndOverallUtilization() throws Exception {
        createDebit(token, "120.00", "Food", "Groceries").andExpect(status().isCreated());
        createDebit(token, "30.00", "Transit", "Bus").andExpect(status().isCreated());
        String month = java.time.YearMonth.now().toString();

        MvcResult overall = mvc.perform(put("/api/budgets").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\":\"" + month + "\",\"amount\":\"200.00\"}"))
                .andExpect(status().isOk()).andReturn();
        long overallId = objectMapper.readTree(overall.getResponse().getContentAsString()).get("id").asLong();
        MvcResult updated = mvc.perform(put("/api/budgets").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\":\"" + month + "\",\"amount\":\"140.00\"}"))
                .andExpect(status().isOk()).andReturn();
        org.assertj.core.api.Assertions.assertThat(objectMapper.readTree(updated.getResponse().getContentAsString())
                .get("id").asLong()).isEqualTo(overallId);

        MvcResult categoryBudget = mvc.perform(put("/api/budgets").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\":\"" + month + "\",\"category\":\"Food\",\"amount\":\"100.00\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.spent").value(120.00))
                .andExpect(jsonPath("$.overspent").value(true)).andReturn();
        long categoryBudgetId = objectMapper.readTree(categoryBudget.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(put("/api/budgets").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\":\"" + month + "\",\"category\":\"food\",\"amount\":\"100.00\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(categoryBudgetId))
                .andExpect(jsonPath("$.category").value("Food"));
        mvc.perform(get("/api/budgets").param("month", month).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.budgetAllocated").value(140.00))
                .andExpect(jsonPath("$.budgetSpent").value(150.00))
                .andExpect(jsonPath("$.budgetOverspent").value(true));
        String otherToken = registerAndLogin("Bina", "bina.budget@example.in", "1000.00");
        mvc.perform(get("/api/budgets").param("month", month).header("Authorization", bearer(otherToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(delete("/api/budgets/{id}", overallId).header("Authorization", bearer(otherToken)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/budgets").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\":\"" + month + "\",\"amount\":\"-2.00\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recurringReservedRowsAreGeneratedAndMoneyInsightsAreRuleBased() throws Exception {
        java.time.YearMonth month = java.time.YearMonth.now();
        LocalDate start = month.atDay(1);
        LocalDate end = month.plusMonths(2).atDay(1);
        String body = "{\"title\":\"Phone plan\",\"amount\":\"25.00\",\"frequency\":\"MONTHLY\","
                + "\"paymentDate\":\"" + start + "\",\"startDate\":\"" + start
                + "\",\"endDate\":\"" + end + "\"}";
        mvc.perform(post("/api/reserved").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[1].parentId").isNotEmpty());

        mvc.perform(post("/api/reserved").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(reservedJson("Internet bill", "20.00")))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/dashboard/insights").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code == 'UPCOMING_RESERVED_PAYMENTS')]").exists());
        mvc.perform(get("/api/dashboard/analytics").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.monthlyTrends", hasSize(6)))
                .andExpect(jsonPath("$.categoryExpenses").isArray());
    }

    @Test
    void userSuppliedIdsCannotAccessAnotherUsersRecords() throws Exception {
        String otherToken = registerAndLogin("Bina", "bina.phase1@example.in", "1000.00");
        long otherId = userRepository.findByEmailIgnoreCase("bina.phase1@example.in").orElseThrow().getId();

        mvc.perform(get("/api/users/{id}", otherId).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/users/{id}/income", otherId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("5000.00"))
                .andExpect(status().isForbidden());

        MvcResult goalResult = mvc.perform(post("/api/goals").header("Authorization", bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Bina goal\",\"targetAmount\":\"500.00\",\"targetDate\":\"2027-12-31\"}"))
                .andExpect(status().isCreated()).andReturn();
        long otherGoalId = objectMapper.readTree(goalResult.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/goals/{id}/contribute", otherGoalId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":\"10.00\"}"))
                .andExpect(status().isForbidden());

        MvcResult reservedResult = mvc.perform(post("/api/reserved").header("Authorization", bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservedJson("Bina bill", "10.00")))
                .andExpect(status().isCreated()).andReturn();
        long otherReservedId = objectMapper.readTree(reservedResult.getResponse().getContentAsString())
                .get(0).get("id").asLong();
        mvc.perform(put("/api/reserved/{id}/pay", otherReservedId).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/reserved/{id}", otherReservedId).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void reservedPaymentIsAtomicAndIdempotentAndDashboardDoesNotDoubleCount() throws Exception {
        MvcResult result = mvc.perform(post("/api/reserved").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(reservedJson("Electricity bill", "100.00")))
                .andExpect(status().isCreated()).andReturn();
        long reservedId = objectMapper.readTree(result.getResponse().getContentAsString()).get(0).get("id").asLong();

        mvc.perform(get("/api/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalReserved").value(100.00))
                .andExpect(jsonPath("$.spendable").value(900.00));

        mvc.perform(put("/api/reserved/{id}/pay", reservedId).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(put("/api/reserved/{id}/pay", reservedId).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));

        org.assertj.core.api.Assertions.assertThat(transactionRepository.findAll().stream()
                .filter(t -> t.getDescription().equals("[Reserved] Electricity bill"))).hasSize(1);
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalReserved").value(0.00))
                .andExpect(jsonPath("$.totalSpent").value(100.00))
                .andExpect(jsonPath("$.spendable").value(900.00));
    }

    @Test
    void goalContributionsRequireAffordablePositiveMoneyAndRemainInHistory() throws Exception {
        MvcResult result = mvc.perform(post("/api/goals").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Emergency fund\",\"description\":\"Three months of expenses\",\"targetAmount\":\"200.00\",\"targetDate\":\"2027-12-31\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.description").value("Three months of expenses"))
                .andExpect(jsonPath("$.monthlyContributionSuggestion").isNumber()).andReturn();
        long goalId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/goals/{id}/contribute", goalId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":\"1000.01\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/goals/{id}/contribute", goalId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":\"-1.00\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/goals/{id}/contribute", goalId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":\"60.00\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalSaved").value(60.00))
                .andExpect(jsonPath("$.contributions", hasSize(1)));
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.goalSaved").value(60.00))
                .andExpect(jsonPath("$.spendable").value(940.00));
    }

    @Test
    void invalidMoneyAndExpensesAboveSpendableAreRejectedWithoutPersistence() throws Exception {
        createDebit(token, "-10.00", "Food", "Invalid").andExpect(status().isBadRequest());
        createDebit(token, "1.001", "Food", "Sub-cent").andExpect(status().isBadRequest());
        createDebit(token, "1000.01", "Food", "Too high").andExpect(status().isConflict());
        createCredit(token, "0.00", "Bonus").andExpect(status().isBadRequest());
        mvc.perform(put("/api/users/me/income").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("-1.00"))
                .andExpect(status().isBadRequest());

        org.assertj.core.api.Assertions.assertThat(transactionRepository.count()).isZero();
    }

    private JsonNode register(String name, String email, String income) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"email\":\"" + email
                                + "\",\"password\":\"" + PASSWORD + "\",\"monthlyIncome\":\"" + income + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String registerAndLogin(String name, String email, String income) throws Exception {
        register(name, email, income);
        return login(email, PASSWORD);
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.password").doesNotExist()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private org.springframework.test.web.servlet.ResultActions createDebit(String auth, String amount,
                                                                            String category, String description) throws Exception {
        return mvc.perform(post("/api/transaction").header("Authorization", bearer(auth))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":\"" + amount + "\",\"category\":\"" + category
                        + "\",\"description\":\"" + description + "\",\"date\":\"" + LocalDate.now() + "\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions createCredit(String auth, String amount,
                                                                             String category) throws Exception {
        return mvc.perform(post("/api/transaction/credit").header("Authorization", bearer(auth))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":\"" + amount + "\",\"category\":\"" + category + "\"}"));
    }

    private String reservedJson(String title, String amount) {
        return "{\"title\":\"" + title + "\",\"amount\":\"" + amount
                + "\",\"dueDate\":\"" + LocalDate.now() + "\",\"frequency\":\"ONE_TIME\"}";
    }

    private String bearer(String value) {
        return "Bearer " + value;
    }
}
