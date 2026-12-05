package ca.hccis.volleyball.graphql;

import ca.hccis.volleyball.entity.VolleyballMatchInput;
import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import ca.hccis.volleyball.service.VolleyballMatchService;
import graphql.GraphQLError;
import graphql.schema.DataFetchingEnvironment;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Controller;

import java.util.List;

/** GraphQL view/add operations follow the reference @QueryMapping/@MutationMapping pattern.
 * @author John Aquino
 * @since 20261201
 */
@Controller
public class VolleyballMatchGraphQLController {
    private final VolleyballMatchService service;
    public VolleyballMatchGraphQLController(VolleyballMatchService service) { this.service = service; }
    @QueryMapping
    public List<VolleyballMatch> matches() { return service.getAll(); }
    @QueryMapping
    public VolleyballMatch matchById(@Argument int id) { return service.getById(id); }
    @MutationMapping
    public VolleyballMatch createMatch(@Argument VolleyballMatchInput input) { return service.create(input); }
    @GraphQlExceptionHandler
    public GraphQLError invalid(IllegalArgumentException ex, DataFetchingEnvironment environment) {
        return GraphQLError.newError().errorType(ErrorType.BAD_REQUEST).message(ex.getMessage())
                .path(environment.getExecutionStepInfo().getPath()).build();
    }
    @GraphQlExceptionHandler
    public GraphQLError invalidFields(ConstraintViolationException ex, DataFetchingEnvironment environment) {
        return GraphQLError.newError().errorType(ErrorType.BAD_REQUEST).message(ex.getMessage())
                .path(environment.getExecutionStepInfo().getPath()).build();
    }
    @GraphQlExceptionHandler
    public GraphQLError missing(EntityNotFoundException ex, DataFetchingEnvironment environment) {
        return GraphQLError.newError().errorType(ErrorType.NOT_FOUND).message(ex.getMessage())
                .path(environment.getExecutionStepInfo().getPath()).build();
    }
}
