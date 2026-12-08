package ca.hccis.volleyball.entity;

/** One row from WeatherAPI's forecastday array.
 * @author John Aquino
 * @since 20261206
 */
public class WeatherForecastDay {
    private final String date;
    private final String condition;
    private final double minimumTemperature;
    private final double maximumTemperature;
    private final int rainChance;
    private final double maximumWind;

    public WeatherForecastDay(String date, String condition, double minimumTemperature,
                              double maximumTemperature, int rainChance, double maximumWind) {
        this.date = date;
        this.condition = condition;
        this.minimumTemperature = minimumTemperature;
        this.maximumTemperature = maximumTemperature;
        this.rainChance = rainChance;
        this.maximumWind = maximumWind;
    }
    public String getDate() { return date; }
    public String getCondition() { return condition; }
    public double getMinimumTemperature() { return minimumTemperature; }
    public double getMaximumTemperature() { return maximumTemperature; }
    public int getRainChance() { return rainChance; }
    public double getMaximumWind() { return maximumWind; }
}
