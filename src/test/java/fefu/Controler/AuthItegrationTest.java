package fefu.Controler;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.*;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class AuthIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private HttpHeaders basicAuth(String user, String pass) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((user + ":" + pass).getBytes());
        headers.set("Authorization", "Basic " + auth);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @Test
    void registerAndLogin_RealBasicAuth() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<String> reg = restTemplate.exchange(
                "/auth/register",
                HttpMethod.POST,
                new HttpEntity<>("{\"username\":\"ituser\",\"password\":\"secret\"}", json),
                String.class);
        assertTrue(reg.getStatusCode().is2xxSuccessful() || reg.getStatusCode().value() == 409);

        ResponseEntity<String> noAuth = restTemplate.getForEntity("/auth/login", String.class);
        assertEquals(HttpStatus.UNAUTHORIZED, noAuth.getStatusCode());

        ResponseEntity<String> withAuth = restTemplate.exchange(
                "/auth/login",
                HttpMethod.GET,
                new HttpEntity<>(basicAuth("ituser", "secret")),
                String.class);
        assertEquals(HttpStatus.OK, withAuth.getStatusCode());
    }

    @Test
    void userCannotAccessAdmin_RealAuth() {
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        restTemplate.exchange(
                "/auth/register",
                HttpMethod.POST,
                new HttpEntity<>("{\"username\":\"ituser2\",\"password\":\"secret\"}", json),
                String.class);

        ResponseEntity<String> resp = restTemplate.exchange(
                "/admin/users",
                HttpMethod.GET,
                new HttpEntity<>(basicAuth("ituser2", "secret")),
                String.class);
        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
    }
}