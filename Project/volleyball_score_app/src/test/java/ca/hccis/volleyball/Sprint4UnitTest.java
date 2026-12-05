package ca.hccis.volleyball;

import ca.hccis.volleyball.bo.VolleyballMatchBO;
import ca.hccis.volleyball.entity.VolleyballMatchInput;
import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import ca.hccis.volleyball.rest.ApiExceptionHandler;
import ca.hccis.volleyball.rest.VolleyballMatchRestController;
import ca.hccis.volleyball.service.VolleyballMatchService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Four Sprint 4 unit tests, including two REST controller tests.
 * @author John Aquino
 * @since 20261202
 */
class Sprint4UnitTest {
    static VolleyballMatch sample() {
        return new VolleyballMatchInput("Hurricanes", "Eagles", "2026-10-01", 4, 3, 1, 95, 85, 8, 4).toEntity();
    }
    @Test
    void calculatesCompletedMatchStatistics() {
        VolleyballMatch match = sample();
        VolleyballMatchBO.calculate(match);
        assertEquals("Hurricanes", match.getWinnerName());
        assertEquals(180, match.getTotalPoints());
        assertEquals(75.0, match.getSetWinPercentage(), 0.001);
        assertEquals(100.0 * 95 / 180, match.getPointSharePercentage(), 0.001);
        assertEquals(2.0, match.getTeamAcesPerSet(), 0.001);
    }
    @Test
    void reportUsesSelectedOpponentPerspective() {
        VolleyballMatch match = sample();
        VolleyballMatchBO.orientForTeam(match, " eAgLeS ");
        VolleyballMatchBO.calculate(match);
        assertEquals("Eagles", match.getTeamName());
        assertEquals(85, match.getTeamPointsScored());
        assertEquals(25.0, match.getSetWinPercentage(), 0.001);
        assertEquals(1.0, match.getTeamAcesPerSet(), 0.001);
        assertEquals("Hurricanes", match.getWinnerName());
    }
    @Test
    void restGetOneReturns404ForMissingMatch() throws Exception {
        VolleyballMatchService service = mock(VolleyballMatchService.class);
        when(service.getById(999)).thenThrow(new EntityNotFoundException("Match 999 not found."));
        var mvc = MockMvcBuilders.standaloneSetup(new VolleyballMatchRestController(service))
                .setControllerAdvice(new ApiExceptionHandler()).build();
        mvc.perform(get("/api/VolleyballMatchService/v1/volleyballMatches/999"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("Match 999 not found."));
    }
    @Test
    void restPostReturns400ForInvalidScores() throws Exception {
        VolleyballMatchService service = mock(VolleyballMatchService.class);
        when(service.create(any())).thenThrow(new IllegalArgumentException("Sets must add up."));
        var mvc = MockMvcBuilders.standaloneSetup(new VolleyballMatchRestController(service))
                .setControllerAdvice(new ApiExceptionHandler()).build();
        mvc.perform(post("/api/VolleyballMatchService/v1/volleyballMatches")
                .contentType("application/json").content("""
                {"teamName":"Hurricanes","opponentName":"Eagles","matchDate":"2026-10-01",
                 "setsPlayed":4,"teamSetsWon":3,"opponentSetsWon":0,
                 "teamPointsScored":95,"opponentPointsScored":85,"teamServiceAces":8,"opponentServiceAces":4}
                """))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Sets must add up."));
        verify(service).create(any());
    }
}
