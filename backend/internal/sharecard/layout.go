package sharecard

import "image"

// Format is the shape of a card. The values name the backgrounds in the art folder.
type Format string

const (
	// Wide is the 1200 by 630 preview next to a link.
	Wide Format = "wide"
	// Square is the 1080 by 1080 card a player sends or posts.
	Square Format = "square"
)

// places says where the parts of a card stand, inside the white panel tools/sharecard draws.
type places struct {
	avatar, name, title, big, line image.Rectangle
	titleSize, bigSize             float32
	starSize, starGap              int
}

func (f Format) places() places {
	if f == Square {
		return places{
			avatar:    image.Rect(92, 588, 176, 672),
			name:      image.Rect(196, 588, 988, 672),
			title:     image.Rect(92, 682, 988, 784),
			titleSize: 50,
			big:       image.Rect(92, 784, 988, 884),
			bigSize:   104,
			line:      image.Rect(92, 884, 988, 942),
			starSize:  64,
			starGap:   28,
		}
	}
	return places{
		avatar:    image.Rect(84, 74, 168, 158),
		name:      image.Rect(188, 74, 652, 158),
		title:     image.Rect(84, 168, 652, 288),
		titleSize: 52,
		big:       image.Rect(84, 290, 652, 396),
		bigSize:   112,
		line:      image.Rect(84, 400, 652, 488),
		starSize:  64,
		starGap:   28,
	}
}
