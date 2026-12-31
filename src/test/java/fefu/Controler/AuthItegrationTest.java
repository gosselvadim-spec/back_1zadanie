package fefu.Controler;

import fefu.Models.Chef;
import fefu.Models.Dishes;
import fefu.Models.Role;
import fefu.Models.User;
import fefu.repository.ChefPerository;
import fefu.repository.DishRepository;
import fefu.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.admin.password=admin123")
@AutoConfigureTestRestTemplate
@Testcontainers
class AuthIntegrationTest {

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:18-alpine")
                    .withDatabaseName("fefu_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChefPerository chefRepository;

    @Autowired
    private DishRepository dishRepository;

    private HttpHeaders basicAuth(String username, String password) {
        HttpHeaders headers = new HttpHeaders();
        String credentials = username + ":" + password;
        String encoded = java.util.Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        headers.set(HttpHeaders.AUTHORIZATION, "Basic " + encoded);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String uniqueUsername() {
        return "ituser-" + UUID.randomUUID();
    }

    private ResponseEntity<String> register(String username, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
        return restTemplate.exchange(
                "/auth/register",
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                String.class);
    }

    private String registerNewUser() {
        String username = uniqueUsername();
        assertEquals(HttpStatus.CREATED, register(username, "secret").getStatusCode());
        return username;
    }

    private String jsonField(String json, String field) throws Exception {
        String marker = "\"" + field + "\":\"";
        int valueStart = json.indexOf(marker);
        if (valueStart < 0) {
            throw new IllegalArgumentException("JSON field not found: " + field);
        }
        valueStart += marker.length();
        int valueEnd = json.indexOf('"', valueStart);
        if (valueEnd < 0) {
            throw new IllegalArgumentException("JSON field has no closing quote: " + field);
        }
        return json.substring(valueStart, valueEnd);
    }

    @Test
    void registerAndLogin_DuplicateWithDifferentPasswordReturnsConflict() {
        String username = uniqueUsername();

        assertEquals(HttpStatus.CREATED, register(username, "secret").getStatusCode());
        assertEquals(HttpStatus.CONFLICT, register(username, "different-password").getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED,
                restTemplate.getForEntity("/auth/login", String.class).getStatusCode());
        assertEquals(HttpStatus.OK, restTemplate.exchange(
                "/auth/login", HttpMethod.GET,
                new HttpEntity<>(basicAuth(username, "secret")), String.class).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, restTemplate.exchange(
                "/auth/login", HttpMethod.GET,
                new HttpEntity<>(basicAuth(username, "different-password")), String.class).getStatusCode());
    }

    @Test
    void concurrentRegistrationOfSameUsernameCreatesExactlyOneAccount() throws Exception {
        String username = uniqueUsername();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<ResponseEntity<String>> registration = () -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Concurrent registrations did not start");
                }
                return register(username, "secret");
            };

            Future<ResponseEntity<String>> first = executor.submit(registration);
            Future<ResponseEntity<String>> second = executor.submit(registration);
            assertTrue(ready.await(5, TimeUnit.SECONDS), "Both requests must be ready before starting");
            start.countDown();

            ResponseEntity<String> firstResponse = first.get(10, TimeUnit.SECONDS);
            ResponseEntity<String> secondResponse = second.get(10, TimeUnit.SECONDS);
            long created = Stream.of(firstResponse, secondResponse)
                    .filter(response -> response.getStatusCode() == HttpStatus.CREATED).count();
            long conflicts = Stream.of(firstResponse, secondResponse)
                    .filter(response -> response.getStatusCode() == HttpStatus.CONFLICT).count();

            assertEquals(1, created);
            assertEquals(1, conflicts);
            User savedUser = userRepository.findByUsername(username).orElseThrow();
            assertEquals(Role.USER, savedUser.getRole());
            assertEquals(1, userRepository.findAll().stream()
                    .filter(user -> username.equals(user.getUsername())).count());
        } finally {
            start.countDown();
            executor.shutdownNow();
            userRepository.findByUsername(username).ifPresent(userRepository::delete);
        }
    }

    @Test
    void userCannotAccessAdmin_RealAuth() {
        String username = registerNewUser();
        ResponseEntity<String> response = restTemplate.exchange(
                "/admin/users", HttpMethod.GET,
                new HttpEntity<>(basicAuth(username, "secret")), String.class);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void seededAdminCanAccessAdmin_RealAuth() {
        HttpEntity<Void> adminRequest = new HttpEntity<>(basicAuth(ADMIN_USERNAME, ADMIN_PASSWORD));

        assertEquals(HttpStatus.OK, restTemplate.exchange(
                "/auth/login", HttpMethod.GET, adminRequest, String.class).getStatusCode());
        assertEquals(HttpStatus.OK, restTemplate.exchange(
                "/admin/users", HttpMethod.GET, adminRequest, String.class).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, register(ADMIN_USERNAME, "another-password").getStatusCode());
        assertEquals(HttpStatus.OK, restTemplate.exchange(
                "/auth/login", HttpMethod.GET, adminRequest, String.class).getStatusCode());
    }

    @Test
    void userCannotReadOrChangeAnotherUsersResourcesAndDataStaysUnchanged() throws Exception {
        String aliceUsername = registerNewUser();
        String bobUsername = registerNewUser();
        Long aliceId = userRepository.findByUsername(aliceUsername).orElseThrow().getId();
        Long bobId = userRepository.findByUsername(bobUsername).orElseThrow().getId();
        String chefId = null;
        String dishId = null;

        try {
            ResponseEntity<String> chefResponse = restTemplate.exchange(
                    "/chefs", HttpMethod.POST,
                    new HttpEntity<>("{\"name\":\"Alice chef\",\"type\":\"medium\"}",
                            basicAuth(aliceUsername, "secret")), String.class);
            assertEquals(HttpStatus.CREATED, chefResponse.getStatusCode());
            chefId = jsonField(chefResponse.getBody(), "id");

            ResponseEntity<String> dishResponse = restTemplate.exchange(
                    "/dishes", HttpMethod.POST,
                    new HttpEntity<>("{\"name\":\"Protected dish\",\"chefId\":\"" + chefId + "\"}",
                            basicAuth(aliceUsername, "secret")), String.class);
            assertEquals(HttpStatus.CREATED, dishResponse.getStatusCode());
            dishId = jsonField(dishResponse.getBody(), "id");

            HttpEntity<Void> bobRequest = new HttpEntity<>(basicAuth(bobUsername, "secret"));
            assertEquals(HttpStatus.BAD_REQUEST, restTemplate.exchange(
                    "/chefs/" + chefId, HttpMethod.GET, bobRequest, String.class).getStatusCode());
            assertEquals(HttpStatus.BAD_REQUEST, restTemplate.exchange(
                    "/dishes/" + dishId, HttpMethod.GET, bobRequest, String.class).getStatusCode());
            assertEquals(HttpStatus.BAD_REQUEST, restTemplate.exchange(
                    "/dishes/" + dishId, HttpMethod.PUT,
                    new HttpEntity<>("{\"name\":\"Changed by Bob\"}", basicAuth(bobUsername, "secret")),
                    String.class).getStatusCode());
            assertEquals(HttpStatus.BAD_REQUEST, restTemplate.exchange(
                    "/dishes/" + dishId, HttpMethod.DELETE, bobRequest, String.class).getStatusCode());
            assertEquals(HttpStatus.BAD_REQUEST, restTemplate.exchange(
                    "/chefs/" + chefId, HttpMethod.DELETE, bobRequest, String.class).getStatusCode());

            assertEquals("[]", restTemplate.exchange(
                    "/chefs", HttpMethod.GET, bobRequest, String.class).getBody());
            assertEquals("[]", restTemplate.exchange(
                    "/dishes", HttpMethod.GET, bobRequest, String.class).getBody());

            Dishes savedDish = dishRepository.findById(dishId).orElseThrow();
            assertEquals("Protected dish", savedDish.getName());
            assertEquals("CREATED", savedDish.getStatus());
            assertEquals(chefId, savedDish.getChef().getId());
            assertEquals(aliceId, savedDish.getOwner().getId());
            assertTrue(chefRepository.existsById(chefId));
        } finally {
            if (dishId != null) {
                dishRepository.deleteById(dishId);
            }
            if (chefId != null) {
                chefRepository.deleteById(chefId);
            }
            userRepository.deleteById(aliceId);
            userRepository.deleteById(bobId);
        }
    }

    @Test
    void concurrentAdminDeleteOfSameUserDeletesExactlyOnce() throws Exception {
        String username = registerNewUser();
        Long userId = userRepository.findByUsername(username).orElseThrow().getId();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<ResponseEntity<String>> deleteRequest = () -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Concurrent delete requests did not start");
                }
                return restTemplate.exchange(
                        "/admin/users/" + userId, HttpMethod.DELETE,
                        new HttpEntity<>(basicAuth(ADMIN_USERNAME, ADMIN_PASSWORD)), String.class);
            };

            Future<ResponseEntity<String>> first = executor.submit(deleteRequest);
            Future<ResponseEntity<String>> second = executor.submit(deleteRequest);
            assertTrue(ready.await(5, TimeUnit.SECONDS), "Both delete requests must be ready before starting");
            start.countDown();

            ResponseEntity<String> firstResponse = first.get(10, TimeUnit.SECONDS);
            ResponseEntity<String> secondResponse = second.get(10, TimeUnit.SECONDS);
            long successfulDeletes = Stream.of(firstResponse, secondResponse)
                    .filter(response -> response.getStatusCode() == HttpStatus.NO_CONTENT).count();
            long missingUserResponses = Stream.of(firstResponse, secondResponse)
                    .filter(response -> response.getStatusCode() == HttpStatus.BAD_REQUEST).count();

            assertEquals(1, successfulDeletes);
            assertEquals(1, missingUserResponses);
            assertFalse(userRepository.existsById(userId));
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentCookAndTransferKeepDishAndChefCountsConsistent() throws Exception {
        String username = registerNewUser();
        User owner = userRepository.findByUsername(username).orElseThrow();

        String firstChefId = UUID.randomUUID().toString();
        Chef firstChef = new Chef(firstChefId, "First chef", "medium");
        firstChef.setOwner(owner);
        chefRepository.saveAndFlush(firstChef);

        String secondChefId = UUID.randomUUID().toString();
        Chef secondChef = new Chef(secondChefId, "Second chef", "medium");
        secondChef.setOwner(owner);
        chefRepository.saveAndFlush(secondChef);

        String dishId = UUID.randomUUID().toString();
        Dishes dish = new Dishes(dishId, "Concurrent dish", firstChef);
        dish.setOwner(owner);
        dishRepository.saveAndFlush(dish);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<ResponseEntity<String>> cookRequest = () -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Concurrent requests did not start");
                }
                return restTemplate.exchange(
                        "/dishes/" + dishId + "/cook", HttpMethod.POST,
                        new HttpEntity<>(basicAuth(username, "secret")), String.class);
            };
            Callable<ResponseEntity<String>> transferRequest = () -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Concurrent requests did not start");
                }
                return restTemplate.exchange(
                        "/dishes/" + dishId + "/transfer/" + secondChefId, HttpMethod.PUT,
                        new HttpEntity<>(basicAuth(username, "secret")), String.class);
            };

            Future<ResponseEntity<String>> cookFuture = executor.submit(cookRequest);
            Future<ResponseEntity<String>> transferFuture = executor.submit(transferRequest);
            assertTrue(ready.await(5, TimeUnit.SECONDS), "Both requests must be ready before starting");
            start.countDown();

            ResponseEntity<String> cookResponse = cookFuture.get(10, TimeUnit.SECONDS);
            ResponseEntity<String> transferResponse = transferFuture.get(10, TimeUnit.SECONDS);
            long successfulRequests = Stream.of(cookResponse, transferResponse)
                    .filter(response -> response.getStatusCode() == HttpStatus.OK).count();
            long conflictingRequests = Stream.of(cookResponse, transferResponse)
                    .filter(response -> response.getStatusCode() == HttpStatus.CONFLICT).count();
            assertEquals(1, successfulRequests, "Exactly one concurrent operation must succeed");
            assertEquals(1, conflictingRequests, "The losing operation must return a conflict");

            Dishes savedDish = dishRepository.findById(dishId).orElseThrow();
            Chef savedFirstChef = chefRepository.findById(firstChefId).orElseThrow();
            Chef savedSecondChef = chefRepository.findById(secondChefId).orElseThrow();
            int totalCookingCount = savedFirstChef.getCookingCount() + savedSecondChef.getCookingCount();

            if ("COOKING".equals(savedDish.getStatus())) {
                assertEquals(1, totalCookingCount);
                if (firstChefId.equals(savedDish.getChef().getId())) {
                    assertEquals(1, savedFirstChef.getCookingCount());
                    assertEquals(0, savedSecondChef.getCookingCount());
                } else {
                    assertEquals(secondChefId, savedDish.getChef().getId());
                    assertEquals(0, savedFirstChef.getCookingCount());
                    assertEquals(1, savedSecondChef.getCookingCount());
                }
            } else {
                assertEquals("CREATED", savedDish.getStatus());
                assertEquals(0, totalCookingCount);
            }
        } finally {
            start.countDown();
            executor.shutdownNow();
            dishRepository.deleteById(dishId);
            chefRepository.deleteById(firstChefId);
            chefRepository.deleteById(secondChefId);
            userRepository.deleteById(owner.getId());
        }
    }
}
