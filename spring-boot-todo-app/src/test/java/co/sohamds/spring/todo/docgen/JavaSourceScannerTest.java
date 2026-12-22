package co.sohamds.spring.todo.docgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.tools.ToolProvider;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import co.sohamds.spring.todo.docgen.ApiModel.Endpoint;
import co.sohamds.spring.todo.docgen.ApiModel.Entity;
import co.sohamds.spring.todo.docgen.ApiModel.Field;

class JavaSourceScannerTest {

	private static final String WEB_IMPORTS = """
			package demo;
			import org.springframework.stereotype.Controller;
			import org.springframework.web.bind.annotation.*;
			""";

	@TempDir
	Path sourceDir;

	private final List<String> warnings = new ArrayList<>();

	// --- Endpoints ---

	@Test
	void mappingWithoutPathResolvesToRoot() throws IOException {
		assertEndpoints("@Controller class C { @GetMapping void index() {} }", "GET / C#index");
	}

	@Test
	void readsEveryMappingAnnotation() throws IOException {
		assertEndpoints("""
				@RestController class C {
					@GetMapping("/a") void a() {}
					@PostMapping(value = "/b") void b() {}
					@PutMapping(path = "/c") void c() {}
					@DeleteMapping("/d") void d() {}
					@PatchMapping("/e") void e() {}
					void notAnEndpoint() {}
				}
				""", "GET /a C#a", "POST /b C#b", "PUT /c C#c", "DELETE /d C#d", "PATCH /e C#e");
	}

	@ParameterizedTest
	@ValueSource(strings = { "/api|/x", "/api/|x", "api|/x", "/api/|/x" })
	void joinsPrefixAndPathWithOneSlash(String prefixAndPath) throws IOException {
		String[] parts = prefixAndPath.split("\\|");
		assertEndpoints("""
				@Controller @RequestMapping("%s") class C { @GetMapping("%s") void m() {} }
				""".formatted(parts[0], parts[1]), "GET /api/x C#m");
	}

	@Test
	void prefixAloneIsUsedWhenMethodHasNoPath() throws IOException {
		assertEndpoints("@Controller @RequestMapping(\"/api\") class C { @GetMapping void m() {} }", "GET /api C#m");
	}

	@Test
	void pathArraysProduceEveryCombination() throws IOException {
		assertEndpoints("""
				@Controller @RequestMapping({"/v1", "/v2"}) class C {
					@GetMapping(path = {"/a", "/b"}) void m() {}
				}
				""", "GET /v1/a C#m", "GET /v1/b C#m", "GET /v2/a C#m", "GET /v2/b C#m");
	}

	@Test
	void requestMappingUsesDeclaredMethodsOrAll() throws IOException {
		assertEndpoints("""
				@Controller class C {
					@RequestMapping("/any") void any() {}
					@RequestMapping(value = "/two", method = {RequestMethod.POST, RequestMethod.GET}) void two() {}
				}
				""", "ALL /any C#any", "GET /two C#two", "POST /two C#two");
	}

	@Test
	void classLevelMethodsAreCombinedWithMethodLevelOnes() throws IOException {
		assertEndpoints("""
				@Controller @RequestMapping(path = "/api", method = RequestMethod.HEAD) class C {
					@GetMapping("/a") void a() {}
					@RequestMapping("/b") void b() {}
				}
				""", "GET /api/a C#a", "HEAD /api/a C#a", "HEAD /api/b C#b");
	}

	@Test
	void nonLiteralPathIsAbsent() throws IOException {
		assertEndpoints("""
				@Controller class C {
					static final String PATH = "/constant";
					@GetMapping(PATH) void constant() {}
					@GetMapping(PATH + "/x") void expression() {}
				}
				""", "GET <absent> C#constant", "GET <absent> C#expression");
	}

	@Test
	void nonLiteralPrefixMakesWholePathAbsent() throws IOException {
		assertEndpoints("@Controller @RequestMapping(Paths.API) class C { @GetMapping(\"/a\") void a() {} }",
				"GET <absent> C#a");
	}

	@Test
	void nestedControllerIsNamedAfterItsOuterClass() throws IOException {
		assertEndpoints("class Outer { @Controller static class Inner { @GetMapping(\"/n\") void m() {} } }",
				"GET /n Outer.Inner#m");
	}

	@Test
	void mappingsOutsideAControllerAreIgnored() throws IOException {
		assertEndpoints("class C { @GetMapping(\"/a\") void a() {} }");
	}

	@Test
	void annotationsInCommentsAndStringsAreIgnored() throws IOException {
		assertEndpoints("""
				@Controller class C {
					// @GetMapping("/line") void line() {}
					/* @GetMapping("/block") void block() {} */
					String text = "@GetMapping(\\"/string\\")";
				}
				""");
	}

	@Test
	void sameNamedAnnotationFromAnotherPackageIsIgnored() throws IOException {
		writeSource("C.java", """
				import org.springframework.stereotype.Controller;
				import org.springframework.web.bind.annotation.*;
				import other.GetMapping;
				@Controller class C { @GetMapping("/a") void a() {} }
				""");
		writeSource("E.java", "import other.Entity; @Entity class E { int id; }");
		writeSource("NoImport.java", "@Entity class NoImport { int id; }");

		assertEquals(ApiModel.empty(), scan());
	}

	@Test
	void fullyQualifiedAnnotationsAreMatched() throws IOException {
		writeSource("C.java", """
				@org.springframework.stereotype.Controller class C {
					@org.springframework.web.bind.annotation.GetMapping("/q") void q() {}
				}
				""");

		assertEquals(List.of("GET /q C#q"), describe(scan().endpoints()));
	}

	// --- Entities ---

	@ParameterizedTest
	@ValueSource(strings = { "javax", "jakarta" })
	void readsEntitiesFromBothPersistencePackages(String root) throws IOException {
		writeSource("E.java", """
				package demo;
				import %s.persistence.*;
				@Entity class E {
					static final long serialVersionUID = 1L;
					private String name;
					@GeneratedValue(strategy = GenerationType.AUTO) @Id private long id;
				}
				""".formatted(root));

		assertEquals(List.of(new Entity("demo.E", List.of(
				new Field("id", "long", List.of("@Id", "@GeneratedValue")),
				new Field("name", "String", List.of())))), scan().entities());
	}

	@Test
	void showsTypesAsDeclaredWithoutTypeAnnotations() throws IOException {
		writeSource("E.java", """
				import javax.persistence.Entity;
				@Entity class E {
					java.util.Map<String, ? extends Number> a;
					int[] b;
					java.util.List<@Pattern(regexp = "hidden") String> c;
				}
				""");

		assertEquals(List.of("java.util.Map<String, ? extends Number>", "int[]", "java.util.List<String>"),
				scan().entities().get(0).fields().stream().map(Field::type).collect(Collectors.toList()));
	}

	// --- Ordering and resilience ---

	@Test
	void sortsEndpointsAndEntities() throws IOException {
		writeSource("a/Z.java", "package a; import javax.persistence.Entity; @Entity class Z {}");
		writeSource("z/A.java", "package z; import javax.persistence.Entity; @Entity class A {}");
		writeSource("C.java", WEB_IMPORTS + """
				@Controller class C {
					@PostMapping("/b") void first() {}
					@GetMapping("/b") void second() {}
					@GetMapping("/a") void third() {}
				}
				""");

		ApiModel model = scan();

		assertEquals(List.of("GET /a C#third", "GET /b C#second", "POST /b C#first"), describe(model.endpoints()));
		assertEquals(List.of("a.Z", "z.A"),
				model.entities().stream().map(Entity::qualifiedName).collect(Collectors.toList()));
	}

	@Test
	void skipsMalformedAndUndecodableFiles() throws IOException {
		writeSource("Broken.java", WEB_IMPORTS + "@Controller class Broken { @GetMapping(\"/x\") void x() { ");
		Files.write(sourceDir.resolve("Binary.java"), "class \u00e9 {}".getBytes(StandardCharsets.ISO_8859_1));
		writeSource("Good.java", WEB_IMPORTS + "@Controller class Good { @GetMapping(\"/ok\") void ok() {} }");

		ApiModel model = scan();

		assertEquals(List.of("GET /ok Good#ok"), describe(model.endpoints()));
		assertEquals(2, model.skippedFiles());
		assertEquals(2, warnings.size());
		assertTrue(warnings.get(0).endsWith("Binary.java"), warnings.get(0));
		assertTrue(warnings.get(1).endsWith("Broken.java"), warnings.get(1));
	}

	@Test
	void missingDirectoryGivesEmptyModel() throws IOException {
		assertEquals(ApiModel.empty(), newScanner().scan(sourceDir.resolve("missing")));
	}

	// --- Helpers ---

	private void assertEndpoints(String classSource, String... expected) throws IOException {
		writeSource("C.java", WEB_IMPORTS + classSource);
		ApiModel model = scan();
		assertEquals(0, model.skippedFiles(), "the fixture must be valid Java");
		assertEquals(List.of(expected).stream().sorted().collect(Collectors.toList()),
				describe(model.endpoints()).stream().sorted().collect(Collectors.toList()));
	}

	private static List<String> describe(List<Endpoint> endpoints) {
		return endpoints.stream()
				.map(endpoint -> endpoint.httpMethod().orElse("<absent>") + " "
						+ endpoint.path().orElse("<absent>") + " " + endpoint.handler())
				.collect(Collectors.toList());
	}

	private ApiModel scan() throws IOException {
		return newScanner().scan(sourceDir);
	}

	private JavaSourceScanner newScanner() {
		return new JavaSourceScanner(ToolProvider.getSystemJavaCompiler(), warnings::add);
	}

	private void writeSource(String relativePath, String content) throws IOException {
		Path file = sourceDir.resolve(relativePath);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}
}
