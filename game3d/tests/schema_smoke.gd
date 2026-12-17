extends SceneTree
## G3D-03 schema smoke: prototyp poprawny, zepsuty scenariusz odrzucony (headless).

func _initialize() -> void:
	_run()


func _run() -> void:
	var schema = load("res://core/scenario_schema.gd")
	var data: Dictionary = schema.prototype()
	var errors: Array = schema.validate(data)
	if not errors.is_empty():
		_fail("prototyp: " + str(errors))
		return

	var bad: Dictionary = data.duplicate(true)
	bad["questions"].remove_at(1)
	var bad_errors: Array = schema.validate(bad)
	if bad_errors.is_empty():
		_fail("zepsuty scenariusz przeszedł walidację")
		return
	print("SCHEMA_SMOKE_OK prototype=1 rejected=%d" % bad_errors.size())
	quit(0)


func _fail(reason: String) -> void:
	push_error("SCHEMA_SMOKE_FAIL: " + reason)
	quit(1)
