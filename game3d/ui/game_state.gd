class_name GameState
extends RefCounted

## Wybrany świat dla przepływu menu → loading → gra.
## Prototyp nadal renderuje WORLD-01; wartość jest zapisana dla kolejnych etapów.

static var world_id := "world01"


static func set_world(id: String) -> void:
	world_id = id


static func get_world() -> String:
	return world_id
