extends Node3D

# A full game day takes 12 minutes. Weather changes independently of the clock.
const SKY := ["Pogodnie","Deszcz","Mgła","Śnieg"]
var hour := 9.0
var weather := 0
var remaining := 80.0
var wet := 0.0
var cold := 0.0
var haze := 0.0
var sun: DirectionalLight3D
var sky: Environment
var actor: Node3D
var rain: CPUParticles3D
var snow: CPUParticles3D
var lantern: OmniLight3D
var lamp_positions: Array[Vector3] = []
var street_lights: Array[OmniLight3D] = []
var bulbs: Array[StandardMaterial3D] = []
var time_button: Button
var weather_button: Button

func _particles(winter: bool) -> CPUParticles3D:
	var emitter := CPUParticles3D.new()
	emitter.amount = 270 if winter else 450
	emitter.lifetime = 4 if winter else .95
	emitter.local_coords = false
	emitter.emission_shape = CPUParticles3D.EMISSION_SHAPE_BOX
	emitter.emission_box_extents = Vector3(9,1.8,9)
	emitter.direction = Vector3(.12,-1,0)
	emitter.spread = 12 if winter else 3
	emitter.gravity = Vector3(.3,-.5,0) if winter else Vector3(.3,-9,0)
	emitter.initial_velocity_min = 1.5 if winter else 10
	emitter.initial_velocity_max = 2.7 if winter else 14
	var mesh := BoxMesh.new()
	mesh.size = Vector3(.065,.065,.065) if winter else Vector3(.018,.40,.018)
	var mat := StandardMaterial3D.new()
	mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	mat.albedo_color = Color.WHITE if winter else Color("#90b6cc")
	mesh.material = mat
	emitter.mesh = mesh
	emitter.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	emitter.emitting = false
	add_child(emitter)
	return emitter

func setup(env: Environment, day_sun: DirectionalLight3D, player: Node3D, hud: Control) -> void:
	sun = day_sun
	sky = env
	actor = player
	rain = _particles(false)
	snow = _particles(true)
	lantern = OmniLight3D.new()
	lantern.light_color = Color("#ffce92")
	lantern.omni_range = 9
	add_child(lantern)
	# Reuse four local lights instead of allocating a light per lamp.
	for i in mini(4,lamp_positions.size()):
		var light := OmniLight3D.new()
		light.light_color = Color("#ffba73")
		light.omni_range = 8.5
		street_lights.append(light)
		add_child(light)
	time_button = control(hud,20,134)
	time_button.pressed.connect(func(): hour = fmod(hour+6,24))
	weather_button = control(hud,162,158)
	weather_button.pressed.connect(func(): change((weather+1)%SKY.size()))

func control(hud: Control, x: int, width: int) -> Button:
	var button := Button.new()
	button.position = Vector2(x,85)
	button.custom_minimum_size = Vector2(width,48)
	button.add_theme_font_size_override("font_size",16)
	hud.add_child(button)
	return button

func change(next: int) -> void:
	weather = next
	remaining = randf_range(70,130)
	rain.emitting = weather==1
	snow.emitting = weather==3

func _process(delta: float) -> void:
	hour = fmod(hour + delta/30.0,24)
	remaining -= delta
	if remaining <= 0:
		change((weather+randi_range(1,3))%4)
	time_button.text = "%02d:%02d  +6h" % [int(hour), int(hour*60)%60]
	weather_button.text = SKY[weather] + "  ›"
	wet = move_toward(wet,float(weather==1),delta*.24)
	cold = move_toward(cold,float(weather==3),delta*.24)
	haze = move_toward(haze,float(weather==2),delta*.18)
	var clouds := wet*.64+cold*.50+haze*.65
	var elevation := sin((hour-6)*PI/12)
	var daylight := smoothstep(-.18,.35,elevation)
	var sunset := 1.0-smoothstep(.0,.38,absf(elevation))
	var tint := Color("#111d38").lerp(Color("#95c8e2"),daylight).lerp(Color("#ef995f"),sunset*.62)
	tint = tint.lerp(Color("#788796"),clouds*daylight)
	sky.background_color = tint
	sky.fog_light_color = tint.lerp(Color("#cedeec"),daylight*.48)
	sky.fog_density = .006 + wet*.012 + haze*.052 + cold*.019
	sky.ambient_light_color = Color("#768dc1").lerp(Color("#d9e9ff"),daylight)
	sky.ambient_light_energy = .29 + .20*daylight
	sun.rotation_degrees = Vector3(-maxf(8,elevation*68),hour*15-210,0)
	sun.light_color = Color("#ffe7c9").lerp(Color("#ff995a"),sunset)
	sun.light_energy = daylight*(1-clouds)*.74
	lantern.position = actor.position+Vector3.UP*1.6
	lantern.light_energy = (1-daylight)*1.95
	if daylight<1.0:
		lamp_positions.sort_custom(func(a,b): return actor.position.distance_squared_to(a)<actor.position.distance_squared_to(b))
	for i in street_lights.size():
		street_lights[i].position = lamp_positions[i]
		street_lights[i].light_energy = (1-daylight)*3.5
	for bulb in bulbs:
		bulb.emission_energy_multiplier = (1-daylight)*2.5
	rain.position = actor.position+Vector3.UP*7
	snow.position = actor.position+Vector3.UP*6
