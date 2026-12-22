package co.sohamds.spring.todo.docgen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs the whole generator. Maven runs these tests from the module folder, not the repository root. */
class DocGeneratorIntegrationTest {

	private static final String REAL_SOURCE = "src/main/java";
	private static final String NO_ENDPOINTS = "## Controller Endpoints\n\n`Not Found`\n";
	private static final String NO_ENTITIES = "## Domain Entities\n\n`Not Found`\n";
	private static final String CONTROLLER = """
			import org.springframework.stereotype.Controller;
			import org.springframework.web.bind.annotation.GetMapping;
			@Controller class ItemController { @GetMapping("/items") void list() {} }
			""";
	private static final String ENTITY = """
			import javax.persistence.Entity;
			@Entity class Item { String name; }
			""";

	@TempDir
	Path tempDir;

	private final ByteArrayOutputStream errors = new ByteArrayOutputStream();
	private Path sourceDir;
	private Path outputFile;

	@BeforeEach
	void createSourceDir() throws IOException {
		sourceDir = Files.createDirectory(tempDir.resolve("source"));
		outputFile = tempDir.resolve("docs/generated/api-and-model.md");
	}

	@Test
	void ac1DocumentsRealSourceExactly() throws IOException {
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
				| GET | `/` | `TodoController#index` |
				| POST | `/todoDelete/{id}` | `TodoController#delete` |
				| POST | `/todoNew` | `TodoController#add` |
				| POST | `/todoUpdate/{id}` | `TodoController#update` |
				| GET | `/todos` | `TodoController#todos` |

				## Domain Entities

				### `co.sohamds.spring.todo.domain.Todo`

				| Field | Type | Key Annotations |
				|---|---|---|
				| `completed` | `String` | `Not Found` |
				| `id` | `long` | `@Id`, `@GeneratedValue` |
				| `todoItem` | `String` | `Not Found` |
				""", generate(REAL_SOURCE));
		assertEquals("", errors.toString());
	}

	@Test
	void ac1RepeatedRunsAreByteIdentical() throws IOException {
		generate(REAL_SOURCE);
		byte[] first = Files.readAllBytes(outputFile);
		generate(REAL_SOURCE);

		assertArrayEquals(first, Files.readAllBytes(outputFile));
	}

	@Test
	void ac2MissingFolderShowsNotFound() throws IOException {
		String document = generate(tempDir.resolve("missing").toString());

		assertTrue(document.contains("| Source Path | `Not Found` |"), document);
		assertTrue(document.contains(NO_ENDPOINTS), document);
		assertTrue(document.contains(NO_ENTITIES), document);
		assertTrue(errors.toString().contains("Source directory not found"), errors.toString());
	}

	@Test
	void ac2EmptyFolderShowsNotFound() throws IOException {
		String document = generate(sourceDir.toString());

		assertTrue(document.contains(NO_ENDPOINTS), document);
		assertTrue(document.contains(NO_ENTITIES), document);
	}

	@Test
	void ac2ControllersOnlyShowsNotFoundForEntities() throws IOException {
		writeSource("ItemController.java", CONTROLLER);
		String document = generate(sourceDir.toString());

		assertTrue(document.contains("| GET | `/items` | `ItemController#list` |"), document);
		assertTrue(document.contains(NO_ENTITIES), document);
	}

	@Test
	void ac2EntitiesOnlyShowsNotFoundForEndpoints() throws IOException {
		writeSource("Item.java", ENTITY);
		String document = generate(sourceDir.toString());

		assertTrue(document.contains(NO_ENDPOINTS), document);
		assertTrue(document.contains("| `name` | `String` | `Not Found` |"), document);
	}

	@Test
	void malformedFileIsSkippedAndCounted() throws IOException {
		writeSource("Broken.java", "import javax.persistence.Entity; @Entity class Broken { String oops");
		writeSource("Item.java", ENTITY);
		String document = generate(sourceDir.toString());

		assertTrue(document.contains("### `Item`"), document);
		assertFalse(document.contains("Broken"), document);
		assertTrue(document.contains("| Skipped Files | 1 |"), document);
		assertTrue(errors.toString().contains("Broken.java"), errors.toString());
	}

	@Test
	void sensitiveNamesAreRedactedAndValuesNeverAppear() throws IOException {
		writeSource("Account.java", """
				import javax.persistence.Entity;
				@Entity class Account { String userPassword = "fake-value"; String nickname = "fake-value"; }
				""");
		writeSource("ResetController.java", """
				import org.springframework.stereotype.Controller;
				import org.springframework.web.bind.annotation.GetMapping;
				@Controller class ResetController { @GetMapping("/reset/token/{id}") void reset() {} }
				""");
		String document = generate(sourceDir.toString());

		assertTrue(document.contains("| `[REDACTED]` | `String` | `Not Found` |"), document);
		assertTrue(document.contains("`/reset/[REDACTED]/{id}`"), document);
		assertFalse(document.contains("userPassword"), document);
		assertFalse(document.contains("fake-value"), document);
	}

	@Test
	void sourceOutsideWorkingDirectoryDoesNotLeakItsPath() throws IOException {
		writeSource("Item.java", ENTITY);

		assertTrue(generate(sourceDir.toString()).contains("| Source Path | `Not Found` |"));
	}

	@Test
	void unwritableOutputReturnsOne() throws IOException {
		Files.createDirectories(outputFile);

		assertEquals(1, run(REAL_SOURCE));
		assertTrue(errors.toString().contains("Document not written"), errors.toString());
	}

	@Test
	void invalidPathArgumentReturnsOne() {
		assertEquals(1, run("bad\0path"));
		assertTrue(errors.toString().contains("Invalid path argument"), errors.toString());
		assertFalse(Files.exists(outputFile));
	}

	private String generate(String source) throws IOException {
		assertEquals(0, run(source), errors.toString());
		return Files.readString(outputFile);
	}

	private int run(String source) {
		return DocGeneratorMain.run(new String[] { source, outputFile.toString() }, new PrintStream(errors, true));
	}

	private void writeSource(String fileName, String content) throws IOException {
		Files.writeString(sourceDir.resolve(fileName), content);
	}
}
