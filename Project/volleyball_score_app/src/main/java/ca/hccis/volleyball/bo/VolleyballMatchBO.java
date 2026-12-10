package ca.hccis.volleyball.bo;

import ca.hccis.volleyball.dao.VolleyballMatchDAO;
import ca.hccis.volleyball.entity.ReportInput;
import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

/**
 * Report processing and completed-match calculations.
 * @author John Aquino
 * @since 20261022
 */
public class VolleyballMatchBO {
    /**
     * Validate report inputs before opening a database connection.
     * @param report criteria from the input form
     * @throws IllegalArgumentException for invalid criteria
     */
    public static void validateCriteria(ReportInput report) {
        if (report.getName().isBlank() || report.getName().length() > 100
                || report.getName().chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Enter a team name of 1 to 100 characters without control characters.");
        }
        try {
            LocalDate start = LocalDate.parse(report.getStartDate());
            LocalDate end = LocalDate.parse(report.getEndDate());
            if (start.getYear() < 1000 || end.getYear() > 9999 || start.isAfter(end)) {
                throw new IllegalArgumentException("Use dates between years 1000 and 9999, with the start on or before the end.");
            }
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Enter a valid start date and end date.");
        }
    }

    /**
     * Retrieve and calculate each row of the report.
     * @param report input criteria
     * @return calculated match rows
     * @throws SQLException when retrieval fails
     */
    public ArrayList<VolleyballMatch> processSelectAllByNameAndDate(ReportInput report)
            throws SQLException {
        validateCriteria(report);
        ArrayList<VolleyballMatch> matches = new VolleyballMatchDAO().selectAllByNameAndDate(
                report.getName(), LocalDate.parse(report.getStartDate()), LocalDate.parse(report.getEndDate()));
        for (VolleyballMatch match : matches) {
            orientForTeam(match, report.getName());
            calculate(match);
        }
        return matches;
    }

    /**
     * Put the selected team first on a detached JDBC report row.
     * This changes report presentation only; the database row is not updated.
     * @author John Aquino
     * @since 20261205
     */
    public static void orientForTeam(VolleyballMatch match, String selectedTeam) {
        if (match.getTeamName().trim().equalsIgnoreCase(selectedTeam.trim())) { return; }
        if (!match.getOpponentName().trim().equalsIgnoreCase(selectedTeam.trim())) { return; }
        String name = match.getTeamName();
        match.setTeamName(match.getOpponentName());
        match.setOpponentName(name);
        int sets = match.getTeamSetsWon();
        match.setTeamSetsWon(match.getOpponentSetsWon());
        match.setOpponentSetsWon(sets);
        int points = match.getTeamPointsScored();
        match.setTeamPointsScored(match.getOpponentPointsScored());
        match.setOpponentPointsScored(points);
        int aces = match.getTeamServiceAces();
        match.setTeamServiceAces(match.getOpponentServiceAces());
        match.setOpponentServiceAces(aces);
    }

    /**
     * Apply Sprint 5 business rules before adding or updating a completed match.
     * @param match match to validate after field validation
     * @throws IllegalArgumentException when the date or team names are invalid
     * @author John Aquino
     * @since 20261209
     */
    public static void validateMatch(VolleyballMatch match) {
        if (match.getMatchDate() == null) {
            throw new IllegalArgumentException("Enter the match date.");
        }
        if (match.getMatchDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Match date cannot be in the future.");
        }
        if (match.getTeamName() == null || match.getOpponentName() == null
                || match.getTeamName().isBlank() || match.getOpponentName().isBlank()) {
            throw new IllegalArgumentException("Enter both team names.");
        }
        if (match.getTeamName().trim().equalsIgnoreCase(match.getOpponentName().trim())) {
            throw new IllegalArgumentException("Team and opponent must have different names.");
        }
    }

    /**
     * Calculate results only for consistent completed best-of-five matches.
     * @param match database match to calculate
     * @throws IllegalArgumentException when stored data is inconsistent
     */
    public static void calculate(VolleyballMatch match) {
        boolean teamWon = match.getTeamSetsWon() == 3
                && match.getOpponentSetsWon() >= 0 && match.getOpponentSetsWon() <= 2;
        boolean opponentWon = match.getOpponentSetsWon() == 3
                && match.getTeamSetsWon() >= 0 && match.getTeamSetsWon() <= 2;
        long totalPoints = (long) match.getTeamPointsScored() + match.getOpponentPointsScored();
        if ((!teamWon && !opponentWon) || match.getSetsPlayed() < 3 || match.getSetsPlayed() > 5
                || match.getSetsPlayed() != match.getTeamSetsWon() + match.getOpponentSetsWon()
                || match.getTeamPointsScored() < 0 || match.getOpponentPointsScored() < 0 || totalPoints <= 0
                || match.getTeamServiceAces() < 0 || match.getOpponentServiceAces() < 0
                || match.getTeamServiceAces() > match.getTeamPointsScored()
                || match.getOpponentServiceAces() > match.getOpponentPointsScored()) {
            throw new IllegalArgumentException("Match #" + match.getId()
                    + " contains inconsistent scores. Correct the database record before reporting.");
        }
        match.setWinnerName(teamWon ? match.getTeamName() : match.getOpponentName());
        match.setTotalPoints(totalPoints);
        match.setSetWinPercentage(100.0 * match.getTeamSetsWon() / match.getSetsPlayed());
        match.setPointSharePercentage(100.0 * match.getTeamPointsScored() / totalPoints);
        match.setTeamAcesPerSet((double) match.getTeamServiceAces() / match.getSetsPlayed());
        match.setOpponentAcesPerSet((double) match.getOpponentServiceAces() / match.getSetsPlayed());
    }
}
