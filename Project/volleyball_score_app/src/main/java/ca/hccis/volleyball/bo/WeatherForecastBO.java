package ca.hccis.volleyball.bo;

import ca.hccis.volleyball.entity.ExternalApiEntity;
import ca.hccis.volleyball.entity.WeatherForecastDay;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.util.ArrayList;
import java.util.List;

/** Process nested WeatherAPI JSON into the values displayed by the MVC page.
 * @author John Aquino
 * @since 20261206
 */
public class WeatherForecastBO {
    public static ExternalApiEntity processForecast(String json) {
        JsonNode root = new JsonMapper().readTree(json);
        if (root == null) { throw new IllegalArgumentException("Weather data is unavailable. Try again later."); }
        if (root.has("error")) {
            int code = root.path("error").path("code").asInt();
            String message = switch (code) {
                case 1006 -> "No location found. Check the city or postal code and try again.";
                case 1002, 2006, 2008 -> "Weather access is not configured correctly. Check the WeatherAPI key.";
                case 2007, 2011 -> "The weather service usage limit has been reached. Try again later.";
                case 2009, 2010 -> "Weather access is unavailable. Check the WeatherAPI account settings.";
                default -> "The weather service is unavailable. Please try again later.";
            };
            throw new IllegalArgumentException(message);
        }
        JsonNode location = root.path("location");
        JsonNode current = root.path("current");
        JsonNode days = root.path("forecast").path("forecastday");
        if (!days.isArray() || days.isEmpty()) {
            throw new IllegalArgumentException("No forecast was returned. Please try again later.");
        }
        ExternalApiEntity result = new ExternalApiEntity();
        String region = location.path("region").asText("");
        result.setLocation(text(location, "name") + (region.isBlank() ? "" : ", " + region)
                + ", " + text(location, "country"));
        result.setLocalTime(text(location, "localtime"));
        result.setTemperature(number(current, "temp_c"));
        result.setCondition(text(current.path("condition"), "text"));
        result.setHumidity((int) number(current, "humidity"));
        result.setWind(number(current, "wind_kph"));
        List<WeatherForecastDay> forecastDays = new ArrayList<>();
        for (JsonNode forecast : days) {
            if (forecastDays.size() == 3) { break; }
            JsonNode day = forecast.path("day");
            forecastDays.add(new WeatherForecastDay(text(forecast, "date"),
                    text(day.path("condition"), "text"), number(day, "mintemp_c"),
                    number(day, "maxtemp_c"), (int) number(day, "daily_chance_of_rain"),
                    number(day, "maxwind_kph")));
        }
        result.setForecastDays(forecastDays);
        return result;
    }

    // Missing values must not silently appear as a genuine zero-degree forecast.
    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Weather data is incomplete. Please try again later.");
        }
        return value.asText();
    }
    private static double number(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isNumber()) {
            throw new IllegalArgumentException("Weather data is incomplete. Please try again later.");
        }
        return value.asDouble();
    }
}
