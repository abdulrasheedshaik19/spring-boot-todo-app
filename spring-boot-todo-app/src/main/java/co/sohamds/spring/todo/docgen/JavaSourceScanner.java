package co.sohamds.spring.todo.docgen;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.lang.model.element.Modifier;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;

import com.sun.source.tree.AnnotatedTypeTree;
import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.ArrayTypeTree;
import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.NewArrayTree;
import com.sun.source.tree.ParameterizedTypeTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.tree.WildcardTree;
import com.sun.source.util.JavacTask;

import co.sohamds.spring.todo.docgen.ApiModel.Endpoint;
import co.sohamds.spring.todo.docgen.ApiModel.Entity;
import co.sohamds.spring.todo.docgen.ApiModel.Field;

/**
 * Extracts Spring endpoints and JPA entities from Java source. Files are parsed only: nothing is
 * compiled, resolved, or executed, so a value that is not a literal is reported as absent.
 */
final class JavaSourceScanner {

	private static final String WEB_PACKAGE = "org.springframework.web.bind.annotation.";
	private static final String REQUEST_MAPPING = WEB_PACKAGE + "RequestMapping";
	private static final List<String> CONTROLLER_ANNOTATIONS = List.of(
			"org.springframework.stereotype.Controller", WEB_PACKAGE + "RestController");
	private static final Map<String, String> SHORTCUT_MAPPINGS = Map.of(
			WEB_PACKAGE + "GetMapping", "GET",
			WEB_PACKAGE + "PostMapping", "POST",
			WEB_PACKAGE + "PutMapping", "PUT",
			WEB_PACKAGE + "DeleteMapping", "DELETE",
			WEB_PACKAGE + "PatchMapping", "PATCH");
	private static final Set<String> REQUEST_METHODS = Set.of(
			"GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "TRACE");
	private static final String ALL_METHODS = "ALL";

	private static final List<String> PERSISTENCE_PACKAGES = List.of("javax.persistence.", "jakarta.persistence.");
	/** In display order. */
	private static final List<String> KEY_ANNOTATIONS = List.of("Id", "GeneratedValue");

	private static final Comparator<Endpoint> ENDPOINT_ORDER = Comparator
			.comparing((Endpoint endpoint) -> endpoint.path().orElse(""))
			.thenComparing(endpoint -> endpoint.httpMethod().orElse(""))
			.thenComparing(Endpoint::handler);

	private final JavaCompiler compiler;
	private final Consumer<String> warnings;

	JavaSourceScanner(JavaCompiler compiler, Consumer<String> warnings) {
		this.compiler = compiler;
		this.warnings = warnings;
	}

	/** Scans every {@code .java} file under the directory; a missing directory gives an empty model. */
	ApiModel scan(Path sourceDir) throws IOException {
		if (!Files.isDirectory(sourceDir)) {
			return ApiModel.empty();
		}
		List<String> unreadable = new ArrayList<>();
		List<String> sourceFiles = findSourceFiles(sourceDir, unreadable);
		List<Endpoint> endpoints = new ArrayList<>();
		List<Entity> entities = new ArrayList<>();
		int skipped = unreadable.size();

		try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(
				null, null, StandardCharsets.UTF_8)) {
			for (String relativePath : sourceFiles) {
				Optional<CompilationUnitTree> unit = parse(sourceDir, relativePath, fileManager);
				if (unit.isPresent()) {
					collectFromUnit(unit.get(), endpoints, entities);
				} else {
					unreadable.add(relativePath);
					skipped++;
				}
			}
		}
		unreadable.stream().sorted()
				.forEach(path -> warnings.accept("Skipped unreadable or malformed file: " + path));

		return new ApiModel(
				endpoints.stream().distinct().sorted(ENDPOINT_ORDER).collect(Collectors.toList()),
				entities.stream().sorted(Comparator.comparing(Entity::qualifiedName)).collect(Collectors.toList()),
				skipped);
	}

	// --- Files and parsing ---

	private static List<String> findSourceFiles(Path sourceDir, List<String> unreadable) throws IOException {
		List<String> files = new ArrayList<>();
		Files.walkFileTree(sourceDir, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
				if (file.getFileName().toString().endsWith(".java")) {
					files.add(relativePath(sourceDir, file));
				}
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult visitFileFailed(Path file, IOException failure) {
				unreadable.add(relativePath(sourceDir, file));
				return FileVisitResult.CONTINUE;
			}
		});
		files.sort(Comparator.naturalOrder());
		return files;
	}

	private static String relativePath(Path sourceDir, Path file) {
		return sourceDir.relativize(file).toString().replace('\\', '/');
	}

	/** Returns empty if the file cannot be read or has any syntax error. */
	private Optional<CompilationUnitTree> parse(
			Path sourceDir, String relativePath, StandardJavaFileManager fileManager) {
		try {
			JavaFileObject source = new InMemorySource(
					relativePath, Files.readString(sourceDir.resolve(relativePath)));
			DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
			JavacTask task = (JavacTask) compiler.getTask(
					null, fileManager, diagnostics, List.of("-proc:none"), null, List.of(source));
			CompilationUnitTree unit = task.parse().iterator().next();
			// The parser recovers from bad syntax and returns a partial tree, so check explicitly.
			boolean hasErrors = diagnostics.getDiagnostics().stream()
					.anyMatch(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR);
			return hasErrors ? Optional.empty() : Optional.of(unit);
		} catch (IOException | URISyntaxException | RuntimeException failure) {
			return Optional.empty();
		}
	}

	private static final class InMemorySource extends SimpleJavaFileObject {

		private final String content;

		InMemorySource(String relativePath, String content) throws URISyntaxException {
			super(new URI("string", null, "/" + relativePath, null), Kind.SOURCE);
			this.content = content;
		}

		@Override
		public CharSequence getCharContent(boolean ignoreEncodingErrors) {
			return content;
		}
	}

	// --- Classes ---

	private static void collectFromUnit(CompilationUnitTree unit, List<Endpoint> endpoints, List<Entity> entities) {
		Imports imports = Imports.of(unit);
		String packagePrefix = unit.getPackageName() == null ? "" : unit.getPackageName() + ".";
		for (Tree declaration : unit.getTypeDecls()) {
			if (declaration instanceof ClassTree type) {
				collectFromClass(type, type.getSimpleName().toString(), packagePrefix, imports, endpoints, entities);
			}
		}
	}

	private static void collectFromClass(ClassTree type, String className, String packagePrefix, Imports imports,
			List<Endpoint> endpoints, List<Entity> entities) {
		if (type.getKind() == Tree.Kind.CLASS) {
			if (imports.hasAnnotation(type.getModifiers(), CONTROLLER_ANNOTATIONS)) {
				endpoints.addAll(extractEndpoints(type, className, imports));
			}
			if (imports.hasAnnotation(type.getModifiers(), persistenceNames("Entity"))) {
				entities.add(new Entity(packagePrefix + className, extractFields(type, imports)));
			}
		}
		for (Tree member : type.getMembers()) {
			if (member instanceof ClassTree nested) {
				collectFromClass(nested, className + "." + nested.getSimpleName(), packagePrefix, imports,
						endpoints, entities);
			}
		}
	}

	// --- Endpoints ---

	/** Paths and methods declared by one mapping annotation; an empty path string means none was given. */
	private record Mapping(List<Optional<String>> paths, List<Optional<String>> httpMethods) {

		static final Mapping NONE = new Mapping(List.of(Optional.of("")), List.of());
	}

	private static List<Endpoint> extractEndpoints(ClassTree controller, String className, Imports imports) {
		Mapping classMapping = controller.getModifiers().getAnnotations().stream()
				.filter(annotation -> imports.matches(annotation, REQUEST_MAPPING))
				.findFirst()
				.map(annotation -> readMapping(annotation, List.of()))
				.orElse(Mapping.NONE);

		List<Endpoint> endpoints = new ArrayList<>();
		for (Tree member : controller.getMembers()) {
			if (member instanceof MethodTree method) {
				String handler = className + "#" + method.getName();
				findMethodMapping(method, imports)
						.ifPresent(mapping -> endpoints.addAll(combine(classMapping, mapping, handler)));
			}
		}
		return endpoints;
	}

	private static Optional<Mapping> findMethodMapping(MethodTree method, Imports imports) {
		for (AnnotationTree annotation : method.getModifiers().getAnnotations()) {
			if (imports.matches(annotation, REQUEST_MAPPING)) {
				return Optional.of(readMapping(annotation, List.of()));
			}
			for (Map.Entry<String, String> shortcut : SHORTCUT_MAPPINGS.entrySet()) {
				if (imports.matches(annotation, shortcut.getKey())) {
					return Optional.of(readMapping(annotation, List.of(Optional.of(shortcut.getValue()))));
				}
			}
		}
		return Optional.empty();
	}

	private static Mapping readMapping(AnnotationTree annotation, List<Optional<String>> impliedMethods) {
		List<Optional<String>> paths = argumentValues(annotation, Set.of("value", "path"))
				.map(JavaSourceScanner::stringLiteral)
				.collect(Collectors.toList());
		List<Optional<String>> methods = Stream.concat(
				impliedMethods.stream(),
				argumentValues(annotation, Set.of("method")).map(JavaSourceScanner::requestMethod))
				.collect(Collectors.toList());
		return new Mapping(paths.isEmpty() ? Mapping.NONE.paths() : paths, methods);
	}

	private static Stream<ExpressionTree> argumentValues(AnnotationTree annotation, Set<String> names) {
		return annotation.getArguments().stream().flatMap(argument -> {
			String name = "value";
			ExpressionTree value = argument;
			if (argument instanceof AssignmentTree assignment) {
				name = assignment.getVariable().toString();
				value = assignment.getExpression();
			}
			if (!names.contains(name)) {
				return Stream.empty();
			}
			return value instanceof NewArrayTree array ? array.getInitializers().stream() : Stream.of(value);
		});
	}

	private static Optional<String> stringLiteral(ExpressionTree expression) {
		return expression instanceof LiteralTree literal && literal.getValue() instanceof String text
				? Optional.of(text)
				: Optional.empty();
	}

	private static Optional<String> requestMethod(ExpressionTree expression) {
		String name = "";
		if (expression instanceof MemberSelectTree select) {
			name = select.getIdentifier().toString();
		} else if (expression instanceof IdentifierTree identifier) {
			name = identifier.getName().toString();
		}
		return Optional.of(name).filter(REQUEST_METHODS::contains);
	}

	private static List<Endpoint> combine(Mapping classMapping, Mapping methodMapping, String handler) {
		Set<Optional<String>> httpMethods = new HashSet<>(classMapping.httpMethods());
		httpMethods.addAll(methodMapping.httpMethods());
		if (httpMethods.isEmpty()) {
			httpMethods.add(Optional.of(ALL_METHODS));
		}

		List<Endpoint> endpoints = new ArrayList<>();
		for (Optional<String> prefix : classMapping.paths()) {
			for (Optional<String> path : methodMapping.paths()) {
				Optional<String> fullPath = prefix.flatMap(start -> path.map(end -> joinPaths(start, end)));
				httpMethods.forEach(httpMethod -> endpoints.add(new Endpoint(httpMethod, fullPath, handler)));
			}
		}
		return endpoints;
	}

	private static String joinPaths(String prefix, String path) {
		String joined;
		if (prefix.isEmpty() || path.isEmpty()) {
			joined = prefix + path;
		} else {
			joined = prefix.replaceAll("/+$", "") + "/" + path.replaceAll("^/+", "");
		}
		return joined.startsWith("/") ? joined : "/" + joined;
	}

	// --- Entities ---

	private static List<Field> extractFields(ClassTree entity, Imports imports) {
		List<Field> fields = new ArrayList<>();
		for (Tree member : entity.getMembers()) {
			if (member instanceof VariableTree field
					&& !field.getModifiers().getFlags().contains(Modifier.STATIC)) {
				List<String> keyAnnotations = KEY_ANNOTATIONS.stream()
						.filter(name -> imports.hasAnnotation(field.getModifiers(), persistenceNames(name)))
						.map(name -> "@" + name)
						.collect(Collectors.toList());
				fields.add(new Field(field.getName().toString(), typeText(field.getType()), keyAnnotations));
			}
		}
		fields.sort(Comparator.comparing(Field::name));
		return fields;
	}

	private static List<String> persistenceNames(String simpleName) {
		return PERSISTENCE_PACKAGES.stream().map(prefix -> prefix + simpleName).collect(Collectors.toList());
	}

	/** The type as declared, without type annotations, whose arguments must not reach the document. */
	private static String typeText(Tree type) {
		if (type instanceof AnnotatedTypeTree annotated) {
			return typeText(annotated.getUnderlyingType());
		}
		if (type instanceof ArrayTypeTree array) {
			return typeText(array.getType()) + "[]";
		}
		if (type instanceof ParameterizedTypeTree generic) {
			return typeText(generic.getType()) + generic.getTypeArguments().stream()
					.map(JavaSourceScanner::typeText)
					.collect(Collectors.joining(", ", "<", ">"));
		}
		if (type instanceof WildcardTree wildcard) {
			return switch (wildcard.getKind()) {
				case EXTENDS_WILDCARD -> "? extends " + typeText(wildcard.getBound());
				case SUPER_WILDCARD -> "? super " + typeText(wildcard.getBound());
				default -> "?";
			};
		}
		if (type instanceof MemberSelectTree select) {
			return typeText(select.getExpression()) + "." + select.getIdentifier();
		}
		return type.toString();
	}

	// --- Annotation matching ---

	/** The imports of one file, used to tell apart annotations that share a simple name. */
	private record Imports(Map<String, String> explicit, Set<String> wildcardPackages) {

		static Imports of(CompilationUnitTree unit) {
			Map<String, String> explicit = new HashMap<>();
			Set<String> wildcardPackages = new HashSet<>();
			for (ImportTree statement : unit.getImports()) {
				if (statement.isStatic()) {
					continue;
				}
				String name = statement.getQualifiedIdentifier().toString();
				int lastDot = name.lastIndexOf('.');
				if (name.endsWith(".*")) {
					wildcardPackages.add(name.substring(0, lastDot));
				} else {
					explicit.put(name.substring(lastDot + 1), name);
				}
			}
			return new Imports(explicit, wildcardPackages);
		}

		boolean hasAnnotation(ModifiersTree modifiers, List<String> qualifiedNames) {
			return modifiers.getAnnotations().stream()
					.anyMatch(annotation -> qualifiedNames.stream().anyMatch(name -> matches(annotation, name)));
		}

		boolean matches(AnnotationTree annotation, String qualifiedName) {
			String written = annotation.getAnnotationType().toString();
			if (written.equals(qualifiedName)) {
				return true;
			}
			int lastDot = qualifiedName.lastIndexOf('.');
			if (!written.equals(qualifiedName.substring(lastDot + 1))) {
				return false;
			}
			// An explicit import takes precedence over a wildcard one, as in the language itself.
			String imported = explicit.get(written);
			return imported != null
					? imported.equals(qualifiedName)
					: wildcardPackages.contains(qualifiedName.substring(0, lastDot));
		}
	}
}
