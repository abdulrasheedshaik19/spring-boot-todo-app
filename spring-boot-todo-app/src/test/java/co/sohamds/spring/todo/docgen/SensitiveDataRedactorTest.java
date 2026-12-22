package co.sohamds.spring.todo.docgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SensitiveDataRedactorTest {

	@ParameterizedTest
	@ValueSource(strings = { "password", "secret", "token", "apiKey", "credential", "authorization",
			"API_KEY", "api-key", "userPassword", "PASS_WORD", "refreshTokenId" })
	void redactsEveryTermAndVariant(String name) {
		assertEquals("[REDACTED]", SensitiveDataRedactor.redactIdentifiers(name));
		assertEquals("/[REDACTED]", SensitiveDataRedactor.redactPath("/" + name));
	}

	@ParameterizedTest
	@CsvSource({
			"/reset/token/{id}, /reset/[REDACTED]/{id}",
			"/users/{apiKey}/, /users/[REDACTED]/",
			"src/secret-app/java, src/[REDACTED]/java" })
	void redactsOnlyTheMatchingPathSegment(String path, String expected) {
		assertEquals(expected, SensitiveDataRedactor.redactPath(path));
	}

	@Test
	void redactsOnlyTheMatchingIdentifier() {
		assertEquals("Map<String, [REDACTED]>", SensitiveDataRedactor.redactIdentifiers("Map<String, AuthToken>"));
		assertEquals("[REDACTED]#reset", SensitiveDataRedactor.redactIdentifiers("PasswordController#reset"));
		assertEquals("com.example.[REDACTED]", SensitiveDataRedactor.redactIdentifiers("com.example.Credential"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "todoItem", "/todoDelete/{id}", "List<String>", "price$value", "/", "" })
	void leavesSafeTextUnchanged(String text) {
		assertEquals(text, SensitiveDataRedactor.redactIdentifiers(text));
		assertEquals(text, SensitiveDataRedactor.redactPath(text));
	}
}
