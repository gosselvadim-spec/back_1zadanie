package fefu.Controler;

import fefu.Models.Chef;
import fefu.Models.Dishes;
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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class AuthIntegrationTest {

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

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
            assertTrue(cookResponse.getStatusCode() == HttpStatus.OK
                            || cookResponse.getStatusCode() == HttpStatus.CONFLICT,
                    "Cook must either succeed or lose the optimistic-lock race");
            assertTrue(transferResponse.getStatusCode() == HttpStatus.OK
                            || transferResponse.getStatusCode() == HttpStatus.CONFLICT,
                    "Transfer must either succeed or lose the optimistic-lock race");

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
