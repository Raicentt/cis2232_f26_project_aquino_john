package ca.hccis.volleyball.repositories;

import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import org.springframework.data.repository.CrudRepository;

/** Sprint 3 database operations.
 * @author John Aquino
 * @since 20261112
 */
public interface VolleyballMatchRepository extends CrudRepository<VolleyballMatch, Integer> {
}
