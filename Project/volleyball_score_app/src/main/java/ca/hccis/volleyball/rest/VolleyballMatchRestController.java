package ca.hccis.volleyball.rest;

import ca.hccis.volleyball.entity.VolleyballMatchInput;
import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import ca.hccis.volleyball.service.VolleyballMatchService;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.info.Info;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/** Sprint 4 REST services
 * @author John Aquino
 * @since 20261201
 */
@RestController
@OpenAPIDefinition(info = @Info(title = "Volleyball Match Service", version = "1",
        description = "View, add, update and delete completed volleyball matches."))
@RequestMapping("/api/VolleyballMatchService/v1/volleyballMatches")
public class VolleyballMatchRestController {
    private final VolleyballMatchService service;
    public VolleyballMatchRestController(VolleyballMatchService service) { this.service = service; }

    @Operation(summary = "Get all matches; an empty database returns an empty list")
    @GetMapping
    public ResponseEntity<List<VolleyballMatch>> getAll() { return ResponseEntity.ok(service.getAll()); }

    @Operation(summary = "Get one match; returns 404 when missing")
    @GetMapping("/{id}")
    public ResponseEntity<VolleyballMatch> getById(@PathVariable int id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @Operation(summary = "Add a match; returns 201 or 400 for invalid input")
    @PostMapping
    public ResponseEntity<VolleyballMatch> create(@Valid @RequestBody VolleyballMatchInput input) {
        VolleyballMatch saved = service.create(input);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri()).body(saved);
    }

    @Operation(summary = "Update an existing match")
    @PutMapping("/{id}")
    public ResponseEntity<VolleyballMatch> update(@PathVariable int id,
                                                @Valid @RequestBody VolleyballMatchInput input) {
        return ResponseEntity.ok(service.update(id, input));
    }

    @Operation(summary = "Delete a match; returns 204 or 404 when missing")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
