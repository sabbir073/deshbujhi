package sharecard

import (
	"bytes"
	"image/jpeg"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

// Set SHARECARD_OUT to a folder to look at the pictures this test draws.
func TestDraw(t *testing.T) {
	lit := map[int]int{}
	for id := 1; id <= 64; id++ {
		lit[id] = id * 37 % 101
	}
	cards := map[string]Card{
		"round": {Scene: 1, Avatar: "rafi", Name: "মাহেদী হাসান", Title: "লেভেল ৩, রাউন্ড ২ পাস!", Big: "৯/১০", Line: "আপনি কতটা পারবেন?", Stars: 2},
		"long": {
			Scene: 12, Avatar: "nusrat", Name: strings.Repeat("Bir Shreshtha Matiur ", 4), Stars: -1,
			Title: "জাতীয় মানবাধিকার কমিশন ও ভোক্তা অধিকার সংরক্ষণ অধিদপ্তরের কার্ড জিতেছেন",
			Line:  "পণ্য কিনে ঠকলে, ওজনে কম পেলে বা মেয়াদ পেরোনো জিনিস পেলে এখানে অভিযোগ করা যায়। অভিযোগ প্রমাণ হলে জরিমানার একটি অংশ অভিযোগকারী পান।",
		},
		"empty": {Scene: 99, Stars: -1},
		"map": {
			Avatar: "rafi", Name: "মাহেদী হাসান", Title: "দেশ আলোয় ভরে উঠছে", Big: "ঢাকা: আমার আলো ১,২৪০",
			Line: "প্রতিটি সঠিক উত্তরে জেলা আলোকিত হয়।", Map: &Map{Percent: lit, Mine: 18},
		},
	}
	sizes := map[Format][2]int{Wide: {1200, 630}, Square: {1080, 1080}}
	for name, card := range cards {
		for format, size := range sizes {
			raw, err := Draw(card, format)
			if err != nil {
				t.Fatalf("%s %s: %v", name, format, err)
			}
			got, err := jpeg.DecodeConfig(bytes.NewReader(raw))
			if err != nil || got.Width != size[0] || got.Height != size[1] {
				t.Errorf("%s %s is %dx%d, %v", name, format, got.Width, got.Height, err)
			}
			// Chat apps leave out a preview that is too large.
			if len(raw) > 300<<10 {
				t.Errorf("%s %s has %d bytes", name, format, len(raw))
			}
			if folder := os.Getenv("SHARECARD_OUT"); folder != "" {
				if err := os.WriteFile(filepath.Join(folder, name+"_"+string(format)+".jpg"), raw, 0o600); err != nil {
					t.Fatal(err)
				}
			}
		}
	}
}
