package ca.hccis.volleyball;

import ca.hccis.volleyball.bo.ReportBO;
import ca.hccis.volleyball.entity.ReportInput;
import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import ca.hccis.volleyball.repositories.VolleyballMatchRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.*;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.*;
import java.security.*;
import java.security.interfaces.*;
import java.net.URI;
import java.net.http.*;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** End-to-end regression checks with an isolated H2 database.
 * The JWT decoder uses a test-only RSA key, not a Google account or live credentials.
 * @author John Aquino
 * @since 20261202
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(Sprint4IntegrationTest.TestJwtConfig.class)
class Sprint4IntegrationTest {
    @Value("${local.server.port}") int port;
    @Autowired VolleyballMatchRepository repository;
    private final HttpClient client = HttpClient.newHttpClient();
    private static final String API = "/api/VolleyballMatchService/v1/volleyballMatches";
    private static final String BODY = """
        {"teamName":"Hurricanes","opponentName":"Eagles","matchDate":"2026-10-01",
         "setsPlayed":4,"teamSetsWon":3,"opponentSetsWon":1,
         "teamPointsScored":95,"opponentPointsScored":85,"teamServiceAces":8,"opponentServiceAces":4}
        """;
    @BeforeEach void reset() { repository.deleteAll(); }
    HttpResponse<String> request(String method, String path, String body, String contentType) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port).resolve(path))
                        .header("Content-Type",contentType).method(method,HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }
    HttpResponse<String> get(String path) throws Exception { return request("GET", path, "", "application/json"); }
    HttpResponse<String> post(String path, String body) throws Exception { return request("POST",path,body,"application/json"); }

    @Test void restCrudAndMissingResponses() throws Exception {
        assertEquals("[]",get(API).body());
        var created=post(API,BODY);
        assertEquals(201,created.statusCode(),created.body());
        String location=URI.create(created.headers().firstValue("Location").orElseThrow()).getPath();
        assertEquals(200,get(location).statusCode());
        assertTrue(get(location).body().contains("Hurricanes"));
        assertEquals(200,request("PUT",location,BODY.replace("95","96"),"application/json").statusCode());
        assertEquals(96,repository.findAll().iterator().next().getTeamPointsScored());
        assertEquals(204,request("DELETE",location,"","application/json").statusCode());
        assertEquals(404,get(location).statusCode());
        assertEquals(404,request("DELETE",location,"","application/json").statusCode());
        assertEquals(0,repository.count());
    }
    @Test void restRejectsInvalidPayloadsWithoutSaving() throws Exception {
        for (String body : List.of("{}", "{", BODY.replace("Hurricanes"," "),
                BODY.replace("2026-10-01","2026-02-30"), BODY.replace("\"setsPlayed\":4","\"setsPlayed\":2"),
                BODY.replace("\"teamServiceAces\":8","\"teamServiceAces\":-1"),
                BODY.replace("\"opponentSetsWon\":1","\"opponentSetsWon\":0"),
                BODY.replace("\"teamServiceAces\":8,", ""))) {
            var result=post(API,body);
            assertEquals(400,result.statusCode(),body+" -> "+result.body());
        }
        assertEquals(0,repository.count());
    }
    @Test void graphqlCanAddAndReadAndRejectInvalidMatches() throws Exception {
        String queryText = """
            mutation { createMatch(input: {teamName: "Eagles", opponentName: "Tigers", matchDate: "2026-10-12", setsPlayed: 4, teamSetsWon: 3, opponentSetsWon: 1, teamPointsScored: 95, opponentPointsScored: 82, teamServiceAces: 7, opponentServiceAces: 3}) { id winnerName } }
            """;
        String mutation = new tools.jackson.databind.json.JsonMapper().writeValueAsString(Map.of("query", queryText));
        var result=post("/graphql",mutation);
        assertEquals(200,result.statusCode());
        assertFalse(result.body().contains("\"errors\""),result.body());
        assertTrue(result.body().contains("Eagles"),result.body());
        var query=post("/graphql","{\"query\":\"{ matches { id teamName matchDate winnerName } }\"}");
        assertTrue(query.body().contains("2026-10-12"),query.body());
        var invalid=post("/graphql",mutation.replace("setsPlayed: 4","setsPlayed: 2"));
        assertTrue(invalid.body().contains("errors"),invalid.body());
        assertEquals(1,repository.count());
    }
    @Test void eaglesReportIncludesBothSidesAndDateBoundaries() throws Exception {
        VolleyballMatch first=Sprint4UnitTest.sample(); repository.save(first);
        VolleyballMatch second=Sprint4UnitTest.sample(); second.setTeamName("Eagles");second.setOpponentName("Hurricanes");
        second.setMatchDate(java.time.LocalDate.parse("2026-10-12"));second.setOpponentPointsScored(82); repository.save(second);
        VolleyballMatch outside=Sprint4UnitTest.sample();outside.setMatchDate(java.time.LocalDate.parse("2026-11-01"));repository.save(outside);
        ReportInput report=new ReportInput();report.setName(" eAgLeS ");report.setStartDate("2026-10-01");report.setEndDate("2026-10-12");
        ReportBO.processTeamScoreReport(report);
        assertEquals(2,report.getVolleyballMatches().size());
        assertEquals(85,report.getVolleyballMatches().getFirst().getTeamPointsScored());
        assertEquals(25.0,report.getVolleyballMatches().getFirst().getSetWinPercentage(),0.001);
        assertEquals("Hurricanes",repository.findById(first.getId()).orElseThrow().getTeamName());
        String text=ReportBO.buildReportText(report,"test");assertTrue(text.contains("Matches: 2"));
        var html=request("POST","/report/team/submit","name=Eagles&startDate=2026-10-01&endDate=2026-10-12","application/x-www-form-urlencoded");
        assertEquals(200,html.statusCode());
        assertTrue(html.body().contains("Matches: <strong>2</strong>"),html.body());
        assertTrue(html.body().contains("Text report saved:"));
        var empty=request("POST","/report/team/submit","name=Eagles&startDate=2025-10-01&endDate=2025-10-12","application/x-www-form-urlencoded");
        assertTrue(empty.body().contains("No matches found"));
    }
    @Test void springFormValidationIsVisibleAndDoesNotSaveInvalidData() throws Exception {
        assertTrue(get("/volleyballmatch/add").body().contains("novalidate"));
        String valid="id=0&teamName=Hurricanes&opponentName=Eagles&matchDate=2026-10-01&setsPlayed=4&teamSetsWon=3&opponentSetsWon=1&teamPointsScored=95&opponentPointsScored=85&teamServiceAces=8&opponentServiceAces=4";
        for (String body:List.of(valid.replace("teamName=Hurricanes","teamName="),
                valid.replace("setsPlayed=4","setsPlayed=2"),valid.replace("teamServiceAces=8","teamServiceAces="))) {
            var response=request("POST","/volleyballmatch/submit",body,"application/x-www-form-urlencoded");
            assertEquals(200,response.statusCode(),response.body());assertTrue(response.body().contains("field-error"));
            assertEquals(0,repository.count());
        }
        assertEquals(302,request("POST","/volleyballmatch/submit",valid,"application/x-www-form-urlencoded").statusCode());
        int id=repository.findAll().iterator().next().getId();
        assertEquals(200,get("/volleyballmatch/edit/"+id).statusCode());
        assertEquals(302,request("POST","/volleyballmatch/submit",valid.replace("id=0","id="+id).replace("teamPointsScored=95","teamPointsScored=96"),"application/x-www-form-urlencoded").statusCode());
        assertEquals(96,repository.findById(id).orElseThrow().getTeamPointsScored());
        assertEquals(302,request("POST","/volleyballmatch/delete/"+id,"","application/x-www-form-urlencoded").statusCode());
        assertEquals(0,repository.count());
    }
    @Test void swaggerAndGraphiqlAreAvailable() throws Exception {
        assertEquals(200,get("/swagger-ui/index.html").statusCode());
        var docs=get("/v3/api-docs");assertEquals(200,docs.statusCode(),docs.body());assertTrue(docs.body().contains(API));
        var graphiql = get("/graphiql");
        if (graphiql.statusCode() == 307 || graphiql.statusCode() == 302) {
            graphiql = get(graphiql.headers().firstValue("Location").orElseThrow());
        }
        assertEquals(200,graphiql.statusCode());
    }
    @Test void weatherPageAndValidationRenderWithExistingTheme() throws Exception {
        var home = get("/");
        assertTrue(home.body().contains("href=\"/weather\""));
        var page = get("/weather");
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("Three-Day Weather Forecast"));
        var blank = request("POST", "/weather/submit", "input=", "application/x-www-form-urlencoded");
        assertEquals(200, blank.statusCode());
        assertTrue(blank.body().contains("Enter a city or postal code."));
        var noKey = request("POST", "/weather/submit", "input=Summerside", "application/x-www-form-urlencoded");
        assertEquals(200, noKey.statusCode());
        assertTrue(noKey.body().contains("WEATHER_API_KEY"));
    }
    @Test void securedEndpointChecksSignedTokenAndEmailRule() throws Exception {
        assertEquals(401,get("/apisecure/v1/user-profile").statusCode());
        assertEquals(200,secure(token("student@gmail.com",true,Instant.now().plusSeconds(300))).statusCode());
        assertEquals(403,secure(token("student@example.com",true,Instant.now().plusSeconds(300))).statusCode());
        assertEquals(403,secure(token("student@gmail.com",false,Instant.now().plusSeconds(300))).statusCode());
        assertEquals(401,secure(token("student@gmail.com",true,Instant.now().minusSeconds(300))).statusCode());
        assertEquals(401,secure("not-a-token").statusCode());
        var wrongAudience = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), new JWTClaimsSet.Builder()
                .subject("test-user").issuer("https://accounts.google.com").audience("wrong-client")
                .claim("email", "student@gmail.com").claim("email_verified", true)
                .expirationTime(Date.from(Instant.now().plusSeconds(300))).build());
        wrongAudience.sign(new RSASSASigner((RSAPrivateKey)KEYS.getPrivate()));
        assertEquals(401,secure(wrongAudience.serialize()).statusCode());
    }
    @Test void securedGetAllReturnsMatchesOnlyToAllowedUsers() throws Exception {
        String path = "/apisecure/volleyballmatches/v1/";
        assertEquals(401, get(path).statusCode());
        assertEquals(401, secure(path, "not-a-token").statusCode());
        assertEquals(401, secure(path, token("student@gmail.com", true,
                Instant.now().minusSeconds(300))).statusCode());
        assertEquals(403, secure(path, token("student@example.com", true,
                Instant.now().plusSeconds(300))).statusCode());
        assertEquals(403, secure(path, token("student@gmail.com", false,
                Instant.now().plusSeconds(300))).statusCode());

        String validToken = token("student@gmail.com", true, Instant.now().plusSeconds(300));
        var empty = secure(path, validToken);
        assertEquals(200, empty.statusCode(), empty.body());
        assertEquals("[]", empty.body());
        assertEquals(201, post(API, BODY).statusCode());
        var result = secure(path, validToken);
        assertEquals(200, result.statusCode(), result.body());
        var json = new tools.jackson.databind.json.JsonMapper().readTree(result.body());
        assertTrue(json.isArray());
        assertEquals(1, json.size());
        assertEquals("Hurricanes", json.get(0).get("teamName").asText());
        assertEquals("Hurricanes", json.get(0).get("winnerName").asText());
        assertEquals(get(API).body(), result.body());
        assertEquals(200, secure("/apisecure/volleyballmatches/v1", validToken).statusCode());
    }
    HttpResponse<String> secure(String token) throws Exception {
        return secure("/apisecure/v1/user-profile", token);
    }
    HttpResponse<String> secure(String path, String token) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+path))
                .header("Authorization","Bearer "+token).GET().build(),HttpResponse.BodyHandlers.ofString());
    }
    static final KeyPair KEYS=keys();
    static KeyPair keys() { try {var gen=KeyPairGenerator.getInstance("RSA");gen.initialize(2048);return gen.generateKeyPair();} catch(Exception e){throw new RuntimeException(e);} }
    static String token(String email, boolean verified, Instant expires) throws Exception {
        var jwt=new SignedJWT(new JWSHeader(JWSAlgorithm.RS256),new JWTClaimsSet.Builder().subject("test-user")
                .issuer("https://accounts.google.com").audience("test-client").claim("email",email)
                .claim("email_verified",verified).expirationTime(Date.from(expires)).build());
        jwt.sign(new RSASSASigner((RSAPrivateKey)KEYS.getPrivate()));return jwt.serialize();
    }
    @TestConfiguration
    static class TestJwtConfig {
        @Bean @Primary JwtDecoder testDecoder() {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey)KEYS.getPublic()).build();
            decoder.setJwtValidator(ca.hccis.volleyball.security.SecurityConfig.validatorsForClient("test-client"));
            return decoder;
        }
    }
}
