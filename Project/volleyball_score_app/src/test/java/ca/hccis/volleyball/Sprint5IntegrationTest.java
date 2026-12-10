package ca.hccis.volleyball;

import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import ca.hccis.volleyball.repositories.VolleyballMatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sprint 5 search and business rule checks using the isolated H2 test database.
 * @author John Aquino
 * @since 20261209
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(Sprint4IntegrationTest.TestJwtConfig.class)
class Sprint5IntegrationTest {
    @Value("${local.server.port}")
    private int port;
    @Autowired
    private VolleyballMatchRepository repository;
    private final HttpClient client = HttpClient.newHttpClient();
    private static final String API = "/api/VolleyballMatchService/v1/volleyballMatches";
    private static final String FORM = "id=0&teamName=Hurricanes&opponentName=Eagles&matchDate=";
    private static final String SCORES = "&setsPlayed=4&teamSetsWon=3&opponentSetsWon=1"
            + "&teamPointsScored=95&opponentPointsScored=85&teamServiceAces=8&opponentServiceAces=4";

    @BeforeEach
    void reset() {
        repository.deleteAll();
    }

    @Test
    void searchFindsEitherNameWithoutDuplicatesAndIgnoresCase() throws Exception {
        VolleyballMatch first = Sprint4UnitTest.sample();
        repository.save(first);
        VolleyballMatch second = Sprint4UnitTest.sample();
        second.setTeamName("Eagles");
        second.setOpponentName("Eagles Juniors");
        repository.save(second);
        VolleyballMatch third = Sprint4UnitTest.sample();
        third.setTeamName("Falcons");
        third.setOpponentName("Tigers");
        repository.save(third);

        assertEquals(2, repository.findByTeamNameContainingIgnoreCaseOrOpponentNameContainingIgnoreCase(
                "eAg", "eAg").size());
        var result = request("GET", "/volleyballmatch?search=%20eAg%20", "", "text/html");
        assertEquals(200, result.statusCode(), result.body());
        assertTrue(result.body().contains("Hurricanes"));
        assertTrue(result.body().contains("Eagles Juniors"));
        assertFalse(result.body().contains("Falcons"));
        assertTrue(request("GET", "/volleyballmatch?search=missing", "", "text/html")
                .body().contains("No matches found for this search."));
        assertTrue(request("GET", "/volleyballmatch?search=", "", "text/html")
                .body().contains("Falcons"));
    }

    @Test
    void formRejectsFutureDatesAndIdenticalTeamNames() throws Exception {
        String today = FORM + LocalDate.now() + SCORES;
        var future = submitForm(FORM + LocalDate.now().plusDays(1) + SCORES);
        assertEquals(200, future.statusCode(), future.body());
        assertTrue(future.body().contains("Match date cannot be in the future."));
        var same = submitForm(today.replace("opponentName=Eagles", "opponentName=%20hurricanes%20"));
        assertEquals(200, same.statusCode(), same.body());
        assertTrue(same.body().contains("Team and opponent must have different names."));
        assertEquals(0, repository.count());
        assertEquals(302, submitForm(today).statusCode());
        assertEquals(1, repository.count());
    }

    @Test
    void editingAnExistingMatchAlsoEnforcesBusinessRules() throws Exception {
        VolleyballMatch existing = repository.save(Sprint4UnitTest.sample());
        String form = (FORM + LocalDate.now().plusDays(1) + SCORES).replace("id=0", "id=" + existing.getId());
        var invalid = submitForm(form);
        assertEquals(200, invalid.statusCode(), invalid.body());
        assertTrue(invalid.body().contains("Match date cannot be in the future."));
        assertEquals(existing.getMatchDate(), repository.findById(existing.getId()).orElseThrow().getMatchDate());
    }

    @Test
    void restAndGraphqlRejectInvalidBusinessRules() throws Exception {
        String future = LocalDate.now().plusDays(1).toString();
        String body = """
                {"teamName":"Hurricanes","opponentName":"Eagles","matchDate":"%s",
                 "setsPlayed":4,"teamSetsWon":3,"opponentSetsWon":1,"teamPointsScored":95,
                 "opponentPointsScored":85,"teamServiceAces":8,"opponentServiceAces":4}
                """.formatted(future);
        var rest = request("POST", API, body, "application/json");
        assertEquals(400, rest.statusCode(), rest.body());
        assertTrue(rest.body().contains("Match date cannot be in the future."));
        String mutation = """
                mutation { createMatch(input: {teamName: "Eagles", opponentName: " eagles ",
                 matchDate: "%s", setsPlayed: 4, teamSetsWon: 3, opponentSetsWon: 1,
                 teamPointsScored: 95, opponentPointsScored: 85, teamServiceAces: 8,
                 opponentServiceAces: 4}) { id } }
                """.formatted(LocalDate.now());
        String json = new tools.jackson.databind.json.JsonMapper().writeValueAsString(java.util.Map.of("query", mutation));
        var graphql = request("POST", "/graphql", json, "application/json");
        assertTrue(graphql.body().contains("errors"), graphql.body());
        assertTrue(graphql.body().contains("Team and opponent must have different names."), graphql.body());
        assertEquals(0, repository.count());
    }

    private HttpResponse<String> submitForm(String body) throws Exception {
        return request("POST", "/volleyballmatch/submit", body, "application/x-www-form-urlencoded");
    }

    private HttpResponse<String> request(String method, String path, String body, String contentType)
            throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                        .header("Content-Type", contentType)
                        .method(method, HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
