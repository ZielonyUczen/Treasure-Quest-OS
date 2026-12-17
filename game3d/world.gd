extends Node3D
## Isolated virtual-only prototype. No GPS, network, save or hardware authority.

const SPEED := 5.0
const REACH := 2.5
const Schema = preload("res://core/scenario_schema.gd")
const GameState = preload("res://ui/game_state.gd")
const DS = preload("res://ui/design_system.gd")

var MARKERS: Array = []
var QUESTIONS: Array = []
var OPTIONS: Array = []
var CORRECT: Array = []

var player: CharacterBody3D
var camera: Camera3D
var avatar: Node3D
var atlas: Control
var status: Label
var hint: Label
var puzzle: VBoxContainer
var question: Label
var choices: Array[Button] = []
var arrows: Array[Button] = []
var beacons: Array[MeshInstance3D] = []
var stage := 0
var puzzle_open := false
var won := false
var previous_e := false
var completion: Control
var yaw := 0.0
var pitch := -0.35
var touch_dragging := false
var touch_point := Vector2.ZERO

func _to_markers(raw: Array) -> Array:
	var out: Array[Vector3] = []
	for m in raw:
		out.append(Vector3(float(m["x"]), float(m["y"]), float(m["z"])))
	return out


func _ready() -> void:
	var data := Schema.prototype()
	var errors := Schema.validate(data)
	if not errors.is_empty():
		push_error("ScenarioSchema invalid: " + str(errors))
		return
	MARKERS = _to_markers(data["markers"])
	QUESTIONS = data["questions"]
	OPTIONS = data["options"]
	CORRECT = data["correct"]

	var env := WorldEnvironment.new()
	var environment := Environment.new()
	environment.background_mode = Environment.BG_COLOR
	environment.background_color = Color("#9bc9df")
	environment.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	environment.ambient_light_color = Color("#d9e9ff")
	environment.ambient_light_energy = 0.48
	environment.fog_enabled = true
	environment.fog_light_color = Color("#c4d5c7")
	environment.fog_density = 0.009
	env.environment = environment
	add_child(env)
	var sun := DirectionalLight3D.new()
	sun.rotation_degrees = Vector3(-55, -35, 0)
	sun.light_energy = 0.72
	sun.light_color = Color("#ffe1ad")
	sun.shadow_enabled = true
	add_child(sun)
	_build_world()
	_build_player()
	_build_hud()
	_refresh_status()

func _box(pos: Vector3, size: Vector3, color: Color, solid := false) -> MeshInstance3D:
	var mesh := BoxMesh.new()
	mesh.size = size
	var mat := StandardMaterial3D.new()
	mat.albedo_color = color
	var visual := MeshInstance3D.new()
	visual.mesh = mesh
	visual.material_override = mat
	if solid:
		var body := StaticBody3D.new()
		add_child(body)
		body.position = pos
		body.add_child(visual)
		var collider := CollisionShape3D.new()
		var shape := BoxShape3D.new()
		shape.size = size
		collider.shape = shape
		body.add_child(collider)
	else:
		add_child(visual)
		visual.position = pos
	return visual

func _spire(pos: Vector3, radius: float, height: float, color: Color) -> void:
	var cone := CylinderMesh.new()
	cone.radial_segments = 8
	cone.top_radius = 0.0
	cone.bottom_radius = radius
	cone.height = height
	var visual := MeshInstance3D.new()
	visual.mesh = cone
	var mat := StandardMaterial3D.new()
	mat.albedo_color = color
	visual.material_override = mat
	visual.position = pos
	add_child(visual)

func _build_world() -> void:
	for i in range(22):
		var pos := Vector3(42, 0, 0).rotated(Vector3.UP, i * TAU / 22) + Vector3(0, 0, -11)
		var height := 13.0 + 6.0 * sin(i * 4.0)
		_spire(pos, 12, height * 2, Color("#496572"))
		_spire(pos + Vector3.UP * height * 0.87, 1.8, height * 0.29, Color("#e3e6d6"))
	_box(Vector3(0, -0.5, -11), Vector3(44, 1, 42), Color("#355c39"), true)
	_box(Vector3(0, 0.015, -11), Vector3(3, 0.03, 34), Color("#8d643d"))
	for x in [-20, 20]:
		_box(Vector3(x, 0.7, -11), Vector3(1, 1.4, 40), Color("#566b55"), true)
	for z in [-30, 8]:
		_box(Vector3(0, 0.7, z), Vector3(40, 1.4, 1), Color("#566b55"), true)
	var rng := RandomNumberGenerator.new()
	rng.seed = 2407
	for i in range(70):
		var x := rng.randf_range(-18.5, 18.5)
		var z := rng.randf_range(-28, 6)
		var p := Vector3(x, 0, z)
		if absf(x) < 3.0:
			continue
		var clear := true
		for marker in MARKERS:
			if p.distance_to(marker) < 4.0:
				clear = false
		if not clear:
			continue
		var height := rng.randf_range(2.5, 4.0)
		_box(p + Vector3(0, height / 2, 0), Vector3(0.55, height, 0.55), Color("#73533a"), true)
		_spire(p + Vector3.UP * height * 0.74, 1.55, 3.1, Color("#174c42"))
		_spire(p + Vector3.UP * height, 1.2, 2.7, Color("#256349"))
		_spire(p + Vector3.UP * height * 1.24, 0.82, 2.2, Color("#49804d"))
	for p in [Vector3(-3, 1.5, -25), Vector3(3, 1.5, -25), Vector3(-3, 1.5, -21), Vector3(3, 1.5, -21)]:
		_box(p, Vector3(1, 3, 1), Color("#625e59"), true)
	_box(Vector3(0, 3.2, -25), Vector3(7, 0.6, 1), Color("#625e59"), true)
	for i in range(MARKERS.size()):
		var marker: Vector3 = MARKERS[i]
		_box(marker + Vector3(0, 0.3, 0), Vector3(1.6, 0.6, 1.6), Color("#6b6758"), true)
		beacons.append(_box(marker + Vector3(0, 1.1, 0), Vector3(0.65, 0.8, 0.65), Color("#ffd260")))
	_box(MARKERS[3] + Vector3(0, 0.75, 0), Vector3(1.2, 0.5, 0.9), Color("#a7652d"))

func _build_player() -> void:
	player = CharacterBody3D.new()
	add_child(player)
	player.position = Vector3(0, 0.85, 3)
	var collider := CollisionShape3D.new()
	var capsule := CapsuleShape3D.new()
	capsule.radius = 0.36
	capsule.height = 1.6
	collider.shape = capsule
	player.add_child(collider)
	avatar = Node3D.new()
	player.add_child(avatar)
	for data in [[Vector3(0, 0.8, 0), Vector3(0.84, 0.09, 0.78), Color("#553621")], [Vector3(0, 0.91, 0), Vector3(0.53, 0.18, 0.54), Color("#815333")], [Vector3(-0.18, -0.59, 0), Vector3(0.22, 0.42, 0.3), Color("#38291f")], [Vector3(0.18, -0.59, 0), Vector3(0.22, 0.42, 0.3), Color("#38291f")], [Vector3(0, -0.18, 0), Vector3(0.65, 0.8, 0.5), Color("#a03924")], [Vector3(0, 0.42, 0), Vector3(0.5, 0.68, 0.5), Color("#e8bb8b")], [Vector3(0, 0, 0.32), Vector3(0.5, 0.55, 0.23), Color("#a67b47")]]:
		var mesh := BoxMesh.new()
		mesh.size = data[1]
		var mat := StandardMaterial3D.new()
		mat.albedo_color = data[2]
		var part := MeshInstance3D.new()
		part.mesh = mesh
		part.material_override = mat
		avatar.add_child(part)
		part.position = data[0]
	camera = Camera3D.new()
	camera.fov = 61
	add_child(camera)
	camera.current = true
	_update_camera(1.0)

func _build_hud() -> void:
	var layer := CanvasLayer.new()
	add_child(layer)
	var ui := Control.new()
	layer.add_child(ui)
	ui.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	ui.mouse_filter = Control.MOUSE_FILTER_IGNORE
	ui.theme = DS.make_theme()
	var leave := Button.new()
	leave.text = "Menu"
	leave.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
	leave.offset_left = -130
	leave.offset_right = -16
	leave.offset_top = 16
	leave.offset_bottom = 66
	leave.pressed.connect(func(): get_tree().quit())
	ui.add_child(leave)
	var chart := Control.new()
	ui.add_child(chart)
	chart.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
	chart.offset_left = -148
	chart.offset_right = -18
	chart.offset_top = 82
	chart.offset_bottom = 212
	chart.mouse_filter = Control.MOUSE_FILTER_IGNORE
	chart.draw.connect(_draw_chart.bind(chart))
	chart.name = "Atlas"
	atlas = chart
	var info := VBoxContainer.new()
	ui.add_child(info)
	info.position = Vector2(20, 14)
	info.mouse_filter = Control.MOUSE_FILTER_IGNORE
	status = Label.new()
	status.add_theme_font_size_override("font_size", 24)
	status.add_theme_color_override("font_outline_color", Color.BLACK)
	status.add_theme_constant_override("outline_size", 6)
	info.add_child(status)
	hint = Label.new()
	hint.add_theme_font_size_override("font_size", 18)
	hint.add_theme_color_override("font_outline_color", Color.BLACK)
	hint.add_theme_constant_override("outline_size", 6)
	info.add_child(hint)
	puzzle = VBoxContainer.new()
	ui.add_child(puzzle)
	puzzle.set_anchors_and_offsets_preset(Control.PRESET_CENTER)
	puzzle.offset_left = -155
	puzzle.offset_right = 155
	puzzle.offset_top = -100
	puzzle.offset_bottom = 100
	question = Label.new()
	question.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	question.add_theme_color_override("font_outline_color", Color.BLACK)
	question.add_theme_constant_override("outline_size", 6)
	puzzle.add_child(question)
	for i in range(3):
		var b := Button.new()
		b.custom_minimum_size = Vector2(300, 42)
		b.pressed.connect(_answer.bind(i))
		puzzle.add_child(b)
		choices.append(b)
	var close := Button.new()
	close.text = "Wróć"
	close.pressed.connect(_close_puzzle)
	puzzle.add_child(close)
	puzzle.hide()
	var controls := HBoxContainer.new()
	ui.add_child(controls)
	controls.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_LEFT)
	controls.offset_left = 20
	controls.offset_top = -68
	for title in ["←", "↑", "↓", "→"]:
		var b := Button.new()
		b.text = title
		b.custom_minimum_size = Vector2(65, 52)
		b.focus_mode = Control.FOCUS_NONE
		controls.add_child(b)
		arrows.append(b)
	var action := Button.new()
	ui.add_child(action)
	action.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_RIGHT)
	action.offset_left = -170
	action.offset_right = -20
	action.offset_top = -68
	action.offset_bottom = -16
	action.text = "Interakcja" if OS.has_feature("mobile") else "Interakcja [E]"
	action.focus_mode = Control.FOCUS_NONE
	action.pressed.connect(_interact)

	completion = Control.new()
	completion.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	completion.mouse_filter = Control.MOUSE_FILTER_STOP
	completion.visible = false
	ui.add_child(completion)
	var shade := ColorRect.new()
	shade.color = Color("#10171cdf")
	completion.add_child(shade)
	shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	completion.add_child(center)
	var panel := VBoxContainer.new()
	panel.custom_minimum_size = Vector2(420, 0)
	panel.add_theme_constant_override("separation", 12)
	center.add_child(panel)
	panel.add_child(DS.make_title("PRZYGODA ZAKOŃCZONA"))
	panel.add_child(DS.make_body("3/3 kluczy · skrzynia otwarta"))
	var again := DS.make_button("Zagraj ponownie")
	again.pressed.connect(_restart)
	panel.add_child(again)
	var exit_game := DS.make_button("Wróć do menu")
	exit_game.pressed.connect(func(): get_tree().quit())
	panel.add_child(exit_game)

func _physics_process(delta: float) -> void:
	var e := Input.is_physical_key_pressed(KEY_E)
	if e and not previous_e:
		_interact()
	previous_e = e
	var move := Vector3.ZERO
	if not puzzle_open and not won:
		if Input.is_physical_key_pressed(KEY_A) or Input.is_physical_key_pressed(KEY_LEFT) or arrows[0].is_pressed():
			move.x -= 1
		if Input.is_physical_key_pressed(KEY_D) or Input.is_physical_key_pressed(KEY_RIGHT) or arrows[3].is_pressed():
			move.x += 1
		if Input.is_physical_key_pressed(KEY_W) or Input.is_physical_key_pressed(KEY_UP) or arrows[1].is_pressed():
			move.z -= 1
		if Input.is_physical_key_pressed(KEY_S) or Input.is_physical_key_pressed(KEY_DOWN) or arrows[2].is_pressed():
			move.z += 1
	move = move.normalized().rotated(Vector3.UP, yaw)
	player.velocity.x = move.x * SPEED
	player.velocity.z = move.z * SPEED
	if not player.is_on_floor():
		player.velocity.y -= 15.0 * delta
	else:
		player.velocity.y = 0
	player.move_and_slide()
	var moving := move.length_squared() > 0.01
	if moving:
		avatar.rotation.y = atan2(-move.x, -move.z)
		var bob := sin(Time.get_ticks_msec() / 100.0) * 0.06
		avatar.position.y = lerp(avatar.position.y, bob, minf(1.0, delta * 10.0))
	else:
		avatar.position.y = lerp(avatar.position.y, 0.0, minf(1.0, delta * 10.0))
	_update_camera(delta)
	_refresh_status()

func _unhandled_input(event: InputEvent) -> void:
	if not OS.has_feature("mobile"):
		return
	if event is InputEventScreenTouch:
		if event.pressed:
			touch_dragging = true
			touch_point = event.position
		else:
			touch_dragging = false
		get_viewport().set_input_as_handled()
	elif event is InputEventScreenDrag and touch_dragging:
		yaw -= (event.position.x - touch_point.x) * 0.006
		pitch = clampf(pitch + (event.position.y - touch_point.y) * 0.004, -1.25, 0.45)
		touch_point = event.position
		get_viewport().set_input_as_handled()

func _update_camera(delta: float) -> void:
	var offset := Vector3(sin(yaw) * 6.5, 4.0 + sin(pitch) * 2.4, cos(yaw) * 6.5)
	var from := player.position + Vector3(0, 1.2, 0)
	var direction := offset.normalized()
	var max_distance := offset.length()
	var query := PhysicsRayQueryParameters3D.create(from, from + direction * max_distance)
	query.collide_with_areas = false
	query.exclude = [player]
	var hit := player.get_world_3d().direct_space_state.intersect_ray(query)
	var distance := max_distance
	if not hit.is_empty():
		distance = maxf(1.5, (hit.position - from).length())
	var target := from + direction * distance
	camera.position = camera.position.lerp(target, minf(1.0, delta * 8.0))
	camera.look_at(player.position + Vector3(0, 0.5, -2).rotated(Vector3.UP, yaw))

func _restart() -> void:
	stage = 0
	won = false
	puzzle_open = false
	player.position = Vector3(0, 0.85, 3)
	player.velocity = Vector3.ZERO
	avatar.position.y = 0.0
	camera.position = player.position + Vector3(0, 8, 10)
	yaw = 0.0
	pitch = -0.35
	touch_dragging = false
	completion.visible = false
	_refresh_status()

func _distance() -> float:
	var target: Vector3 = MARKERS[stage]
	return Vector2(player.position.x - target.x, player.position.z - target.z).length()

func _refresh_status() -> void:
	atlas.queue_redraw()
	if won:
		status.text = "SKARB ODNALEZIONY!   3/3 klucze"
		hint.text = "Wirtualna nagroda · Zaginione Królestwo"
		return
	status.text = "ZAGINIONE KRÓLESTWO   ◆   Klucze %d/3" % stage
	for i in range(beacons.size()):
		beacons[i].visible = i >= stage
		var material: StandardMaterial3D = beacons[i].material_override as StandardMaterial3D
		material.albedo_color = Color("#ffe263") if i == stage else Color("#534a40")
	if not puzzle_open:
		var target: Vector3 = MARKERS[stage]
		var direction := Vector2(target.x - player.position.x, target.z - player.position.z)
		var east := ("wschód" if direction.x >= 0 else "zachód") if absf(direction.x) > 1 else ""
		var north := ("południe" if direction.y >= 0 else "północ") if absf(direction.y) > 1 else ""
		var goal := "Skrzynia" if stage == 3 else "Kapliczka %d" % (stage + 1)
		hint.text = "%s • %.1f m • %s %s" % [goal, _distance(), east, north]
		if _distance() <= REACH:
			hint.text = "%s — wybierz Interakcja" % goal

func _interact() -> void:
	if won or puzzle_open or _distance() > REACH:
		return
	if stage == 3:
		won = true
		completion.visible = true
		beacons[3].hide()
		_refresh_status()
		return
	puzzle_open = true
	question.text = QUESTIONS[stage]
	for i in range(choices.size()):
		choices[i].text = OPTIONS[stage][i]
	puzzle.show()

func _answer(index: int) -> void:
	if not puzzle_open or stage >= 3:
		return
	if index != CORRECT[stage]:
		question.text = "Spróbuj ponownie · " + QUESTIONS[stage]
		return
	stage += 1
	_close_puzzle()
	_refresh_status()

func _close_puzzle() -> void:
	puzzle_open = false
	puzzle.hide()

# North-up map in virtual metres. No coordinates come from a device.
func _map_point(pos: Vector3) -> Vector2:
	return Vector2(65 + pos.x * 2.9, 65 + (pos.z + 11) * 2.9)

func _draw_chart(chart: Control) -> void:
	var rect := Rect2(Vector2.ZERO, chart.size)
	chart.draw_rect(rect, Color("#111e20df"))
	chart.draw_rect(rect, DS.COLORS.gold, false, 2)
	var previous := _map_point(Vector3(0, 0, 3))
	for i in range(MARKERS.size()):
		var point := _map_point(MARKERS[i])
		chart.draw_dashed_line(previous, point, Color("#af9370"), 1.5, 4.0)
		previous = point
	for i in range(MARKERS.size()):
		var point := _map_point(MARKERS[i])
		chart.draw_circle(point, 5, DS.COLORS.gold if i <= stage else Color("#77736b"))
		if i == stage:
			chart.draw_arc(point, 9, 0, TAU, 24, Color.WHITE, 1.5)
	var here := _map_point(player.position)
	chart.draw_circle(here, 4, Color("#55ebed"))
	chart.draw_line(here, here + Vector2(-sin(yaw), -cos(yaw)) * 10, Color("#55ebed"), 2)