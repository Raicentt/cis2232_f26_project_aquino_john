package ca.hccis.volleyball.controllers;

import ca.hccis.volleyball.bo.VolleyballMatchBO;
import ca.hccis.volleyball.jpa.entity.VolleyballMatch;
import ca.hccis.volleyball.repositories.VolleyballMatchRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Add, view, search, edit and delete completed volleyball matches.
 * @author John Aquino
 * @since 20261112
 */
@Controller
@RequestMapping("/volleyballmatch")
public class VolleyballMatchController {
    private final VolleyballMatchRepository repository;

    /**
     * Set up the repository used by this controller.
     * @param repository match repository
     * @author John Aquino
     * @since 20261209
     */
    public VolleyballMatchController(VolleyballMatchRepository repository) {
        this.repository = repository;
    }

    /**
     * Display all matches or search for a partial team or opponent name.
     * A blank search displays all records.
     * @param search optional name entered on the list page
     * @param model data passed to the list view
     * @return match list view
     * @author John Aquino
     * @since 20261209
     */
    @GetMapping("")
    public String list(@RequestParam(name = "search", defaultValue = "") String search, Model model) {
        String name = search.trim();
        model.addAttribute("search", name);
        if (name.isEmpty()) {
            model.addAttribute("matches", repository.findAll());
        } else {
            model.addAttribute("matches", repository
                    .findByTeamNameContainingIgnoreCaseOrOpponentNameContainingIgnoreCase(name, name));
        }
        return "volleyballmatch/list";
    }

    /**
     * Display a form for a new match.
     * @param model data passed to the form
     * @return add match view
     * @author John Aquino
     * @since 20261209
     */
    @GetMapping("/add")
    public String add(Model model) {
        model.addAttribute("volleyballMatch", new VolleyballMatch());
        return "volleyballmatch/add";
    }

    /**
     * Load an existing match into the add/edit form.
     * @param id match identifier
     * @param model data passed to the form
     * @param redirect message for the list page if the match is missing
     * @return add/edit view or redirect to the list
     * @author John Aquino
     * @since 20261209
     */
    @GetMapping("/edit/{id}")
    public String edit(@PathVariable int id, Model model, RedirectAttributes redirect) {
        var match = repository.findById(id);
        if (match.isEmpty()) {
            redirect.addFlashAttribute("messageError", "Match not found.");
            return "redirect:/volleyballmatch";
        }
        model.addAttribute("volleyballMatch", match.get());
        return "volleyballmatch/add";
    }

    /**
     * Validate field values and business rules before saving a match.
     * @param match entered match values
     * @param bindingResult validation errors
     * @param redirect success message for the list page
     * @return form with errors or redirect to the list
     * @author John Aquino
     * @since 20261209
     */
    @PostMapping("/submit")
    public String submit(@Valid @ModelAttribute("volleyballMatch") VolleyballMatch match,
                         BindingResult bindingResult, RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            return "volleyballmatch/add";
        }
        // Apply the same business rules as REST and GraphQL.
        try {
            VolleyballMatchBO.validateMatch(match);
        } catch (IllegalArgumentException e) {
            bindingResult.reject("match.business", e.getMessage());
            return "volleyballmatch/add";
        }
        // Reuse the existing checks so saved matches remain valid for Sprint 2 reports.
        try {
            VolleyballMatchBO.calculate(match);
        } catch (IllegalArgumentException e) {
            bindingResult.reject("match.scores", "Check the scores: one team must win 3 sets, "
                    + "sets won must add up to sets played, total points must be positive, "
                    + "and aces cannot exceed points.");
            return "volleyballmatch/add";
        }
        if (match.getId() != 0 && !repository.existsById(match.getId())) {
            bindingResult.reject("match.missing", "This match no longer exists. Return to the match list.");
            return "volleyballmatch/add";
        }
        try {
            repository.save(match);
        } catch (DataAccessException e) {
            bindingResult.reject("match.save", "Could not save the match. Check the database and try again.");
            return "volleyballmatch/add";
        }
        redirect.addFlashAttribute("messageSuccess", "Match saved.");
        return "redirect:/volleyballmatch";
    }

    /**
     * Delete an existing match and display the result on the list page.
     * @param id match identifier
     * @param redirect success or error message for the list page
     * @return redirect to the match list
     * @author John Aquino
     * @since 20261209
     */
    @PostMapping("/delete/{id}")
    public String delete(@PathVariable int id, RedirectAttributes redirect) {
        try {
            if (repository.existsById(id)) {
                repository.deleteById(id);
                redirect.addFlashAttribute("messageSuccess", "Match deleted.");
            } else {
                redirect.addFlashAttribute("messageError", "Match not found.");
            }
        } catch (DataAccessException e) {
            redirect.addFlashAttribute("messageError", "Could not delete the match. Try again.");
        }
        return "redirect:/volleyballmatch";
    }
}
