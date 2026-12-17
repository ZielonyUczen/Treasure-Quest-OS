extends SceneTree
## G3D-04 smoke test: design system + main menu (headless, bez display).

func _initialize() -> void:
	_run()


func _run() -> void:
	var ds = load("res://ui/design_system.gd")
	var theme = ds.make_theme()
	if theme == null:
		_fail("brak theme")
		return
	var menu = load("res://ui/main_menu.tscn").instantiate()
	root.add_child(menu)
	await process_frame
	var buttons: Array = menu.find_children("*", "Button", true, false)
	if buttons.size() < 7:
		_fail("za mało przycisków: %d" % buttons.size())
		return
	var labels: Array = menu.find_children("*", "Label", true, false)
	if labels.is_empty():
		_fail("brak labeli")
		return
	var title: Control = labels[0]
	print("UI_SMOKE_OK buttons=%d title=%s" % [buttons.size(), title.text])
	quit(0)


func _fail(reason: String) -> void:
	push_error("UI_SMOKE_FAIL: " + reason)
	quit(1)
