package sharecard

import (
	"fmt"
	"image"
	"image/color"
	"math"
	"strconv"
	"strings"
	"sync"

	"golang.org/x/image/vector"
)

// The borders are drawn on a sheet of this size: geoBoundaries, CC BY 4.0.
const (
	mapWidth  = 364
	mapHeight = 517

	brandName = "দেশ বুঝি"
)

var (
	night     = color.RGBA{0x14, 0x10, 0x3A, 0xFF}
	nightRing = color.RGBA{0x1B, 0x14, 0x50, 0xFF}
	border    = color.RGBA{0x0B, 0x07, 0x30, 0xFF}
	pale      = color.RGBA{0xCF, 0xC9, 0xF5, 0xFF}
	light     = color.RGBA{0xFF, 0xD2, 0x4A, 0xFF}
	white     = color.RGBA{0xFF, 0xFF, 0xFF, 0xFF}
)

// lightStops are the colours of a district from dark to fully lit, the same as in the app.
var lightStops = []struct {
	at    float64
	color color.RGBA
}{
	{0, color.RGBA{0x22, 0x1A, 0x66, 0xFF}},
	{0.1, color.RGBA{0x4D, 0x34, 0x9A, 0xFF}},
	{0.4, color.RGBA{0xA3, 0x55, 0x7A, 0xFF}},
	{0.75, color.RGBA{0xEE, 0x8F, 0x4E, 0xFF}},
	{1, light},
}

// Map is the map of light on a card.
type Map struct {
	// Percent is how far the first light of every district is, by district id. 100 is fully lit.
	Percent map[int]int `json:"percent"`
	// Mine is the district of the player, or 0.
	Mine int `json:"mine"`
}

type point struct{ x, y float32 }

// districtShapes holds the outlines of the districts, read once from the art folder.
var districtShapes = sync.OnceValues(func() (map[int][][]point, error) {
	raw, err := art.ReadFile("art/districts.txt")
	if err != nil {
		return nil, err
	}
	shapes := map[int][][]point{}
	for row := range strings.Lines(string(raw)) {
		number, outline, _ := strings.Cut(strings.TrimSpace(row), "|")
		id, err := strconv.Atoi(number)
		if err != nil {
			return nil, fmt.Errorf("read district shapes: %w", err)
		}
		for part := range strings.SplitSeq(outline, ";") {
			var ring []point
			for pair := range strings.FieldsSeq(part) {
				var p point
				if _, err := fmt.Sscanf(pair, "%g,%g", &p.x, &p.y); err != nil {
					return nil, fmt.Errorf("read district %d: %w", id, err)
				}
				ring = append(ring, p)
			}
			shapes[id] = append(shapes[id], ring)
		}
	}
	return shapes, nil
})

func lightColor(percent int) color.RGBA {
	part := min(max(float64(percent)/100, 0), 1)
	for i := 1; i < len(lightStops); i++ {
		from, to := lightStops[i-1], lightStops[i]
		if part > to.at {
			continue
		}
		t := (part - from.at) / (to.at - from.at)
		mix := func(a, b uint8) uint8 { return uint8(math.Round(float64(a) + (float64(b)-float64(a))*t)) }
		return color.RGBA{mix(from.color.R, to.color.R), mix(from.color.G, to.color.G), mix(from.color.B, to.color.B), 0xFF}
	}
	return light
}

// drawMap draws a whole card around the map: the night, the districts and the words beside them.
func drawMap(card Card, format Format) (*image.RGBA, error) {
	shapes, err := districtShapes()
	if err != nil {
		return nil, err
	}
	at := format.mapPlaces()
	canvas := image.NewRGBA(image.Rectangle{Max: at.size})
	pen, err := newPen(canvas)
	if err != nil {
		return nil, err
	}
	pen.fill(canvas.Bounds(), image.NewUniform(night), func(v *vector.Rasterizer) {
		w, h := float32(at.size.X), float32(at.size.Y)
		v.MoveTo(0, 0)
		v.LineTo(w, 0)
		v.LineTo(w, h)
		v.LineTo(0, h)
		v.ClosePath()
	})
	// The ring reaches past the edges, so it is drawn on the whole card.
	pen.fill(canvas.Bounds(), image.NewUniform(nightRing), func(v *vector.Rasterizer) {
		x := float32(at.origin.X) + mapWidth*at.scale/2
		y := float32(at.origin.Y) + mapHeight*at.scale/2
		disc(v, x, y, mapHeight*at.scale*0.56)
	})

	sheet := image.Rect(0, 0, int(mapWidth*at.scale)+1, int(mapHeight*at.scale)+1).Add(at.origin)
	for id, rings := range shapes {
		pen.fill(sheet, image.NewUniform(lightColor(card.Map.Percent[id])), func(v *vector.Rasterizer) {
			for _, ring := range rings {
				polygon(v, ring, at.scale)
			}
		})
	}
	outline := func(id int, width float32, tone color.RGBA) {
		pen.fill(sheet, image.NewUniform(tone), func(v *vector.Rasterizer) {
			for _, ring := range shapes[id] {
				stroke(v, ring, at.scale, width)
			}
		})
	}
	for id := range shapes {
		outline(id, 1.6, border)
	}
	if card.Map.Mine != 0 {
		outline(card.Map.Mine, 4, white)
	}

	pen.write(card.Title, at.title, textStyle{size: at.titleSize, minSize: 34, weight: 700, color: white, lines: 3})
	pen.write(card.Line, at.line, textStyle{size: 34, minSize: 24, weight: 500, color: pale, lines: 2})
	pen.write(card.Big, at.big, textStyle{size: 52, minSize: 30, weight: 700, color: light, lines: 2})
	pen.avatar(card, at.avatar)
	pen.write(card.Name, at.name, textStyle{size: 34, minSize: 24, weight: 700, color: white, lines: 1})
	pen.write(brandName, at.brand, textStyle{size: 36, minSize: 30, weight: 700, color: pale, lines: 1})
	return canvas, nil
}

func polygon(v *vector.Rasterizer, ring []point, scale float32) {
	for i, p := range ring {
		if i == 0 {
			v.MoveTo(p.x*scale, p.y*scale)
		} else {
			v.LineTo(p.x*scale, p.y*scale)
		}
	}
	v.ClosePath()
}

// stroke draws a line of the given width along a closed ring, one thin box for every side.
func stroke(v *vector.Rasterizer, ring []point, scale, width float32) {
	for i, from := range ring {
		to := ring[(i+1)%len(ring)]
		dx, dy := (to.x-from.x)*scale, (to.y-from.y)*scale
		length := float32(math.Hypot(float64(dx), float64(dy)))
		if length == 0 {
			continue
		}
		// Along the side and across it, half a width each, so the corners meet.
		ax, ay := dx/length*width/2, dy/length*width/2
		x0, y0, x1, y1 := from.x*scale-ax, from.y*scale-ay, to.x*scale+ax, to.y*scale+ay
		v.MoveTo(x0-ay, y0+ax)
		v.LineTo(x1-ay, y1+ax)
		v.LineTo(x1+ay, y1-ax)
		v.LineTo(x0+ay, y0-ax)
		v.ClosePath()
	}
}

type mapPlaces struct {
	size                                  image.Point
	origin                                image.Point
	scale                                 float32
	title, big, line, avatar, name, brand image.Rectangle
	titleSize                             float32
}

func (f Format) mapPlaces() mapPlaces {
	if f == Square {
		return mapPlaces{
			size:      image.Pt(1080, 1080),
			origin:    image.Pt(440, 90),
			scale:     1.62,
			title:     image.Rect(64, 70, 470, 330),
			titleSize: 72,
			big:       image.Rect(64, 800, 790, 884),
			line:      image.Rect(64, 890, 800, 940),
			avatar:    image.Rect(64, 950, 148, 1034),
			name:      image.Rect(168, 950, 800, 1034),
			brand:     image.Rect(870, 950, 1030, 1034),
		}
	}
	return mapPlaces{
		size:      image.Pt(1200, 630),
		origin:    image.Pt(770, 20),
		scale:     1.14,
		title:     image.Rect(64, 56, 760, 230),
		titleSize: 72,
		big:       image.Rect(64, 260, 700, 380),
		line:      image.Rect(64, 390, 720, 480),
		avatar:    image.Rect(64, 500, 148, 584),
		name:      image.Rect(168, 500, 560, 584),
		brand:     image.Rect(590, 500, 760, 584),
	}
}
