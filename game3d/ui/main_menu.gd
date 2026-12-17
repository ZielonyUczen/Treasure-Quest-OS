extends Control
## G3D-04: ekran 02 — Main Menu (cinematic, fantasy parchment).
## Nie nawiguje do niezaimplementowanych trybów; przyciski są zablokowane z tooltipem.

const DS = preload("res://ui/design_system.gd")
const GameState = preload("res://ui/game_state.gd")

signal chosen(mode: String)

const ITEMS := [
	["nowa", "Nowa przygoda", false],
	["kontynuuj", "Kontynuuj", true],
	["swiat", "Wybierz świat", false],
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
	match mode:
		"nowa":
			_begin("world01")
		"swiat":
			_open_worlds()
		"wyjscie":
			get_tree().quit()
		_:
			chosen.emit(mode)


func _open_worlds() -> void:
	var ws = load("res://ui/world_selection.tscn").instantiate()
	add_child(ws)
	ws.world_selected.connect(_on_world_selected.bind(ws))


func _on_world_selected(world_id: String, ws: Control) -> void:
	ws.queue_free()
	_begin(world_id)


func _begin(world_id: String) -> void:
	GameState.set_world(world_id)
	var loading = load("res://ui/loading_screen.tscn").instantiate()
	add_child(loading)
	await loading.finished
	loading.queue_free()
	get_tree().change_scene_to_file("res://main.tscn")
