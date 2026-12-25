// Package sharecard draws the pictures that go along with a shared link: the preview a chat
// shows next to the link, and the square card a player posts. The backgrounds are drawn
// beforehand by tools/sharecard; this package writes the words of one share onto them.
package sharecard

import (
	"bytes"
	"embed"
	"fmt"
	"image"
	"image/color"
	"image/jpeg"
	"image/png"

	"golang.org/x/image/draw"
	"golang.org/x/image/vector"
)

//go:embed art
var art embed.FS

const (
	// Levels is how many scenes there are, one for every level.
	Levels = 20

	jpegQuality = 88
)

// Card is what one picture says. Every text may be empty; long texts shrink, then wrap, then end in "…".
type Card struct {
	// Scene is the level whose landmark is shown, 1 to 20.
	Scene int
	// Avatar is the key of a drawn profile picture. Photo, a JPEG, is shown in its place when there is one.
	Avatar string
	Photo  []byte
	Name   string
	// Title is the headline, Big a score or a code in large figures, and Line one more sentence.
	Title string
	Big   string
	Line  string
	// Stars is how many of three stars were won, or -1 to show none.
	Stars int
	// Map is set on the card of the map of light, which has a look of its own.
	Map *Map
}

var (
	ink   = color.RGBA{0x1B, 0x16, 0x40, 0xFF}
	ink2  = color.RGBA{0x5E, 0x5A, 0x7A, 0xFF}
	brand = color.RGBA{0x4B, 0x32, 0xD6, 0xFF}
	gold  = color.RGBA{0xFF, 0xC2, 0x1F, 0xFF}
	line  = color.RGBA{0xE6, 0xE2, 0xF5, 0xFF}
)

// Draw returns the card as a JPEG.
func Draw(card Card, format Format) ([]byte, error) {
	if card.Map != nil {
		canvas, err := drawMap(card, format)
		if err != nil {
			return nil, err
		}
		return encode(canvas)
	}
	canvas, err := background(card.Scene, format)
	if err != nil {
		return nil, err
	}
	pen, err := newPen(canvas)
	if err != nil {
		return nil, err
	}
	at := format.places()

	pen.avatar(card, at.avatar)
	pen.write(card.Name, at.name, textStyle{size: 36, minSize: 26, weight: 700, color: ink2, lines: 1})
	pen.write(card.Title, at.title, textStyle{size: at.titleSize, minSize: 32, weight: 800, color: ink, lines: 2})
	bigEnd := pen.write(card.Big, at.big, textStyle{size: at.bigSize, minSize: 56, weight: 800, color: brand, lines: 1})
	if card.Stars >= 0 {
		pen.stars(card.Stars, image.Pt(bigEnd+at.starGap, at.big.Min.Y+at.big.Dy()/2), at.starSize)
	}
	// Without a large figure its place goes to the sentence.
	below := at.line
	if card.Big == "" {
		below.Min.Y = at.big.Min.Y
	}
	pen.write(card.Line, below, textStyle{size: 32, minSize: 24, weight: 500, color: ink2, lines: below.Dy() / 42})
	return encode(canvas)
}

func encode(canvas image.Image) ([]byte, error) {
	var out bytes.Buffer
	if err := jpeg.Encode(&out, canvas, &jpeg.Options{Quality: jpegQuality}); err != nil {
		return nil, err
	}
	return out.Bytes(), nil
}

func background(scene int, format Format) (*image.RGBA, error) {
	if scene < 1 || scene > Levels {
		scene = 1
	}
	picture, err := readPNG(fmt.Sprintf("art/%s_%02d.png", format, scene))
	if err != nil {
		return nil, err
	}
	canvas := image.NewRGBA(image.Rect(0, 0, picture.Bounds().Dx(), picture.Bounds().Dy()))
	draw.Copy(canvas, image.Point{}, picture, picture.Bounds(), draw.Src, nil)
	return canvas, nil
}

func readPNG(name string) (image.Image, error) {
	raw, err := art.ReadFile(name)
	if err != nil {
		return nil, err
	}
	return png.Decode(bytes.NewReader(raw))
}

// avatar draws the player's picture as a circle with a thin edge. Nothing is drawn without a picture.
func (p *pen) avatar(card Card, box image.Rectangle) {
	var picture image.Image
	if len(card.Photo) > 0 {
		picture, _ = jpeg.Decode(bytes.NewReader(card.Photo))
	}
	if picture == nil && card.Avatar != "" {
		picture, _ = readPNG("art/avatar_" + card.Avatar + ".png")
	}
	if picture == nil {
		return
	}
	p.circle(box, image.NewUniform(line))
	inner := box.Inset(4)
	small := image.NewRGBA(inner)
	draw.CatmullRom.Scale(small, inner, picture, picture.Bounds(), draw.Src, nil)
	p.circle(inner, small)
}

func (p *pen) circle(box image.Rectangle, fill image.Image) {
	r := float32(box.Dx()) / 2
	p.fill(box, fill, func(v *vector.Rasterizer) { disc(v, r, r, r) })
}

// disc traces a circle around (x, y).
func disc(v *vector.Rasterizer, x, y, r float32) {
	const k = 0.5522847 // How far the handles of a quarter circle reach.
	v.MoveTo(x+r, y)
	v.CubeTo(x+r, y+k*r, x+k*r, y+r, x, y+r)
	v.CubeTo(x-k*r, y+r, x-r, y+k*r, x-r, y)
	v.CubeTo(x-r, y-k*r, x-k*r, y-r, x, y-r)
	v.CubeTo(x+k*r, y-r, x+r, y-k*r, x+r, y)
	v.ClosePath()
}

// starShape is the outline of a star in a box of 24 by 24, the same as the icon in the app.
var starShape = [][2]float32{{12, 17.27}, {18.18, 21}, {16.54, 13.97}, {22, 9.24}, {14.81, 8.63}, {12, 2}, {9.19, 8.63}, {2, 9.24}, {7.46, 13.97}, {5.82, 21}}

// stars draws three stars in a row, the won ones in gold. at is the middle of their left edge.
func (p *pen) stars(won int, at image.Point, size int) {
	for i := range 3 {
		tone := line
		if i < won {
			tone = gold
		}
		box := image.Rect(0, 0, size, size).Add(image.Pt(at.X+i*size, at.Y-size/2))
		p.fill(box, image.NewUniform(tone), func(v *vector.Rasterizer) {
			scale := float32(size) / 24
			for j, point := range starShape {
				if j == 0 {
					v.MoveTo(point[0]*scale, point[1]*scale)
				} else {
					v.LineTo(point[0]*scale, point[1]*scale)
				}
			}
			v.ClosePath()
		})
	}
}

// drawnAvatars are the profile pictures drawn into the app.
var drawnAvatars = []string{"rafi", "nusrat", "ayesha", "tanvir", "mitu", "karim", "sadia", "jahid"}

// DefaultAvatar picks a picture for a player who has not chosen one. It stays the same for the same seed.
func DefaultAvatar(seed string) string {
	sum := 0
	for _, b := range []byte(seed) {
		sum += int(b)
	}
	return drawnAvatars[sum%len(drawnAvatars)]
}
