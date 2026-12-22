package co.sohamds.spring.todo.docgen;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import co.sohamds.spring.todo.docgen.ApiModel.Endpoint;
import co.sohamds.spring.todo.docgen.ApiModel.Entity;
import co.sohamds.spring.todo.docgen.ApiModel.Field;

/** Renders an {@link ApiModel} as Markdown with LF line endings. Expects an already sorted model. */
final class ApiModelMarkdownRenderer {

	private static final String STORY_ID = "US-01";
	private static final String GENERATOR = "DocGeneratorMain";
	private static final String NOT_FOUND = code("Not Found");

	String render(ApiModel model, Optional<String> sourcePath) {
		StringBuilder document = new StringBuilder("# API & Domain Model\n\n");
		appendMetadata(document, model, sourcePath);
		appendEndpoints(document, model.endpoints());
		appendEntities(document, model.entities());
		return document.toString();
	}

	private static void appendMetadata(StringBuilder document, ApiModel model, Optional<String> sourcePath) {
		appendHeader(document, "Property", "Value");
		appendRow(document, "Source Path", pathCell(sourcePath));
		appendRow(document, "Story ID", code(STORY_ID));
		appendRow(document, "Generator", code(GENERATOR));
		if (model.skippedFiles() > 0) {
			appendRow(document, "Skipped Files", String.valueOf(model.skippedFiles()));
		}
	}

	private static void appendEndpoints(StringBuilder document, List<Endpoint> endpoints) {
		document.append("\n## Controller Endpoints\n\n");
		if (endpoints.isEmpty()) {
			document.append(NOT_FOUND).append('\n');
			return;
		}
		appendHeader(document, "HTTP Method", "Path", "Handler");
		for (Endpoint endpoint : endpoints) {
			appendRow(document,
					endpoint.httpMethod().orElse(NOT_FOUND),
					pathCell(endpoint.path()),
					identifierCell(endpoint.handler()));
		}
	}

	private static void appendEntities(StringBuilder document, List<Entity> entities) {
		document.append("\n## Domain Entities\n");
		if (entities.isEmpty()) {
			document.append('\n').append(NOT_FOUND).append('\n');
			return;
		}
		for (Entity entity : entities) {
			document.append("\n### ").append(identifierCell(entity.qualifiedName())).append("\n\n");
			appendHeader(document, "Field", "Type", "Key Annotations");
			if (entity.fields().isEmpty()) {
				appendRow(document, NOT_FOUND, NOT_FOUND, NOT_FOUND);
			}
			for (Field field : entity.fields()) {
				appendRow(document,
						identifierCell(field.name()),
						identifierCell(field.type()),
						annotationsCell(field.keyAnnotations()));
			}
		}
	}

	private static void appendHeader(StringBuilder document, String... titles) {
		appendRow(document, titles);
		document.append("|---".repeat(titles.length)).append("|\n");
	}

	private static void appendRow(StringBuilder document, String... cells) {
		document.append("| ").append(String.join(" | ", cells)).append(" |\n");
	}

	// Cells are redacted first and escaped second, so escaping cannot hide a sensitive term.

	private static String pathCell(Optional<String> path) {
		return path.map(value -> code(SensitiveDataRedactor.redactPath(value))).orElse(NOT_FOUND);
	}

	private static String identifierCell(String value) {
		return code(SensitiveDataRedactor.redactIdentifiers(value));
	}

	private static String annotationsCell(List<String> annotations) {
		return annotations.isEmpty()
				? NOT_FOUND
				: annotations.stream().map(ApiModelMarkdownRenderer::code).collect(Collectors.joining(", "));
	}

	private static String code(String value) {
		String escaped = value.replaceAll("\\R", " ").replace("|", "\\|");
		return escaped.contains("`") ? "`` " + escaped + " ``" : "`" + escaped + "`";
	}
}
