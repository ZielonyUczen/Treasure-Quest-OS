extends Control
## G3D-04b: ekran 01 — cinematic loading.

signal finished

const DS = preload("res://ui/design_system.gd")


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
	panel.custom_minimum_size = Vector2(420, 0)
	panel.add_theme_constant_override("separation", 14)
	center.add_child(panel)

	panel.add_child(DS.make_title("TREASURE QUEST 3D"))
	panel.add_child(DS.make_body("Ładowanie świata…"))

	var progress := ProgressBar.new()
	progress.min_value = 0
	progress.max_value = 100
	progress.value = 0
	progress.custom_minimum_size = Vector2(360, 18)
	panel.add_child(progress)

	var tip := Label.new()
	tip.text = "Przygotowanie krajobrazu, dźwięku i zasięgu."
	tip.add_theme_font_size_override("font_size", DS.FONT_SMALL)
	tip.add_theme_color_override("font_color", DS.COLORS.parchment)
	tip.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	tip.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	panel.add_child(tip)

	var tween := create_tween()
	tween.tween_property(progress, "value", 100, 1.2).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_OUT)
	await tween.finished
	finished.emit()
