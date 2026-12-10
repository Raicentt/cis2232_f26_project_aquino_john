package info.hccis.model.jpa;

import info.hccis.student.util.CisUtility;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client-side match model. The web service owns persistence and calculations.
 * @author John Aquino
 * @since 20261210
 */
public class VolleyballMatch {
    private int id;
    private String teamName;
    private String opponentName;
    private String matchDate;
    private int setsPlayed;
    private int teamSetsWon;
    private int opponentSetsWon;
    private int teamPointsScored;
    private int opponentPointsScored;
    private int teamServiceAces;
    private int opponentServiceAces;
    private String winnerName;
    private double setWinPercentage;
    private long totalPoints;
    private double pointSharePercentage;
    private double teamAcesPerSet;
    private double opponentAcesPerSet;

    public int getId() { return id; }

    /** Collect the ten fields accepted by the REST API. */
    public void getInformation() {
        if (id == 0) {
            teamName = CisUtility.getInputString("Enter team name: ");
            opponentName = CisUtility.getInputString("Enter opponent name: ");
            matchDate = CisUtility.getInputString("Match date (yyyy-MM-dd)", LocalDate.now().toString());
            setsPlayed = CisUtility.getInputInt("Sets played: ");
            teamSetsWon = CisUtility.getInputInt("Team sets won: ");
            opponentSetsWon = CisUtility.getInputInt("Opponent sets won: ");
            teamPointsScored = CisUtility.getInputInt("Team points scored: ");
            opponentPointsScored = CisUtility.getInputInt("Opponent points scored: ");
            teamServiceAces = CisUtility.getInputInt("Team service aces: ");
            opponentServiceAces = CisUtility.getInputInt("Opponent service aces: ");
        } else {
            System.out.println("Press Enter to keep the current value.");
            teamName = CisUtility.getInputString("Team name", teamName);
            opponentName = CisUtility.getInputString("Opponent name", opponentName);
            matchDate = CisUtility.getInputString("Match date (yyyy-MM-dd)", matchDate);
            setsPlayed = CisUtility.getInputInt("Sets played", setsPlayed);
            teamSetsWon = CisUtility.getInputInt("Team sets won", teamSetsWon);
            opponentSetsWon = CisUtility.getInputInt("Opponent sets won", opponentSetsWon);
            teamPointsScored = CisUtility.getInputInt("Team points scored", teamPointsScored);
            opponentPointsScored = CisUtility.getInputInt("Opponent points scored", opponentPointsScored);
            teamServiceAces = CisUtility.getInputInt("Team service aces", teamServiceAces);
            opponentServiceAces = CisUtility.getInputInt("Opponent service aces", opponentServiceAces);
        }
    }

    /** Send only input fields, never the ID or server-calculated values. */
    public Map<String, Object> toInput() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("teamName", teamName);
        values.put("opponentName", opponentName);
        values.put("matchDate", matchDate);
        values.put("setsPlayed", setsPlayed);
        values.put("teamSetsWon", teamSetsWon);
        values.put("opponentSetsWon", opponentSetsWon);
        values.put("teamPointsScored", teamPointsScored);
        values.put("opponentPointsScored", opponentPointsScored);
        values.put("teamServiceAces", teamServiceAces);
        values.put("opponentServiceAces", opponentServiceAces);
        return values;
    }

    public String summary() {
        return "#" + id + " | " + matchDate + " | " + teamName + " vs " + opponentName;
    }

    @Override
    public String toString() {
        return String.format("%s%nSets played: %d | Sets: %d - %d%n"
                        + "Points: %d - %d | Total: %d%nAces: %d - %d%nWinner: %s%n"
                        + "Team set win: %.2f%% | Team point share: %.2f%%%n"
                        + "Team aces/set: %.2f | Opponent aces/set: %.2f%n",
                summary(), setsPlayed, teamSetsWon, opponentSetsWon, teamPointsScored,
                opponentPointsScored, totalPoints, teamServiceAces, opponentServiceAces,
                winnerName, setWinPercentage, pointSharePercentage, teamAcesPerSet, opponentAcesPerSet);
    }
}
