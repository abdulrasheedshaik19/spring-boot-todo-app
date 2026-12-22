package co.sohamds.spring.todo.docgen;

import java.util.List;
import java.util.Optional;

/**
 * What the scanner found in the source. A value that could not be determined is an empty
 * {@link Optional}; how it is displayed is up to the renderer.
 */
record ApiModel(List<Endpoint> endpoints, List<Entity> entities, int skippedFiles) {

	ApiModel {
		endpoints = List.copyOf(endpoints);
		entities = List.copyOf(entities);
	}

	static ApiModel empty() {
		return new ApiModel(List.of(), List.of(), 0);
	}

	record Endpoint(Optional<String> httpMethod, Optional<String> path, String handler) {
	}

	record Entity(String qualifiedName, List<Field> fields) {

		Entity {
			fields = List.copyOf(fields);
		}
	}

	record Field(String name, String type, List<String> keyAnnotations) {

		Field {
			keyAnnotations = List.copyOf(keyAnnotations);
		}
	}
}
