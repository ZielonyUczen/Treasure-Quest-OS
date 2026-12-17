class_name ScenarioSchema
extends RefCounted

## G3D-03: wspólny schemat scenariusza wirtualnego (JSON-safe) i walidacja.
## Android/GPS pozostaje autorytetem w trybie terenowym; ten schemat jest tylko wirtualny.

const SCENARIO_ID := "world01"
const VERSION := 1
const MARKER_COUNT := 4
const QUESTION_COUNT := 3


static func prototype() -> Dictionary:
	return {
		"id": SCENARIO_ID,
		"version": VERSION,
		"name": "Enchanted Forest",
		"markers": [
			{"x": 0.0, "y": 0.0, "z": -6.0},
			{"x": 9.0, "y": 0.0, "z": -12.0},
			{"x": -8.0, "y": 0.0, "z": -16.0},
			{"x": 0.0, "y": 0.0, "z": -23.0},
		],
		"questions": [
			"Co wskazuje północ?",
			"Ile boków ma trójkąt?",
			"Co otwiera zamek?",
		],
		"options": [
			["Kompas", "Latarnia", "Mapa bez kierunków"],
			["Dwa", "Trzy", "Cztery"],
			["Kamień", "Liść", "Klucz"],
		],
		"correct": [0, 1, 2],
		"reach": 2.5,
		"keys": 3,
		"ending": "chest",
	}


static func validate(data: Dictionary) -> Array[String]:
	var errors: Array[String] = []
	if str(data.get("id", "")) != SCENARIO_ID:
		errors.append("id != %s" % SCENARIO_ID)
	if int(data.get("version", 0)) != VERSION:
		errors.append("version != %d" % VERSION)

	var markers = data.get("markers", [])
	if markers.size() != MARKER_COUNT:
		errors.append("markers.size() != %d" % MARKER_COUNT)
	else:
		for i in range(markers.size()):
			var m = markers[i]
			if not (m is Dictionary):
				errors.append("markers[%d] nie jest Dictionary" % i)
				continue
			for key in ["x", "y", "z"]:
				if not m.has(key) or (typeof(m[key]) != TYPE_FLOAT and typeof(m[key]) != TYPE_INT):
					errors.append("markers[%d].%s nie jest liczbą" % [i, key])

	var questions = data.get("questions", [])
	if questions.size() != QUESTION_COUNT:
		errors.append("questions.size() != %d" % QUESTION_COUNT)

	var options = data.get("options", [])
	if options.size() != QUESTION_COUNT:
		errors.append("options.size() != %d" % QUESTION_COUNT)
	else:
		for i in range(options.size()):
			if not (options[i] is Array) or options[i].size() != 3:
				errors.append("options[%d] != 3 odpowiedzi" % i)

	var correct = data.get("correct", [])
	if correct.size() != QUESTION_COUNT:
		errors.append("correct.size() != %d" % QUESTION_COUNT)
	else:
		for i in range(correct.size()):
			var c := int(correct[i])
			if c < 0 or c > 2:
				errors.append("correct[%d] poza zakresem 0..2" % i)

	if float(data.get("reach", 0.0)) <= 0.0:
		errors.append("reach <= 0")
	if int(data.get("keys", 0)) != 3:
		errors.append("keys != 3")

	return errors
