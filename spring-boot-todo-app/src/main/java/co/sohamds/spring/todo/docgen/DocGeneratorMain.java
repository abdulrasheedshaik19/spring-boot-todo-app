package co.sohamds.spring.todo.docgen;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Optional;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/**
 * Generates the API and domain model document. Usage:
 * {@code DocGeneratorMain [sourceDir] [outputFile]}, run from the repository root.
 */
public final class DocGeneratorMain {

	private static final String DEFAULT_SOURCE_DIR = "spring-boot-todo-app/src/main/java";
	private static final String DEFAULT_OUTPUT_FILE = "docs/generated/api-and-model.md";

	private DocGeneratorMain() {
	}

	public static void main(String[] args) {
		System.exit(run(args, System.err));
	}

	/** Returns the exit code: 0 if the document was written, 1 if it was not. */
	static int run(String[] args, PrintStream err) {
		// Checked before the scanner is loaded, because its parser classes are absent from a JRE.
		JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
		if (compiler == null) {
			err.println("ERROR: No Java compiler available. Run the generator with a JDK, not a JRE.");
			return 1;
		}
		try {
			Path sourceDir = Path.of(args.length > 0 ? args[0] : DEFAULT_SOURCE_DIR);
			Path outputFile = Path.of(args.length > 1 ? args[1] : DEFAULT_OUTPUT_FILE);
			write(outputFile, generate(sourceDir, compiler, err));
			return 0;
		} catch (InvalidPathException failure) {
			err.println("ERROR: Invalid path argument: " + failure.getMessage());
		} catch (IOException failure) {
			err.println("ERROR: Document not written (" + failure.getClass().getSimpleName() + "): "
					+ failure.getMessage());
		}
		return 1;
	}

	private static String generate(Path sourceDir, JavaCompiler compiler, PrintStream err) throws IOException {
		ApiModel model = new JavaSourceScanner(compiler, message -> warn(err, message)).scan(sourceDir);
		Optional<String> displayPath = Optional.empty();
		if (Files.isDirectory(sourceDir)) {
			displayPath = relativeToWorkingDirectory(sourceDir);
		} else {
			warn(err, "Source directory not found: " + sourceDir);
		}
		if (model.endpoints().isEmpty()) {
			warn(err, "No controller endpoints found.");
		}
		if (model.entities().isEmpty()) {
			warn(err, "No domain entities found.");
		}
		return new ApiModelMarkdownRenderer().render(model, displayPath);
	}

	/** Empty for a path outside the working directory, which could reveal a username. */
	private static Optional<String> relativeToWorkingDirectory(Path path) {
		Path workingDirectory = Path.of("").toAbsolutePath().normalize();
		Path absolute = path.toAbsolutePath().normalize();
		if (!absolute.startsWith(workingDirectory)) {
			return Optional.empty();
		}
		String relative = workingDirectory.relativize(absolute).toString().replace('\\', '/');
		return Optional.of(relative.isEmpty() ? "." : relative);
	}

	private static void write(Path outputFile, String document) throws IOException {
		Path parent = outputFile.getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}
		Files.writeString(outputFile, document);
	}

	private static void warn(PrintStream err, String message) {
		err.println("WARNING: " + message);
	}
}
