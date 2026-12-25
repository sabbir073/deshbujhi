package sharecard

import (
	"bytes"
	"image"
	"image/color"
	"image/draw"
	"strings"
	"sync"

	"github.com/go-text/typesetting/di"
	"github.com/go-text/typesetting/font"
	ot "github.com/go-text/typesetting/font/opentype"
	"github.com/go-text/typesetting/language"
	"github.com/go-text/typesetting/shaping"
	"golang.org/x/image/math/fixed"
	"golang.org/x/image/vector"
)

// The font of the app, which has Bangla and Latin letters in every weight. Bangla letters join
// and change places, so the text goes through a real shaper and not letter by letter.
var loadFont = sync.OnceValues(func() (*font.Font, error) {
	raw, err := art.ReadFile("art/noto_serif_bengali.ttf")
	if err != nil {
		return nil, err
	}
	face, err := font.ParseTTF(bytes.NewReader(raw))
	if err != nil {
		return nil, err
	}
	// The font swaps a few glyphs at some weights. The shaping library takes that table for an
	// instruction to skip every other rule, and then no Bangla letters join. We do without it.
	face.Font.GSUB.FeatureVariations = nil
	return face.Font, nil
})

type textStyle struct {
	// The text is drawn in size, and smaller down to minSize when it does not fit in its lines.
	size, minSize float32
	weight        float32
	color         color.Color
	lines         int
}

const lineHeight = 1.28

// pen draws onto one picture. It must not be shared between goroutines.
type pen struct {
	canvas    *image.RGBA
	face      *font.Face
	shaper    shaping.HarfbuzzShaper
	segmenter shaping.Segmenter
}

func newPen(canvas *image.RGBA) (*pen, error) {
	loaded, err := loadFont()
	if err != nil {
		return nil, err
	}
	return &pen{canvas: canvas, face: font.NewFace(loaded)}, nil
}

// write draws text into box, starting at its left edge and standing in the middle of its height.
// It returns where the longest line ends.
func (p *pen) write(text string, box image.Rectangle, style textStyle) int {
	text = strings.Join(strings.Fields(text), " ")
	if text == "" || style.lines < 1 {
		return box.Min.X
	}
	p.face.SetVariations([]font.Variation{{Tag: ot.MustNewTag("wght"), Value: style.weight}})

	size := style.size
	lines, fits := p.wrap(text, size, box.Dx(), style.lines)
	for !fits && size > style.minSize {
		size -= 2
		lines, fits = p.wrap(text, size, box.Dx(), style.lines)
	}

	step := size * lineHeight
	top := float32(box.Min.Y) + (float32(box.Dy())-step*float32(len(lines)))/2
	end := box.Min.X
	for i, words := range lines {
		// The letters of this font stand about three quarters of the size above the base line.
		baseline := top + step*float32(i) + (step+size*0.62)/2
		end = max(end, box.Min.X+p.line(words, float32(box.Min.X), baseline, size, style.color))
	}
	return end
}

// wrap breaks text into lines of at most width. It reports false when a line had to be cut.
func (p *pen) wrap(text string, size float32, width, most int) (lines []string, fits bool) {
	current := ""
	for word := range strings.FieldsSeq(text) {
		longer := strings.TrimSpace(current + " " + word)
		if current == "" || p.width(longer, size) <= width {
			current = longer
			continue
		}
		lines = append(lines, current)
		current = word
	}
	lines = append(lines, current)

	fits = len(lines) <= most
	if !fits {
		lines = append(lines[:most-1:most-1], strings.Join(lines[most-1:], " "))
	}
	for i, words := range lines {
		if p.width(words, size) > width {
			fits = false
			lines[i] = p.cut(words, size, width)
		}
	}
	return lines, fits
}

// cut shortens a line and ends it with "…".
func (p *pen) cut(text string, size float32, width int) string {
	letters := []rune(text)
	for len(letters) > 1 && p.width(string(letters)+"…", size) > width {
		letters = letters[:len(letters)-1]
	}
	return strings.TrimSpace(string(letters)) + "…"
}

func (p *pen) width(text string, size float32) int {
	var total fixed.Int26_6
	for _, run := range p.shape(text, size) {
		total += run.Advance
	}
	return total.Ceil()
}

func (p *pen) shape(text string, size float32) []shaping.Output {
	letters := []rune(text)
	input := shaping.Input{
		Text:      letters,
		RunEnd:    len(letters),
		Direction: di.DirectionLTR,
		Face:      p.face,
		Size:      fixed.Int26_6(size * 64),
		Language:  language.NewLanguage("bn"),
	}
	var runs []shaping.Output
	for _, run := range p.segmenter.Split(input, oneFont{p.face}) {
		runs = append(runs, p.shaper.Shape(run))
	}
	return runs
}

// oneFont uses the same face for every letter. What it does not have, such as an emoji, is left out.
type oneFont struct{ face *font.Face }

func (f oneFont) ResolveFace(rune) *font.Face { return f.face }

// line draws one line of text and returns how wide it is.
func (p *pen) line(text string, x, baseline, size float32, tone color.Color) int {
	bounds := p.canvas.Bounds()
	scale := size / float32(p.face.Upem())
	start := x
	p.fill(bounds, image.NewUniform(tone), func(v *vector.Rasterizer) {
		for _, run := range p.shape(text, size) {
			for _, glyph := range run.Glyphs {
				if glyph.GlyphID != 0 {
					outline, ok := p.face.GlyphData(glyph.GlyphID).(font.GlyphOutline)
					if ok {
						trace(v, outline, x+units(glyph.XOffset), baseline-units(glyph.YOffset), scale)
					}
				}
				x += units(glyph.Advance)
			}
		}
	})
	return int(x - start)
}

func units(v fixed.Int26_6) float32 { return float32(v) / 64 }

func trace(v *vector.Rasterizer, outline font.GlyphOutline, x, y, scale float32) {
	open := false
	for _, segment := range outline.Segments {
		at := func(i int) (float32, float32) {
			return x + segment.Args[i].X*scale, y - segment.Args[i].Y*scale
		}
		ax, ay := at(0)
		switch segment.Op {
		case ot.SegmentOpMoveTo:
			if open {
				v.ClosePath()
			}
			open = true
			v.MoveTo(ax, ay)
		case ot.SegmentOpLineTo:
			v.LineTo(ax, ay)
		case ot.SegmentOpQuadTo:
			bx, by := at(1)
			v.QuadTo(ax, ay, bx, by)
		case ot.SegmentOpCubeTo:
			bx, by := at(1)
			cx, cy := at(2)
			v.CubeTo(ax, ay, bx, by, cx, cy)
		}
	}
	if open {
		v.ClosePath()
	}
}

// fill paints the shape that outline draws, in coordinates that start at the corner of box.
func (p *pen) fill(box image.Rectangle, paint image.Image, outline func(*vector.Rasterizer)) {
	rasterizer := vector.NewRasterizer(box.Dx(), box.Dy())
	rasterizer.DrawOp = draw.Over
	outline(rasterizer)
	rasterizer.Draw(p.canvas, box, paint, paint.Bounds().Min)
}
