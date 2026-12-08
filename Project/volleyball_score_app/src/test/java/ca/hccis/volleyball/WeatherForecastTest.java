package ca.hccis.volleyball;

import ca.hccis.volleyball.bo.WeatherForecastBO;
import ca.hccis.volleyball.controllers.ExternalApiController;
import ca.hccis.volleyball.util.CisUtilityNetwork;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Weather tests use local sample JSON and a local HTTP server, no real API key is needed.
 * @author John Aquino
 * @since 20261207
 */
class WeatherForecastTest {
    static String fixture() throws Exception {
        try (var in = WeatherForecastTest.class.getResourceAsStream("/weather/forecast.json")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    @Test void readsThreeDistinctDaysAndPreservesDecimalTemperatures() throws Exception {
        var result = WeatherForecastBO.processForecast(fixture());
        assertEquals("Summerside, Prince Edward Island, Canada", result.getLocation());
        assertEquals(-2.5, result.getTemperature());
        assertEquals(81, result.getHumidity());
        assertEquals(3, result.getForecastDays().size());
        var second = result.getForecastDays().get(1);
        assertEquals("2026-12-08", second.getDate());
        assertEquals("Moderate rain", second.getCondition());
        assertEquals(-1.1, second.getMinimumTemperature());
        assertEquals(4.8, second.getMaximumTemperature());
        assertEquals(85, second.getRainChance());
        assertEquals(31.7, second.getMaximumWind());
        assertEquals(0, result.getForecastDays().get(2).getRainChance());
    }
    @Test void translatesLocationAndAccountErrors() {
        for (int code : new int[]{1006, 2006, 2007, 2009}) {
            var error = assertThrows(IllegalArgumentException.class, () ->
                    WeatherForecastBO.processForecast("{\"error\":{\"code\":"+code+",\"message\":\"private provider detail\"}}"));
            assertFalse(error.getMessage().contains("private provider detail"));
            assertFalse(error.getMessage().isBlank());
            if (code == 1006) { assertTrue(error.getMessage().contains("No location found")); }
        }
    }
    @Test void rejectsMissingForecastAndMissingNumbersInsteadOfInventingZeros() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> WeatherForecastBO.processForecast("{}"));
        String incomplete = fixture().replace("\"maxtemp_c\":4.8,", "");
        assertThrows(IllegalArgumentException.class, () -> WeatherForecastBO.processForecast(incomplete));
        assertThrows(RuntimeException.class, () -> WeatherForecastBO.processForecast("not JSON"));
    }
    @Test void formValidatesInputAndExplainsMissingKeyWithoutCallingProvider() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new ExternalApiController("")).build();
        mvc.perform(get("/weather")).andExpect(status().isOk()).andExpect(view().name("externalapi/weather"));
        mvc.perform(post("/weather/submit").param("input", "   "))
                .andExpect(model().attributeHasFieldErrors("externalApiEntity", "input"));
        mvc.perform(post("/weather/submit").param("input", "x".repeat(101)))
                .andExpect(model().attributeHasFieldErrors("externalApiEntity", "input"));
        mvc.perform(post("/weather/submit").param("input", "Summerside"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("weatherError", "Weather is not configured yet. Set WEATHER_API_KEY and restart the app."));
    }
    @Test void networkMakesOneRequestAndPreservesErrorJson() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger requests = new AtomicInteger();
        AtomicReference<String> query = new AtomicReference<>();
        String body = "{\"error\":{\"code\":1006}}";
        server.createContext("/forecast", exchange -> {
            requests.incrementAndGet();
            query.set(exchange.getRequestURI().getRawQuery());
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        try {
            String json = CisUtilityNetwork.connectToApi("http://127.0.0.1:"+server.getAddress().getPort()+"/forecast?q=New+York&days=3", "test-key");
            assertEquals(body, json);
            assertEquals(1, requests.get());
            assertEquals("q=New+York&days=3&key=test-key", query.get());
        } finally { server.stop(0); }
    }
}
