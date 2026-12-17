extends Control
## G3D-04: ekran 02 — Main Menu (cinematic, fantasy parchment).
## Nie nawiguje do niezaimplementowanych trybów; przyciski są zablokowane z tooltipem.

const DS = preload("res://ui/design_system.gd")

signal chosen(mode: String)

const ITEMS := [
	["nowa", "Nowa przygoda", false],
	["kontynuuj", "Kontynuuj", true],
	["swiat", "Wybierz świat", true],
	["gps", "Tryb GPS", true],
	["multiplayer", "Multiplayer", true],
	["studio", "Adventure Studio", true],
	["ustawienia", "Ustawienia", true],
	["wyjscie", "Wyjście", false],
]


func _ready() -> void:
	theme = DS.make_theme()
	var bg := ColorRect.new()
	bg.color = DS.COLORS.bg
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(bg)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(center)

	var panel := VBoxContainer.new()
	panel.custom_minimum_size = Vector2(460, 0)
	panel.add_theme_constant_override("separation", 10)
	center.add_child(panel)

	panel.add_child(DS.make_title("TREASURE QUEST 3D"))
	panel.add_child(DS.make_body("Lost Kingdom · prototyp wirtualny"))
	panel.add_child(Control.new())  # spacer

	for entry in ITEMS:
		var id: String = entry[0]
		var label: String = entry[1]
		var disabled: bool = entry[2]
		var b := DS.make_button(label, disabled)
		b.tooltip_text = "W przygotowaniu (G3D)" if disabled else ""
		b.pressed.connect(_on_pressed.bind(id))
		panel.add_child(b)

	panel.add_child(Control.new())
	panel.add_child(DS.make_body("Wersja 0.1.0 · brak GPS, zapisu i sprzętu fizycznego"))


func _on_pressed(mode: String) -> void:
	if mode == "wyjscie":
		get_tree().quit()
	else:
		chosen.emit(mode)
