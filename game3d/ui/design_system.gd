class_name DesignSystem
extends RefCounted

## Centralny design system AAA Fantasy RPG (G3D-04).
## Kolory i komponenty są jednym źródłem prawdy dla menu/HUD/ekranów.

const COLORS := {
	"bg": Color("#101417"),
	"surface": Color("#242A30"),
	"gold": Color("#C5A362"),
	"parchment": Color("#E8D6B4"),
	"leather": Color("#684A32"),
	"emerald": Color("#39765B"),
	"ruby": Color("#943E3E"),
	"amethyst": Color("#7953A3"),
	"sapphire": Color("#426D99"),
}

const FONT_HEADING := 40
const FONT_BODY := 20
const FONT_SMALL := 14


static func make_theme() -> Theme:
	var t := Theme.new()
	t.set_color("font_color", "Label", COLORS.parchment)
	t.set_font_size("font_size", "Label", FONT_BODY)
	t.set_color("font_color", "Button", COLORS.parchment)
	t.set_color("font_disabled_color", "Button", Color("#6B7076"))
	t.set_stylebox("normal", "Button", _button_style(COLORS.leather, COLORS.gold))
	t.set_stylebox("hover", "Button", _button_style(COLORS.leather.lightened(0.12), COLORS.gold))
	t.set_stylebox("pressed", "Button", _button_style(COLORS.gold.darkened(0.18), COLORS.gold))
	t.set_stylebox("disabled", "Button", _button_style(Color("#1A1E22"), Color("#3A4046")))
	t.set_stylebox("panel", "Panel", _panel_style())
	return t


static func _button_style(bg: Color, border: Color) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = bg
	s.border_color = border
	s.set_border_width_all(1)
	s.set_corner_radius_all(6)
	s.content_margin_left = 16
	s.content_margin_right = 16
	s.content_margin_top = 10
	s.content_margin_bottom = 10
	return s


static func _panel_style() -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = Color("#171B1F")
	s.border_color = COLORS.gold
	s.set_border_width_all(1)
	s.set_corner_radius_all(8)
	s.content_margin_left = 24
	s.content_margin_right = 24
	s.content_margin_top = 20
	s.content_margin_bottom = 20
	return s


static func make_button(text: String, disabled := false) -> Button:
	var b := Button.new()
	b.text = text
	b.custom_minimum_size = Vector2(340, 46)
	b.disabled = disabled
	return b


static func make_title(text: String) -> Label:
	var l := Label.new()
	l.text = text
	l.add_theme_font_size_override("font_size", FONT_HEADING)
	l.add_theme_color_override("font_color", COLORS.gold)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	return l


static func make_body(text: String) -> Label:
	var l := Label.new()
	l.text = text
	l.add_theme_font_size_override("font_size", FONT_BODY)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	return l
