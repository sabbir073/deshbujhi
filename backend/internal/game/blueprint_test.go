package game

import (
	"testing"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

func bank(n int, difficulty int16, subject int32, kind store.QuestionType) []candidate {
	out := make([]candidate, n)
	for i := range out {
		s := subject
		out[i] = candidate{id: uuid.New(), difficulty: difficulty, subjectID: &s, kind: kind}
	}
	return out
}

func countBy[T comparable](ids []uuid.UUID, of map[uuid.UUID]candidate, key func(candidate) T) map[T]int {
	counts := map[T]int{}
	for _, id := range ids {
		counts[key(of[id])]++
	}
	return counts
}

func index(cs []candidate) map[uuid.UUID]candidate {
	m := make(map[uuid.UUID]candidate, len(cs))
	for _, c := range cs {
		m[c.id] = c
	}
	return m
}

func TestDrawRoundsFollowsMix(t *testing.T) {
	var cs []candidate
	for subject := int32(1); subject <= 10; subject++ {
		cs = append(cs, bank(6, 1, subject, store.QuestionTypeMcq)...)
		cs = append(cs, bank(3, 2, subject, store.QuestionTypeMcq)...)
		cs = append(cs, bank(1, 3, subject, store.QuestionTypeMcq)...)
	}
	of := index(cs)
	ids := drawRounds(cs, 5, 10, []int16{6, 3, 1, 0, 0})
	if len(ids) != 50 {
		t.Fatalf("got %d questions, want 50", len(ids))
	}
	seen := map[uuid.UUID]bool{}
	for r := range 5 {
		round := ids[r*10 : r*10+10]
		got := countBy(round, of, func(c candidate) int16 { return c.difficulty })
		if got[1] != 6 || got[2] != 3 || got[3] != 1 {
			t.Errorf("round %d has difficulties %v, want 6, 3 and 1", r+1, got)
		}
		for subject, n := range countBy(round, of, func(c candidate) int32 { return *c.subjectID }) {
			if n > maxPerSubject {
				t.Errorf("round %d has %d questions of subject %d", r+1, n, subject)
			}
		}
		for _, id := range round {
			if seen[id] {
				t.Errorf("question %s drawn twice", id)
			}
			seen[id] = true
		}
	}
}

func TestDrawRoundsLimitsTrueFalseAndFacts(t *testing.T) {
	fact := uuid.New()
	var cs []candidate
	for i := range 6 {
		s := int32(i)
		cs = append(cs, candidate{id: uuid.New(), difficulty: 1, subjectID: &s, kind: store.QuestionTypeTrueFalse})
	}
	for i := range 3 {
		s := int32(10 + i)
		cs = append(cs, candidate{id: uuid.New(), difficulty: 1, subjectID: &s, factCardID: &fact, kind: store.QuestionTypeMcq})
	}
	cs = append(cs, bank(3, 1, 20, store.QuestionTypeMcq)...)
	cs = append(cs, bank(3, 1, 21, store.QuestionTypeMcq)...)
	of := index(cs)

	round := drawRounds(cs, 1, 10, []int16{10, 0, 0, 0, 0})
	if len(round) != 10 {
		t.Fatalf("got %d questions, want 10", len(round))
	}
	kinds := countBy(round, of, func(c candidate) store.QuestionType { return c.kind })
	if kinds[store.QuestionTypeTrueFalse] > maxTrueFalse+1 {
		t.Errorf("%d true or false questions", kinds[store.QuestionTypeTrueFalse])
	}
	facts := 0
	for _, id := range round {
		if f := of[id].factCardID; f != nil && *f == fact {
			facts++
		}
	}
	if facts > 1 {
		t.Errorf("%d questions on one fact, want 1", facts)
	}
}

func TestDrawRoundsFillsFromUnevenBank(t *testing.T) {
	// A zone 1 level whose bank holds only easy questions still fills every round.
	cs := bank(60, 1, 1, store.QuestionTypeMcq)
	ids := drawRounds(cs, 5, 10, []int16{8, 2, 0, 0, 0})
	if len(ids) != 50 {
		t.Fatalf("got %d questions, want 50", len(ids))
	}
}

func TestDrawRoundsKeepsPreferenceWithoutMix(t *testing.T) {
	cs := bank(12, 4, 1, store.QuestionTypeMcq)
	ids := drawRounds(cs, 1, 10, nil)
	for i, id := range ids {
		if id != cs[i].id {
			t.Fatalf("question %d is not the next best one", i+1)
		}
	}
}

func TestDrawRoundsShortBank(t *testing.T) {
	cs := bank(25, 1, 1, store.QuestionTypeMcq)
	if got := len(drawRounds(cs, 5, 10, nil)); got != 25 {
		t.Fatalf("got %d questions, want 25", got)
	}
}

func TestUsableMix(t *testing.T) {
	if usableMix([]int16{8, 2, 0, 0, 0}, 10) == nil {
		t.Error("a mix that fits a round was refused")
	}
	if usableMix([]int16{8, 2, 0, 0, 0}, 12) != nil {
		t.Error("a mix for 10 questions was used for 12")
	}
	if usableMix(nil, 10) != nil {
		t.Error("an empty mix was used")
	}
}
