package co.sohamds.spring.todo.docgen;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Replaces identifiers and path segments that contain a sensitive term. */
final class SensitiveDataRedactor {

	static final String REDACTED = "[REDACTED]";

	/** Lower case without separators, to match the output of {@link #isSensitive}'s normalization. */
	private static final List<String> SENSITIVE_TERMS = List.of(
			"password", "secret", "token", "apikey", "credential", "authorization");

	private static final Pattern IDENTIFIER = Pattern.compile("[\\p{javaJavaIdentifierPart}-]+");

	private SensitiveDataRedactor() {
	}

	/** Redacts each sensitive identifier in a name, qualified name, handler, or type. */
	static String redactIdentifiers(String text) {
		return IDENTIFIER.matcher(text)
				.replaceAll(match -> isSensitive(match.group()) ? REDACTED : "$0");
	}

	/** Redacts each sensitive segment of a path that uses {@code /} separators. */
	static String redactPath(String path) {
		return Arrays.stream(path.split("/", -1))
				.map(segment -> isSensitive(segment) ? REDACTED : segment)
				.collect(Collectors.joining("/"));
	}

	private static boolean isSensitive(String text) {
		String normalized = text.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
		return SENSITIVE_TERMS.stream().anyMatch(normalized::contains);
	}
}
