package game

import "testing"

func TestLeagueEnding(t *testing.T) {
	cases := []struct {
		name            string
		tier, rank, xp  int
		outcome         LeagueOutcome
		tierAfter, coin int
	}{
		{"the best seven move up", 2, 7, 400, LeaguePromoted, 3, 50},
		{"the eighth stays", 2, 8, 390, LeagueStayed, 2, 20},
		{"the last five of a full group move down", 2, 26, 90, LeagueDemoted, 1, 10},
		{"the twenty-fifth stays", 2, 25, 95, LeagueStayed, 2, 20},
		{"nobody moves down from the lowest league", 1, 30, 10, LeagueStayed, 1, 20},
		{"nobody moves up from the highest league", 5, 1, 900, LeagueStayed, 5, 20},
		{"a place at the top without XP is not a promotion", 1, 1, 0, LeagueStayed, 1, 0},
		{"moving down without XP wins no coins", 3, 27, 0, LeagueDemoted, 2, 0},
	}
	for _, c := range cases {
		t.Run(c.name, func(t *testing.T) {
			outcome, tierAfter, coins := leagueEnding(c.tier, c.rank, c.xp)
			if outcome != c.outcome || tierAfter != c.tierAfter || coins != c.coin {
				t.Errorf("got %s, tier %d, %d coins; want %s, tier %d, %d coins",
					outcome, tierAfter, coins, c.outcome, c.tierAfter, c.coin)
			}
		})
	}
}
