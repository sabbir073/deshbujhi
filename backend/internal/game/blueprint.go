package game

import (
	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

// The limits that keep a round varied. They give way when a bank is too small or too
// uneven to meet them, so a round is never blocked by them.
const (
	maxPerSubject   = 3
	maxTrueFalse    = 2
	difficultySteps = 5
)

// candidate is a question a draw may pick. Candidates come best first.
type candidate struct {
	id         uuid.UUID
	difficulty int16
	// subjectID is the question's topic, if it has one. Areas are not limited.
	subjectID  *int32
	factCardID *uuid.UUID
	kind       store.QuestionType
}

func candidatesOf(rows []store.PickQuestionsRow) []candidate {
	out := make([]candidate, len(rows))
	for i, row := range rows {
		out[i] = candidate{id: row.ID, difficulty: row.Difficulty, subjectID: row.TopicID, factCardID: row.FactCardID, kind: row.Type}
	}
	return out
}

// usableMix gives the questions per difficulty step a round should hold, or nil when the
// zone's mix does not fit a round of this size.
func usableMix(mix []int16, perRound int) []int {
	if len(mix) != difficultySteps {
		return nil
	}
	quota := make([]int, difficultySteps)
	total := 0
	for i, n := range mix {
		if n < 0 {
			return nil
		}
		quota[i] = int(n)
		total += int(n)
	}
	if total != perRound {
		return nil
	}
	return quota
}

// drawRounds picks the questions of the given number of rounds, round after round, so
// that each round follows the difficulty mix, holds at most three questions of a subject
// and two true or false questions, and never asks two questions written from one fact.
// The result lists the rounds one after the other. It is shorter than asked only when
// the bank holds too few questions.
func drawRounds(candidates []candidate, rounds, perRound int, mix []int16) []uuid.UUID {
	quota := usableMix(mix, perRound)
	used := make(map[uuid.UUID]bool, rounds*perRound)
	picked := make([]uuid.UUID, 0, rounds*perRound)
	for range rounds {
		round := newRoundDraw(quota)
		// Each pass lets go of more of the rules, so a small or uneven bank still fills
		// the round with the best questions it has.
		for strictness := 3; strictness >= 0 && len(round.ids) < perRound; strictness-- {
			for _, c := range candidates {
				if len(round.ids) == perRound {
					break
				}
				if used[c.id] || !round.allows(c, strictness) {
					continue
				}
				round.add(c)
				used[c.id] = true
			}
		}
		if len(round.ids) < perRound {
			return append(picked, round.ids...)
		}
		picked = append(picked, round.ids...)
	}
	return picked
}

type roundDraw struct {
	ids       []uuid.UUID
	quota     []int
	subjects  map[int32]int
	facts     map[uuid.UUID]bool
	trueFalse int
}

func newRoundDraw(quota []int) *roundDraw {
	var left []int
	if quota != nil {
		left = append([]int(nil), quota...)
	}
	return &roundDraw{quota: left, subjects: map[int32]int{}, facts: map[uuid.UUID]bool{}}
}

// allows says whether the round may take the candidate. Strictness 3 keeps every rule;
// 2 drops the difficulty mix; 1 also drops the subject and true or false limits;
// 0 also allows a second question on the same fact.
func (r *roundDraw) allows(c candidate, strictness int) bool {
	if strictness >= 3 && r.quota != nil {
		step := int(c.difficulty) - 1
		if step < 0 || step >= len(r.quota) || r.quota[step] == 0 {
			return false
		}
	}
	if strictness >= 2 {
		if c.subjectID != nil && r.subjects[*c.subjectID] >= maxPerSubject {
			return false
		}
		if c.kind == store.QuestionTypeTrueFalse && r.trueFalse >= maxTrueFalse {
			return false
		}
	}
	if strictness >= 1 && c.factCardID != nil && r.facts[*c.factCardID] {
		return false
	}
	return true
}

func (r *roundDraw) add(c candidate) {
	r.ids = append(r.ids, c.id)
	if step := int(c.difficulty) - 1; r.quota != nil && step >= 0 && step < len(r.quota) && r.quota[step] > 0 {
		r.quota[step]--
	}
	if c.subjectID != nil {
		r.subjects[*c.subjectID]++
	}
	if c.factCardID != nil {
		r.facts[*c.factCardID] = true
	}
	if c.kind == store.QuestionTypeTrueFalse {
		r.trueFalse++
	}
}
