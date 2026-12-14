import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Main {

    public static void main(String[] args) {

        Config config = new Config();
        FootballApi footballApi = new FootballApi(config);
        GoogleSheets googleSheets = new GoogleSheets(config);

        LocalDate today = LocalDate.now();

        // Monday -> Sunday containing today
        LocalDate from = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate to = from.plusDays(6);

        System.out.println("Today: " + today);
        System.out.println("Week: " + from + " -> " + to);

        // Fixtures + results for the whole week
        System.out.println("FIXTURES:");
        syncMatches(footballApi.getFixtures(from, to), googleSheets);

        // Results look back a rolling 7 days, so a Monday run still picks up the weekend just gone
        System.out.println("RESULTS:");
        syncMatches(footballApi.getResults(today.minusDays(7), today), googleSheets);

        // On Mondays, also pre-load next week's fixtures
        if (today.getDayOfWeek() == DayOfWeek.MONDAY) {
            LocalDate nextFrom = from.plusDays(7);
            LocalDate nextTo = to.plusDays(7);

            System.out.println("NEXT WEEK: " + nextFrom + " -> " + nextTo);

            List<Match> nextMatches = footballApi.getFixtures(nextFrom, nextTo);
            nextMatches.sort(Comparator.comparing(Match::getRawMatchDate));
            syncMatches(nextMatches, googleSheets);
        }
    }

    private static void syncMatches(List<Match> matches, GoogleSheets googleSheets) {
        for (Match match : matches) {
            String matchName = match.getHomeTeam().getTeamName()
                    + " vs "
                    + match.getAwayTeam().getTeamName();

            System.out.println(
                    "Match: " + matchName
                            + " - Score: " + match.getScore()
                            + " - Status: " + match.getStatus()
                            + " - Date: " + match.getMatchDate()
            );

            googleSheets.updateOrAddMatch(
                    matchName,
                    match.getStatus(),
                    match.getMatchDate(),
                    match.getScore()
            );
        }
    }
}