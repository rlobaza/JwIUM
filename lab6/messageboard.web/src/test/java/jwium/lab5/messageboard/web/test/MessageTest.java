package jwium.lab5.messageboard.web.test;

import java.lang.reflect.Field;
import java.util.stream.Stream;
import jwium.lab5.messageboard.web.model.Message;
import jwium.lab5.messageboard.web.model.MessageData;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.*;

/*
 * Tests the funcionality of the Message class.
 * 
 * <p>Documentation documented with the help of AI (Model: Gemini).
 * <p>Methods named with the help of AI (Model: Gemini).
 * 
 * @author Rafal Lobaza
 * @version 2.0
 */
class MessageTest {

    // Verifies toString() formatting across valid and boundary Message configurations (content, author, default constructor, whitespace, special characters, and null values).
    @ParameterizedTest
    @MethodSource("toStringCases")
    void toString_validAndBoundaryCases_formatsExpectedOutput(Message message, String expectedSuffix, String regexPattern, String caseDescription){
        String result = message.toString();

        assertNotNull(result, "toString() result should not be null for: " + caseDescription);
        assertTrue(result.endsWith(expectedSuffix), "Unexpected toString() suffix for: " + caseDescription);
        assertTrue(result.matches(regexPattern), "Unexpected toString() format for: " + caseDescription);
    }

    // Provides test cases covering standard messages, default author, default constructor, empty/whitespace strings, special characters, and null fields.
    // generated with AI (Model: Gemini).
    private static Stream<Arguments> toStringCases() {
        return Stream.of(
                Arguments.of(
                        new Message("Hello world!", "user"),
                        " - user: Hello world!",
                        "\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2} - user: Hello world!",
                        "valid content and author"
                ),
                Arguments.of(
                        new Message("This is a message."),
                        " - unknown_user: This is a message.",
                        "\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2} - unknown_user: This is a message.",
                        "content only with default author unknown_user"
                ),
                Arguments.of(
                        new Message(),
                        " - unknown_user: ",
                        "\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2} - unknown_user: ",
                        "default constructor with empty content"
                ),
                Arguments.of(
                        new Message("   ", ""),
                        " - :    ",
                        ".* - :    ",
                        "whitespace content and empty author"
                ),
                Arguments.of(
                        new Message("Test: 100% [OK] - finished!", "user_user-1"),
                        " - user_user-1: Test: 100% [OK] - finished!",
                        ".* - user_user-1: Test: 100% \\[OK\\] - finished!",
                        "special characters and punctuation"
                ),
                Arguments.of(
                        new Message(null, null),
                        " - null: null",
                        ".* - null: null",
                        "null content and null author"
                )
        );
    }

    // Verifies that toString() throws NullPointerException when postTime in MessageData is null.
    @ParameterizedTest
    @MethodSource("nullPostTimeMessages")
    void toString_nullPostTimeInMessageData_throwsNullPointerException(Message message) {
        // Replaces messageData via reflection so postTime is null before calling toString().
        try {
            Field dataField = Message.class.getDeclaredField("messageData");
            dataField.setAccessible(true);
            MessageData originalData = (MessageData) dataField.get(message);
            MessageData brokenData = new MessageData(originalData.content(), originalData.author(), null);
            dataField.set(message, brokenData);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            fail("Failed to set postTime to null via reflection: " + e.getMessage());
        }

        assertThrows(NullPointerException.class, message::toString, "Expected toString() to throw NullPointerException when postTime is null");
    }

    // Provides a Message instance used to test null postTime handling in toString().
    private static Stream<Message> nullPostTimeMessages() {
        return Stream.of(new Message("Is this the content?", "user"));
    }
}
