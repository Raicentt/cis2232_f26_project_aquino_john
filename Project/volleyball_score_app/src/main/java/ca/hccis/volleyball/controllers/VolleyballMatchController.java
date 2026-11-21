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

/** Add, view, edit and delete matches.
 * @author John Aquino
 * @since 20261112
 */
@Controller
@RequestMapping("/volleyballmatch")
public class VolleyballMatchController {
    private final VolleyballMatchRepository repository;

    public VolleyballMatchController(VolleyballMatchRepository repository) {
        this.repository = repository;
    }

    @GetMapping("")
    public String list(Model model) {
        model.addAttribute("matches", repository.findAll());
        return "volleyballmatch/list";
    }

    @GetMapping("/add")
    public String add(Model model) {
        model.addAttribute("volleyballMatch", new VolleyballMatch());
        return "volleyballmatch/add";
    }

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

    @PostMapping("/submit")
    public String submit(@Valid @ModelAttribute("volleyballMatch") VolleyballMatch match,
                         BindingResult bindingResult, RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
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
