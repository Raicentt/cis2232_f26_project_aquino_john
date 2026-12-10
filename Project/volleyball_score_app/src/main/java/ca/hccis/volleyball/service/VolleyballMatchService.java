package ca.hccis.volleyball.service;

import ca.hccis.volleyball.bo.VolleyballMatchBO;
import ca.hccis.volleyball.entity.VolleyballMatchInput;
import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import ca.hccis.volleyball.repositories.VolleyballMatchRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

/** Shared persistence and validation for REST and GraphQL.
 * @author John Aquino
 * @since 20261201
 */
@Service
@Transactional
public class VolleyballMatchService {
    private final VolleyballMatchRepository repository;
    private final Validator validator;
    public VolleyballMatchService(VolleyballMatchRepository repository, Validator validator) {
        this.repository = repository;
        this.validator = validator;
    }
    @Transactional(readOnly = true)
    public List<VolleyballMatch> getAll() {
        List<VolleyballMatch> matches = new ArrayList<>();
        repository.findAll().forEach(match -> {
            VolleyballMatchBO.calculate(match);
            matches.add(match);
        });
        return matches;
    }
    @Transactional(readOnly = true)
    public VolleyballMatch getById(int id) {
        VolleyballMatch match = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Match " + id + " not found."));
        VolleyballMatchBO.calculate(match);
        return match;
    }
    public VolleyballMatch create(VolleyballMatchInput input) {
        return repository.save(validatedEntity(input));
    }
    public VolleyballMatch update(int id, VolleyballMatchInput input) {
        if (!repository.existsById(id)) { throw new EntityNotFoundException("Match " + id + " not found."); }
        VolleyballMatch match = validatedEntity(input);
        match.setId(id);
        return repository.save(match);
    }
    public void delete(int id) {
        VolleyballMatch match = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Match " + id + " not found."));
        repository.delete(match);
    }
    private VolleyballMatch validatedEntity(VolleyballMatchInput input) {
        if (input == null) { throw new IllegalArgumentException("Match input is required."); }
        var errors = validator.validate(input);
        if (!errors.isEmpty()) { throw new ConstraintViolationException(errors); }
        VolleyballMatch match = input.toEntity();
        VolleyballMatchBO.validateMatch(match);
        VolleyballMatchBO.calculate(match);
        return match;
    }
}
