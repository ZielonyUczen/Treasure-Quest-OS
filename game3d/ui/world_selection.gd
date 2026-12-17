extends Control
## G3D-04b: ekran 03 — World Selection (6 światów, WORLD-01 pierwszy).

signal world_selected(world_id: String)

const DS = preload("res://ui/design_system.gd")

const WORLDS := [
	["world01", "Enchanted Forest", "Zaklęty las · łatwy"],
	["world02", "Forgotten Ruins", "Ruiny · średni"],
	["world03", "Pirate Island", "Wyspa · średni"],
	["world04", "Frozen Kingdom", "Lodowce · trudny"],
	["world05", "Desert Kingdom", "Pustynia · średni"],
	["world06", "Lost Castle", "Zamek · finał"],
]


func _ready() -> void:
	theme = DS.make_theme()
	var bg := ColorRect.new()
	bg.color = DS.COLORS.bg
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(bg)

	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(center)

	var panel := VBoxContainer.new()
	panel.custom_minimum_size = Vector2(520, 0)
	panel.add_theme_constant_override("separation", 10)
	center.add_child(panel)

	panel.add_child(DS.make_title("WYBIERZ ŚWIAT"))
	panel.add_child(DS.make_body("WORLD-01 jest pierwszym celem G3D-05."))

	for entry in WORLDS:
		var b := DS.make_button("%s — %s" % [entry[1], entry[2]])
		b.pressed.connect(_on_world.bind(entry[0]))
		panel.add_child(b)

	var back := DS.make_button("Wróć", true)
	back.pressed.connect(queue_free)
	panel.add_child(back)


func _on_world(world_id: String) -> void:
	world_selected.emit(world_id)
