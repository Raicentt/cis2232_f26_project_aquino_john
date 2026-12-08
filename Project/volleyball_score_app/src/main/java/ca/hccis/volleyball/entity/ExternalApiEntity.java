package ca.hccis.volleyball.entity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/** Form and results for the WeatherAPI page
 * @author John Aquino
 * @since 20261206
 */
public class ExternalApiEntity {
    @NotBlank(message = "Enter a city or postal code.")
    @Size(max = 100, message = "Use 100 characters or fewer.")
    private String input;
    private String location;
    private String localTime;
    private String condition;
    private double temperature;
    private int humidity;
    private double wind;
    private List<WeatherForecastDay> forecastDays = new ArrayList<>();

    public String getInput() { return input; }
    public void setInput(String input) { this.input = input; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getLocalTime() { return localTime; }
    public void setLocalTime(String localTime) { this.localTime = localTime; }
    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }
    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }
    public int getHumidity() { return humidity; }
    public void setHumidity(int humidity) { this.humidity = humidity; }
    public double getWind() { return wind; }
    public void setWind(double wind) { this.wind = wind; }
    public List<WeatherForecastDay> getForecastDays() { return forecastDays; }
    public void setForecastDays(List<WeatherForecastDay> forecastDays) { this.forecastDays = forecastDays; }
}
