package ca.hccis.volleyball.entity;

import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

/** Input shared by REST and GraphQL. Boxed numbers distinguish missing values from zero.
 * @author John Aquino
 * @since 20261201
 */
public record VolleyballMatchInput(
        @NotBlank @Size(max = 100) String teamName,
        @NotBlank @Size(max = 100) String opponentName,
        @NotBlank String matchDate,
        @NotNull @Min(3) @Max(5) Integer setsPlayed,
        @NotNull @Min(0) @Max(3) Integer teamSetsWon,
        @NotNull @Min(0) @Max(3) Integer opponentSetsWon,
        @NotNull @Min(0) Integer teamPointsScored,
        @NotNull @Min(0) Integer opponentPointsScored,
        @NotNull @Min(0) Integer teamServiceAces,
        @NotNull @Min(0) Integer opponentServiceAces) {

    /** Convert validated input to a new entity; IDs and calculated fields are server controlled. */
    public VolleyballMatch toEntity() {
        VolleyballMatch match = new VolleyballMatch();
        match.setTeamName(teamName.trim());
        match.setOpponentName(opponentName.trim());
        try {
            LocalDate date = LocalDate.parse(matchDate);
            if (date.getYear() < 1000 || date.getYear() > 9999) {
                throw new IllegalArgumentException("Use a match date between years 1000 and 9999.");
            }
            match.setMatchDate(date);
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalArgumentException("Use a valid match date in yyyy-MM-dd format.");
        }
        match.setSetsPlayed(setsPlayed);
        match.setTeamSetsWon(teamSetsWon);
        match.setOpponentSetsWon(opponentSetsWon);
        match.setTeamPointsScored(teamPointsScored);
        match.setOpponentPointsScored(opponentPointsScored);
        match.setTeamServiceAces(teamServiceAces);
        match.setOpponentServiceAces(opponentServiceAces);
        return match;
    }
}
