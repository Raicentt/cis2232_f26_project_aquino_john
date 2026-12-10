package info.hccis.main;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import info.hccis.model.jpa.VolleyballMatch;
import info.hccis.student.util.CisUtility;
import info.hccis.student.util.UtilityRest;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Independent console application which consumes the Volleyball REST services.
 * @author John Aquino
 * @since 20261210
 */
public class Controller {
    public static final String MENU = "\nMain Menu\nA) Add\nU) Update\nV) View\nD) Delete\nX) eXit";
    private static final String URL_STRING = "http://localhost:8080/api/VolleyballMatchService/v1/volleyballMatches";
    private static final Gson GSON = new Gson();

    public static void main(String[] args) {
        System.out.println("Volleyball Score App - REST Client");
        boolean endProgram = false;
        while (!endProgram) {
            System.out.println(MENU);
            try {
                String choice = CisUtility.getInputString("Choice: ").toUpperCase(Locale.ROOT);
                switch (choice) {
                    case "A": create(); break;
                    case "U": update(); break;
                    case "V": view(false); break;
                    case "D": delete(); break;
                    case "X": endProgram = true; break;
                    default: System.out.println("INVALID OPTION");
                }
            } catch (IOException | JsonParseException ex) {
                System.out.println("Unable to complete request: " + ex.getMessage());
                System.out.println("Check the input and make sure the web app is running on port 8080.");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                endProgram = true;
            } catch (NoSuchElementException ex) {
                endProgram = true;
            }
        }
        System.out.println("Goodbye!");
    }

    /** Add a new match using POST and display the returned record. */
    public static void create() throws IOException, InterruptedException {
        VolleyballMatch match = new VolleyballMatch();
        match.getInformation();
        String response = UtilityRest.addUsingRest(URL_STRING, GSON.toJson(match.toInput()));
        System.out.println("Added match:\n" + GSON.fromJson(response, VolleyballMatch.class));
    }

    /** Select an existing match and send the changed input using PUT. */
    public static void update() throws IOException, InterruptedException {
        Map<Integer, VolleyballMatch> matches = view(true);
        if (matches.isEmpty()) { return; }
        int id = CisUtility.getInputInt("Which ID to update? ");
        if (!matches.containsKey(id)) {
            System.out.println("Match not found.");
            return;
        }
        String existing = UtilityRest.getJsonFromRest(URL_STRING + "/" + id);
        VolleyballMatch match = GSON.fromJson(existing, VolleyballMatch.class);
        match.getInformation();
        String response = UtilityRest.updateUsingRest(URL_STRING + "/" + id, GSON.toJson(match.toInput()));
        System.out.println("Updated match:\n" + GSON.fromJson(response, VolleyballMatch.class));
    }

    /** Retrieve all matches as JSON and display the deserialized match objects. */
    public static Map<Integer, VolleyballMatch> view(boolean condensed) throws IOException, InterruptedException {
        String response = UtilityRest.getJsonFromRest(URL_STRING);
        VolleyballMatch[] matches = GSON.fromJson(response, VolleyballMatch[].class);
        Map<Integer, VolleyballMatch> matchesMap = new LinkedHashMap<>();
        for (VolleyballMatch match : matches) {
            matchesMap.put(match.getId(), match);
            System.out.println(condensed ? match.summary() : match.toString());
        }
        if (matchesMap.isEmpty()) { System.out.println("No matches found."); }
        return matchesMap;
    }

    /** Delete a selected match only after confirmation. */
    public static void delete() throws IOException, InterruptedException {
        Map<Integer, VolleyballMatch> matches = view(true);
        if (matches.isEmpty()) { return; }
        int id = CisUtility.getInputInt("Which ID to delete? ");
        if (!matches.containsKey(id)) {
            System.out.println("Match not found.");
            return;
        }
        System.out.println(matches.get(id).summary());
        if (CisUtility.getInputString("Delete this match (Y/N)? ").equalsIgnoreCase("Y")) {
            UtilityRest.deleteUsingRest(URL_STRING, id);
            System.out.println("Deleted match #" + id);
        } else {
            System.out.println("Delete cancelled.");
        }
    }
}
