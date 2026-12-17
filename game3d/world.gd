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
const Explorer = preload("res://core/explorer.gd")
const Borough = preload("res://core/borough.gd")
const TravelSave = preload("res://core/travel_save.gd")
const START := Vector3(-45, .86, 105)
static var city := true
var borough: Borough
var avatar: Explorer
var hero_button: Button
var autosave := 0.0
var last_point := Vector3.INF
var save_ok := true
var climate := preload("res://core/climate.gd").new()
var hud: Control
var gps: Object
var live := false
var manual_position := Vector3.ZERO
var live_fix := false
var gps_button: Button
var gps_label: Label
var speed_button: Button
var action: Button
var chest: MeshInstance3D
var running := true
var atlas: Control
var status: Label
var hint: Label
var puzzle: VBoxContainer
var question: Label
var choices: Array[Button] = []
var arrows: Array[Button] = []
var bases: Array[MeshInstance3D] = []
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
	sun.directional_shadow_mode = DirectionalLight3D.SHADOW_ORTHOGONAL
	sun.directional_shadow_max_distance = 42
	add_child(sun)
	if city:
		MARKERS = [Vector3(-34,0,86), Vector3(-21.5,0,64.8), Vector3(-2.3,0,34.9), Vector3(16.5,0,5.5)]
		borough = Borough.new()
		add_child(borough)
		_build_relics()
		_promenade()
	else:
		_build_world()
	_build_player()
	_build_hud()
	add_child(climate)
	climate.setup(environment,sun,player,hud)
	speed_button = climate.control(hud,328,116)
	speed_button.text = "Bieg"
	speed_button.pressed.connect(_pace)
	if city:
		_setup_gps()
	if city:
		player.position = START
		yaw = -.54
		var record := TravelSave.read()
		if not record.is_empty():
			var point := Vector3(record.x,.86,record.z)
			if borough.dry(point):
				player.position = point
			stage = mini(int(record.stage),3)
			won = int(record.stage)==4
			completion.visible = won
			if won:
				for beacon in beacons:
					beacon.hide()
			yaw = record.yaw
		avatar.dress(int(record.get("hero",0)))
		avatar.rotation.y = yaw
		_update_camera(1)
	else:
		avatar.dress(0)
	_label_hero()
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
	_build_relics()

func _build_relics() -> void:
	for i in range(MARKERS.size()):
		var marker: Vector3 = MARKERS[i]
		bases.append(_box(marker + Vector3(0, 0.3, 0), Vector3(1.6, 0.6, 1.6), Color("#6b6758"), true))
		beacons.append(_box(marker + Vector3(0, 1.1, 0), Vector3(0.65, 0.8, 0.65), Color("#ffd260")))
	chest = _box(MARKERS[3] + Vector3(0, 0.75, 0), Vector3(1.2, 0.5, 0.9), Color("#a7652d"))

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
	avatar = Explorer.new()
	player.add_child(avatar)
	camera = Camera3D.new()
	camera.fov = 61
	add_child(camera)
	camera.current = true
	_update_camera(1.0)

func _build_hud() -> void:
	var layer := CanvasLayer.new()
	add_child(layer)
	var ui := Control.new()
	hud = ui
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
	leave.pressed.connect(_exit_game)
	ui.add_child(leave)
	hero_button = Button.new()
	ui.add_child(hero_button)
	hero_button.position = Vector2(452,16)
	hero_button.custom_minimum_size = Vector2(217,50)
	hero_button.add_theme_font_size_override("font_size",15)
	hero_button.pressed.connect(_next_hero)
	var switcher := Button.new()
	switcher.text = "Las" if city else "REDACTED"
	switcher.position = Vector2(680,16)
	switcher.custom_minimum_size = Vector2(126,50)
	switcher.pressed.connect(_switch_world)
	ui.add_child(switcher)
	if city:
		var credit := Label.new()
		credit.text = "© OpenStreetMap contributors · ODbL · osm.org/copyright"
		credit.add_theme_font_size_override("font_size",13)
		credit.add_theme_constant_override("outline_size",4)
		credit.add_theme_color_override("font_outline_color",Color.BLACK)
		credit.position = Vector2(310,509)
		ui.add_child(credit)
	var chart := Control.new()
	ui.add_child(chart)
	chart.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
	chart.offset_left = -148
	chart.offset_right = -18
	chart.offset_top = 82
	chart.offset_bottom = 212
	chart.mouse_filter = Control.MOUSE_FILTER_IGNORE
	chart.draw.connect(_draw_chart.bind(chart))
	chart.clip_contents = true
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
	action = Button.new()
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
	exit_game.pressed.connect(_exit_game)
	panel.add_child(exit_game)

func _physics_process(delta: float) -> void:
	var e := Input.is_physical_key_pressed(KEY_E)
	if e and not previous_e:
		_interact()
	previous_e = e
	var move := Vector3.ZERO
	if not puzzle_open and not won and not live:
		if Input.is_physical_key_pressed(KEY_A) or Input.is_physical_key_pressed(KEY_LEFT) or arrows[0].is_pressed():
			move.x -= 1
		if Input.is_physical_key_pressed(KEY_D) or Input.is_physical_key_pressed(KEY_RIGHT) or arrows[3].is_pressed():
			move.x += 1
		if Input.is_physical_key_pressed(KEY_W) or Input.is_physical_key_pressed(KEY_UP) or arrows[1].is_pressed():
			move.z -= 1
		if Input.is_physical_key_pressed(KEY_S) or Input.is_physical_key_pressed(KEY_DOWN) or arrows[2].is_pressed():
			move.z += 1
	move = move.normalized().rotated(Vector3.UP, yaw)
	var pace := SPEED if running else 1.55
	player.velocity.x = move.x * pace
	player.velocity.z = move.z * pace
	if not player.is_on_floor():
		player.velocity.y -= 15.0 * delta
	else:
		player.velocity.y = 0
	var old := player.position
	if live:
		player.velocity = Vector3.ZERO
		if not puzzle_open and not won:
			_follow(delta)
	else:
		player.move_and_slide()
	if city:
		if absf(player.position.x)>309 or absf(player.position.z)>309 or not borough.dry(player.position):
			player.position = old
		autosave += delta
		if not live and autosave>3:
			autosave = 0
			if last_point.distance_to(player.position)>.1 or not save_ok:
				_save()
	move = player.position-old
	move.y = 0
	var velocity := move.length()/delta
	var moving := velocity>.12 and velocity<12
	if moving:
		avatar.rotation.y = lerp_angle(avatar.rotation.y,atan2(-move.x,-move.z),minf(1,delta*14))
	avatar.animate(delta,velocity if moving else 0.0)
	if not won:
		beacons[stage].rotation.y += delta*1.7
		beacons[stage].position.y = 1.25 + .13*sin(Time.get_ticks_msec()*.003)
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
	var offset := Vector3(sin(yaw) * 4.6, 3.15 + sin(pitch) * 1.9, cos(yaw) * 4.6)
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
	camera.look_at(player.position + Vector3(0, 0.52, -1.5).rotated(Vector3.UP, yaw))

func _restart() -> void:
	_stop_gps()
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
	if city:
		player.position = START
		yaw = -.54
		_save()
	_update_camera(1)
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
	status.text = ("REDACTED   ◆   Klucze %d/3" if city else "LAS   ◆   Klucze %d/3") % stage
	if not save_ok:
		status.text = "REDACTED · Błąd zapisu"
	for i in range(beacons.size()):
		if bases[i].visible != (i>=stage and not live):
			bases[i].visible = i>=stage and not live
			bases[i].get_parent().collision_layer = 1 if i>=stage else 0
		beacons[i].visible = i >= stage and not live
		var material: StandardMaterial3D = beacons[i].material_override as StandardMaterial3D
		material.albedo_color = Color("#ffe263") if i == stage else Color("#534a40")
	if live:
		hint.text = "Podgląd GPS · zadania dostępne po wyłączeniu"
		return
	if not puzzle_open:
		var target: Vector3 = MARKERS[stage]
		var direction := Vector2(target.x - player.position.x, target.z - player.position.z)
		var east := ("wschód" if direction.x >= 0 else "zachód") if absf(direction.x) > 1 else ""
		var north := ("południe" if direction.y >= 0 else "północ") if absf(direction.y) > 1 else ""
		var goal := "Skrzynia" if stage == 3 else "Punkt %d" % (stage + 1)
		hint.text = "%s • %.1f m • %s %s" % [goal, _distance(), east, north]
		if _distance() <= REACH:
			hint.text = "%s — wybierz Interakcja" % goal

func _interact() -> void:
	if live or won or puzzle_open or _distance() > REACH:
		return
	if stage == 3:
		won = true
		_save()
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
	_save()
	_close_puzzle()
	_refresh_status()

func _close_puzzle() -> void:
	puzzle_open = false
	puzzle.hide()

# North-up map in virtual metres. No coordinates come from a device.
func _map_point(pos: Vector3) -> Vector2:
	if city:
		return Vector2(65,65)+Vector2(pos.x-player.position.x,pos.z-player.position.z)*.62
	return Vector2(65 + pos.x * 2.9, 65 + (pos.z + 11) * 2.9)

func _draw_chart(chart: Control) -> void:
	var rect := Rect2(Vector2.ZERO, chart.size)
	chart.draw_rect(rect, Color("#111e20df"))
	chart.draw_rect(rect, DS.COLORS.gold, false, 2)
	if city:
		var center := _map_point(Vector3.ZERO)
		chart.draw_set_transform(center,0,Vector2(.62,.62))
		for line in borough.map_lines:
			chart.draw_polyline(line,Color("#7b8179"),3.0)
		chart.draw_set_transform(Vector2.ZERO)
		if live:
			chart.draw_circle(Vector2(65,65),4,Color("#55ebed"))
			chart.draw_line(Vector2(65,65),Vector2(65,65)+Vector2(-sin(yaw),-cos(yaw))*10,Color("#55ebed"),2)
			return
		var goal := _map_point(MARKERS[stage])-Vector2(65,65)
		chart.draw_circle(Vector2(65,65)+goal.limit_length(58),4,Color("#ffd550"))
	var previous := _map_point(START if city else Vector3(0, 0, 3))
	for i in range(MARKERS.size()):
		var point := _map_point(MARKERS[i])
		if not city:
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
func _label_hero() -> void:
	hero_button.text = "Postać · " + Explorer.NAMES[avatar.hero] + "   ›"

func _next_hero() -> void:
	avatar.dress((avatar.hero+1)%Explorer.NAMES.size())
	_label_hero()
	_save()

func _save() -> void:
	if city and is_instance_valid(player) and is_instance_valid(avatar):
		save_ok = TravelSave.write(manual_position if live else player.position,4 if won else stage,avatar.hero,yaw)
		if save_ok:
			last_point = player.position

func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_PAUSED or what == NOTIFICATION_WM_GO_BACK_REQUEST:
		_save()

func _exit_game() -> void:
	_stop_gps()
	_save()
	get_tree().quit()

func _switch_world() -> void:
	_stop_gps()
	_save()
	city = not city
	get_tree().reload_current_scene()

# Decorative expedition lanterns along the mapped street, not real street furniture.
func _promenade() -> void:
	var forward := Vector3(.516,0,-.857)
	var right := Vector3(.857,0,.516)
	for i in range(10):
		var anchor := Vector3(-46,0,106) + forward*(i*12)
		for side in [-1,1]:
			var spot: Vector3 = anchor + right*side*4
			_box(spot+Vector3.UP*1.52,Vector3(.12,3.04,.12),Color("#27292c"))
			_box(spot+Vector3.UP*.26,Vector3(.32,.52,.32),Color("#48403c"))
			var lamp := _box(spot+Vector3.UP*3.13,Vector3(.42,.6,.42),Color("#ffd899"))
			var bulb := lamp.material_override as StandardMaterial3D
			bulb.emission_enabled = true
			bulb.emission = Color("#ffbf64")
			climate.bulbs.append(bulb)
			climate.lamp_positions.append(spot+Vector3.UP*2.95)
			_spire(spot+Vector3.UP*3.62,.47,.44,Color("#243330"))
			if i%2==0:
				var banner := _box(spot+Vector3.UP*2.23+right*.46*side,Vector3(.89,1.3,.055),Color("#8c2f24" if side==1 else "#124c53"))
				banner.rotation.y = -.54
				var crest := _box(banner.position-forward*.045,Vector3(.39,.39,.05),Color("#efbe56"))
				crest.rotation.y = -.54
				crest.rotate_object_local(Vector3.FORWARD,PI/4)


func _pace() -> void:
	running = not running
	speed_button.text = "Bieg" if running else "Chód"

func _setup_gps() -> void:
	gps_button = climate.control(hud,452,152)
	gps_button.text = "Włącz GPS"
	gps_label = Label.new()
	hud.add_child(gps_label)
	gps_label.position = Vector2(20,138)
	gps_label.add_theme_constant_override("outline_size",5)
	gps_label.add_theme_color_override("font_outline_color",Color.BLACK)
	if not Engine.has_singleton("HarpLive"):
		gps_button.disabled = true
		return
	gps = Engine.get_singleton("HarpLive")
	gps_button.pressed.connect(_toggle_gps)

func _toggle_gps() -> void:
	if live:
		_stop_gps()
	elif not puzzle_open and not won:
		manual_position = player.position
		live = true
		live_fix = false
		gps.follow(true)
		gps_button.text = "Wyłącz GPS"
		speed_button.disabled = true
		action.disabled = true
		chest.hide()
		for arrow in arrows:
			arrow.disabled = true

func _stop_gps() -> void:
	if not live:
		return
	gps.follow(false)
	live = false
	player.position = manual_position
	gps_button.text = "Włącz GPS"
	gps_label.text = ""
	speed_button.disabled = false
	action.disabled = false
	chest.show()
	for arrow in arrows:
		arrow.disabled = false
	_update_camera(1)

func _follow(delta: float) -> void:
	var sample: String = gps.sample()
	var values := sample.split(",")
	if values.size()!=3:
		gps_label.text = {"outside":"Poza obszarem REDACTED","permission":"Wymagana dokładna lokalizacja","disabled":"Włącz lokalizację w telefonie","weak":"Zbyt mała dokładność GPS","stale":"Sygnał GPS utracony"}.get(sample,"Oczekiwanie na GPS…")
		return
	var target := Vector3(values[0].to_float(),.86,values[1].to_float())
	var distance := player.position.distance_to(target)
	if not live_fix or distance>20:
		player.position = target
		live_fix = true
		_update_camera(1)
	elif distance>.5:
		player.position = player.position.move_toward(target,minf(distance*2,6)*delta)
	gps_label.text = "GPS ±%s m · mapa poglądowa" % values[2]
