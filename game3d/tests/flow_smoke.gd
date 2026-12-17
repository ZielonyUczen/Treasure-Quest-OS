extends SceneTree
## G3D-04b flow smoke: loading screen → world selection (headless, bez display).

var loading_done := false
var selected_world := ""


func _initialize() -> void:
	_run()


func _run() -> void:
	var loading = load("res://ui/loading_screen.tscn").instantiate()
	root.add_child(loading)
	await process_frame
	var bars: Array = loading.find_children("*", "ProgressBar", true, false)
	if bars.is_empty():
		_fail("loading bez ProgressBar")
		return
	loading.finished.connect(_on_loading_finished)
	await create_timer(2.0).timeout
	if not loading_done:
		_fail("loading nie zakończone po 2 s")
		return

	var ws = load("res://ui/world_selection.tscn").instantiate()
	root.add_child(ws)
	var buttons: Array = ws.find_children("*", "Button", true, false)
	if buttons.size() < 7:
		_fail("za mało przycisków world: %d" % buttons.size())
		return
	ws.world_selected.connect(_on_world_selected)
	buttons[0].pressed.emit()
	await process_frame
	if selected_world != "world01":
		_fail("wybrano %s" % selected_world)
		return

	var menu = load("res://ui/main_menu.tscn").instantiate()
	root.add_child(menu)
	await process_frame
	var menu_buttons: Array = menu.find_children("*", "Button", true, false)
	if menu_buttons.size() != 8:
		_fail("menu buttons=%d" % menu_buttons.size())
		return
	var worlds_button: Button = null
	for b in menu_buttons:
		if b.text == "Wybierz świat":
			worlds_button = b
	if worlds_button == null or worlds_button.disabled:
		_fail("przycisk Wybierz świat niedostępny")
		return
	worlds_button.pressed.emit()
	await process_frame

	var ws2: Control = null
	for child in menu.get_children():
		if child.get_script() != null and str(child.get_script().resource_path).ends_with("world_selection.gd"):
			ws2 = child
	if ws2 == null:
		_fail("world selection nie otwarty")
		return
	var world_buttons: Array = ws2.find_children("*", "Button", true, false)
	if world_buttons.size() < 7:
		_fail("world buttons=%d" % world_buttons.size())
		return
	world_buttons[0].pressed.emit()
	await process_frame

	var loading_open := false
	for child in menu.get_children():
		if child.get_script() != null and str(child.get_script().resource_path).ends_with("loading_screen.gd"):
			loading_open = true
	if not loading_open:
		_fail("loading nie otwarty po wyborze świata")
		return

	print("FLOW_SMOKE_OK loading=1 worlds=%d selected=%s menu_wire=1" % [buttons.size(), selected_world])
	quit(0)


func _on_loading_finished() -> void:
	loading_done = true


func _on_world_selected(world_id: String) -> void:
	selected_world = world_id


func _fail(reason: String) -> void:
	push_error("FLOW_SMOKE_FAIL: " + reason)
	quit(1)
