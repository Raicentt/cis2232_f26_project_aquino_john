package ca.hccis.volleyball.controllers;

import ca.hccis.volleyball.bo.WeatherForecastBO;
import ca.hccis.volleyball.entity.ExternalApiEntity;
import ca.hccis.volleyball.util.CisUtilityNetwork;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Weather form and API request
 * @author John Aquino
 * @since 20261206
 */
@Controller
@RequestMapping("/weather")
public class ExternalApiController {
    private final String apiKey;

    public ExternalApiController(@Value("${app.weather.api-key:}") String apiKey) {
        this.apiKey = apiKey;
    }
    @InitBinder("externalApiEntity")
    public void bindInput(org.springframework.web.bind.WebDataBinder binder) {
        binder.setAllowedFields("input");
    }
    @GetMapping
    public String home(Model model) {
        model.addAttribute("externalApiEntity", new ExternalApiEntity());
        return "externalapi/weather";
    }
    @PostMapping("/submit")
    public String submitExternalApiCall(@Valid @ModelAttribute("externalApiEntity") ExternalApiEntity input,
                                       BindingResult errors, Model model) {
        if (errors.hasErrors()) { return "externalapi/weather"; }
        if (apiKey.isBlank()) {
            model.addAttribute("weatherError", "Weather is not configured yet. Set WEATHER_API_KEY and restart the app.");
            return "externalapi/weather";
        }
        String city = URLEncoder.encode(input.getInput().trim(), StandardCharsets.UTF_8);
        String url = "https://api.weatherapi.com/v1/forecast.json?q=" + city + "&days=3&aqi=no&alerts=no";
        try {
            String json = CisUtilityNetwork.connectToApi(url, apiKey.trim());
            ExternalApiEntity result = WeatherForecastBO.processForecast(json);
            model.addAttribute("weatherResult", result);
        } catch (IOException ex) {
            model.addAttribute("weatherError", "Unable to reach the weather service. Check your connection and try again.");
        } catch (IllegalArgumentException ex) {
            model.addAttribute("weatherError", ex.getMessage());
        } catch (RuntimeException ex) {
            model.addAttribute("weatherError", "Weather data could not be read. Please try again later.");
        }
        return "externalapi/weather";
    }
}
