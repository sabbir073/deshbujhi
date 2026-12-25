package httpapi

import (
	"fmt"
	"strconv"
	"strings"
)

// shareWords writes the texts of shared pages and pictures in one language.
type shareWords struct{ english bool }

var banglaDigits = strings.NewReplacer("0", "০", "1", "১", "2", "২", "3", "৩", "4", "৪", "5", "৫", "6", "৬", "7", "৭", "8", "৮", "9", "৯")

func (w shareWords) language() string { return w.pick("bn", "en") }

func (w shareWords) pick(bangla, english string) string {
	if w.english {
		return english
	}
	return bangla
}

func (w shareWords) digits(text string) string {
	if w.english {
		return text
	}
	return banglaDigits.Replace(text)
}

func (w shareWords) number(n int64) string { return w.digits(strconv.FormatInt(n, 10)) }

// grouped writes a large number the way Bangladesh does: 12,34,567.
func (w shareWords) grouped(n int64) string {
	text := strconv.FormatInt(n, 10)
	if len(text) <= 3 {
		return w.digits(text)
	}
	head, out := text[:len(text)-3], text[len(text)-3:]
	for len(head) > 2 {
		head, out = head[:len(head)-2], head[len(head)-2:]+","+out
	}
	return w.digits(head + "," + out)
}

func (w shareWords) score(correct *int16, questions int32) string {
	if correct == nil {
		return ""
	}
	return w.digits(fmt.Sprintf("%d/%d", *correct, questions))
}

func (w shareWords) round(level, round int, passed bool) string {
	if passed {
		return w.digits(w.pick(fmt.Sprintf("লেভেল %d, রাউন্ড %d পাস!", level, round), fmt.Sprintf("Level %d, round %d passed!", level, round)))
	}
	return w.digits(w.pick(fmt.Sprintf("লেভেল %d, রাউন্ড %d খেললাম", level, round), fmt.Sprintf("I played level %d, round %d", level, round)))
}

func (w shareWords) challenge() string {
	return w.pick("আপনি কতটা পারবেন?", "How many can you get?")
}
