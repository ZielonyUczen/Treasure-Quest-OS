extends RefCounted

# Only virtual positions are persisted. Never read Android field progress.
const FILE := "user://expedition-v1.json"

static func valid(d: Variant) -> bool:
	if typeof(d)!=TYPE_DICTIONARY:
		return false
	for key in ["version","x","z","stage","hero","yaw"]:
		if typeof(d.get(key)) not in [TYPE_INT,TYPE_FLOAT] or not is_finite(float(d[key])):
			return false
	return d.version==1 and absf(d.x)<=309 and absf(d.z)<=309 and d.stage>=0 and d.stage<=4 and d.stage==int(d.stage) and d.hero>=0 and d.hero<=2 and d.hero==int(d.hero)

static func read() -> Dictionary:
	for path in [FILE,FILE+".bak"]:
		if FileAccess.file_exists(path):
			var value = JSON.parse_string(FileAccess.get_file_as_string(path))
			if valid(value):
				return value
	return {}

static func write(point: Vector3, stage: int, hero: int, yaw: float) -> bool:
	var record := {"version":1,"x":point.x,"z":point.z,"stage":stage,"hero":hero,"yaw":yaw}
	if not valid(record):
		return false
	var temp := FILE+".tmp"
	var file := FileAccess.open(temp,FileAccess.WRITE)
	if not file:
		return false
	file.store_string(JSON.stringify(record))
	file.flush()
	var ok := file.get_error()==OK
	file.close()
	if not ok or not valid(JSON.parse_string(FileAccess.get_file_as_string(temp))):
		return false
	if FileAccess.file_exists(FILE) and valid(JSON.parse_string(FileAccess.get_file_as_string(FILE))):
		if DirAccess.rename_absolute(FILE,FILE+".bak")!=OK:
			return false
	return DirAccess.rename_absolute(temp,FILE)==OK
