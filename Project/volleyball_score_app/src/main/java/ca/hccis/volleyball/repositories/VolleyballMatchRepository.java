package ca.hccis.volleyball.repositories;

import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

/** Database operations for volleyball matches.
 * @author John Aquino
 * @since 20261112
 */
public interface VolleyballMatchRepository extends CrudRepository<VolleyballMatch, Integer> {
    /**
     * Find matches containing the entered name on either side.
     * @param teamName partial team name
     * @param opponentName partial opponent name
     * @return matching records, ignoring case
     * @author John Aquino
     * @since 20261209
     */
    List<VolleyballMatch> findByTeamNameContainingIgnoreCaseOrOpponentNameContainingIgnoreCase(
            String teamName, String opponentName);
}
