extends Node3D

const NAMES := ["Kartografka","Tropiciel","Strażnik"]
var joints: Array[Node3D] = []
var clock := 0.0
var stride := 0.0
var hero := 0
var mixer: AnimationPlayer
var models := ["map","scout","guard"]

func _load_model() -> bool:
	var doc := GLTFDocument.new()
	var state := GLTFState.new()
	var path := "res://actors/%s.glb" % models[hero]
	if doc.append_from_file(path,state)!=OK:
		return false
	var model := doc.generate_scene(state) as Node3D
	if not model:
		return false
	mixer = null
	for node in model.find_children("*","AnimationPlayer",true,false):
		mixer = node
		break
	for clip in ["Idle","Walk","Run"]:
		if mixer==null or not mixer.has_animation(clip):
			mixer = null
			model.free()
			return false
		mixer.get_animation(clip).loop_mode = Animation.LOOP_LINEAR
	model.position.y = -.79
	model.rotation.y = PI
	add_child(model)
	mixer.play("Idle")
	return true


func _piece(parent: Node3D, pos: Vector3, size: Vector3, color: String, shape := "ball") -> void:
	var visual := MeshInstance3D.new()
	var mesh: PrimitiveMesh
	if shape=="box":
		mesh = BoxMesh.new()
	elif shape=="hat":
		var cap := CylinderMesh.new()
		cap.radial_segments = 12
		cap.top_radius = .41
		cap.height = 1
		mesh = cap
	else:
		var ball := SphereMesh.new()
		ball.radial_segments = 12
		ball.rings = 6
		mesh = ball
	var mat := StandardMaterial3D.new()
	mat.albedo_color = Color(color)
	visual.mesh = mesh
	visual.material_override = mat
	visual.scale = size
	visual.position = pos
	parent.add_child(visual)

func dress(index: int) -> void:
	for child in get_children():
		child.queue_free()
	joints.clear()
	hero = index
	mixer = null
	if _load_model():
		return
	var coat: String = ["#217f81","#457239","#394d78"][hero]
	var trim: String = ["#f8b74d","#bb632c","#d8af57"][hero]
	var skin: String = ["#c68862","#805038","#dba57a"][hero]
	_piece(self,Vector3(0,.19,0),Vector3(.61,.77,.43),coat)
	_piece(self,Vector3(0,-.03,0),Vector3(.59,.115,.45),"#482c20","hat")
	_piece(self,Vector3(0,.47,0),Vector3(.54,.165,.46),trim,"hat")
	_piece(self,Vector3(0,.715,0),Vector3(.48,.53,.45),skin)
	for side in [-1,1]:
		var leg := Node3D.new()
		add_child(leg)
		joints.append(leg)
		leg.position = Vector3(side*.135,-.11,0)
		_piece(leg,Vector3(0,-.235,0),Vector3(.24,.61,.24),"#393335")
		_piece(leg,Vector3(0,-.56,-.045),Vector3(.235,.245,.35),"#472c20","box")
		var arm := Node3D.new()
		add_child(arm)
		joints.append(arm)
		arm.position = Vector3(side*.315,.39,0)
		_piece(arm,Vector3(0,-.2,0),Vector3(.215,.54,.24),coat)
		_piece(arm,Vector3(0,-.466,0),Vector3(.155,.197,.162),skin)
		_piece(self,Vector3(side*.088,.74,-.21),Vector3(.043,.056,.038),"#261814")
	match hero:
		0:
			_piece(self,Vector3(0,.945,0),Vector3(.81,.065,.81),"#92572c","hat")
			_piece(self,Vector3(0,1.018,0),Vector3(.51,.158,.51),"#c98641","hat")
			_piece(self,Vector3(.16,.11,.235),Vector3(.39,.375,.17),"#8e4523","box")
			_piece(self,Vector3(.16,.17,.332),Vector3(.34,.12,.03),trim,"box")
			_piece(self,Vector3(0,.61,.223),Vector3(.16,.46,.165),"#522b1c")
		1:
			_piece(self,Vector3(0,.762,.092),Vector3(.6,.675,.535),"#2c4826")
			_piece(self,Vector3(0,.18,.254),Vector3(.47,.56,.26),"#76472c","box")
			_piece(self,Vector3(0,.43,.28),Vector3(.64,.14,.18),trim)
		2:
			_piece(self,Vector3(0,.909,0),Vector3(.542,.31,.52),"#718ba2","hat")
			_piece(self,Vector3(0,1.102,0),Vector3(.084,.22,.48),"#bd3e31")
			_piece(self,Vector3(0,.09,.275),Vector3(.72,.82,.14),trim)
			_piece(self,Vector3(0,.09,.322),Vector3(.615,.705,.11),coat)
			_piece(self,Vector3(0,.09,.39),Vector3(.18,.18,.045),trim)

func animate(delta: float, speed: float) -> void:
	var moving := speed>.12
	if mixer!=null:
		var target := "Run" if speed>2.45 else ("Walk" if moving else "Idle")
		if mixer.current_animation!=target:
			mixer.play(target,.18)
		mixer.speed_scale = clampf(speed/(3.1 if target=="Run" else 1.35),.65,1.65) if moving else 1.0
		return
	clock += delta
	stride = move_toward(stride,1.0 if moving else 0.0,delta*6)
	var step := sin(clock*12)*stride
	for i in joints.size():
		joints[i].rotation.x = step * [.63,-.48,-.63,.48][i]
	position.y = sin(clock*2.6)*.012 + abs(step)*.055
	rotation.z = step*.038
