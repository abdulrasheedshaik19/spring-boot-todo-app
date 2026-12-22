package co.sohamds.spring.todo.docgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import co.sohamds.spring.todo.docgen.ApiModel.Endpoint;
import co.sohamds.spring.todo.docgen.ApiModel.Entity;
import co.sohamds.spring.todo.docgen.ApiModel.Field;

class ApiModelMarkdownRendererTest {

	@Test
	void rendersCompleteDocument() {
		ApiModel model = new ApiModel(
				List.of(new Endpoint(Optional.of("GET"), Optional.of("/items"), "ItemController#list")),
				List.of(new Entity("demo.Item", List.of(
						new Field("id", "long", List.of("@Id", "@GeneratedValue")),
						new Field("name", "String", List.of())))),
				0);

		assertEquals("""
				# API & Domain Model

				| Property | Value |
				|---|---|
				| Source Path | `src/main/java` |
				| Story ID | `US-01` |
				| Generator | `DocGeneratorMain` |

				## Controller Endpoints

				| HTTP Method | Path | Handler |
				|---|---|---|
				| GET | `/items` | `ItemController#list` |

				## Domain Entities

				### `demo.Item`

				| Field | Type | Key Annotations |
				|---|---|---|
				| `id` | `long` | `@Id`, `@GeneratedValue` |
				| `name` | `String` | `Not Found` |
				""", render(model));
	}

	@Test
	void emptyModelShowsNotFoundInEverySection() {
		String document = new ApiModelMarkdownRenderer().render(ApiModel.empty(), Optional.empty());

		assertTrue(document.contains("| Source Path | `Not Found` |\n"), document);
		assertTrue(document.contains("## Controller Endpoints\n\n`Not Found`\n"), document);
		assertTrue(document.contains("## Domain Entities\n\n`Not Found`\n"), document);
	}

	@Test
	void missingValuesShowNotFound() {
		String document = render(new ApiModel(
				List.of(new Endpoint(Optional.empty(), Optional.empty(), "C#m")),
				List.of(new Entity("demo.Empty", List.of())),
				0));

		assertTrue(document.contains("| `Not Found` | `Not Found` | `C#m` |\n"), document);
		assertTrue(document.contains("| `Not Found` | `Not Found` | `Not Found` |\n"), document);
	}

	@Test
	void redactsSensitiveNamesTypesAndPaths() {
		String document = new ApiModelMarkdownRenderer().render(new ApiModel(
				List.of(new Endpoint(Optional.of("GET"), Optional.of("/reset/token/{id}"), "SecretController#m")),
				List.of(new Entity("demo.Account", List.of(new Field("apiKey", "Credential", List.of())))),
				0), Optional.of("my-secret/src"));

		assertTrue(document.contains("| Source Path | `[REDACTED]/src` |"), document);
		assertTrue(document.contains("| GET | `/reset/[REDACTED]/{id}` | `[REDACTED]#m` |"), document);
		assertTrue(document.contains("| `[REDACTED]` | `[REDACTED]` | `Not Found` |"), document);
	}

	@Test
	void escapesPipesAndLineBreaks() {
		String document = render(new ApiModel(
				List.of(new Endpoint(Optional.of("GET"), Optional.of("/{type:a|b}\r\n/x"), "C#m")), List.of(), 0));

		assertTrue(document.contains("| GET | `/{type:a\\|b} /x` | `C#m` |\n"), document);
		assertFalse(document.contains("\r"));
	}

	@Test
	void skippedFilesAppearOnlyAboveZero() {
		assertFalse(render(ApiModel.empty()).contains("Skipped Files"));
		assertTrue(render(new ApiModel(List.of(), List.of(), 2)).contains("| Skipped Files | 2 |\n"));
	}

	private static String render(ApiModel model) {
		return new ApiModelMarkdownRenderer().render(model, Optional.of("src/main/java"));
	}
}
