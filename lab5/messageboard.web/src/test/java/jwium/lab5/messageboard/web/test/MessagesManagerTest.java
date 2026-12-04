
package jwium.lab5.messageboard.web.test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import jwium.lab5.messageboard.web.model.Message;
import jwium.lab5.messageboard.web.model.MessageStatus;
import jwium.lab5.messageboard.web.model.MessagesManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.*;

/*
 * Tests the funcionality of the MessagesManager class.
 * 
 * <p>Documentation documented with the help of AI (Model: Gemini).
 * <p>Methods named with the help of AI (Model: Gemini).
 * 
 * @author Rafal Lobaza
 * @version 2.0
 */
public class MessagesManagerTest {
    private MessagesManager manager;

    @BeforeEach
    void setUp() {
        manager = new MessagesManager();
    }

    // Verifies addDescriptionFromArgs(ArrayList<String>) for single argument, multiple arguments (first element boundary), and empty list.
    @ParameterizedTest
    @MethodSource("descriptionArgsCases")
    void addDescriptionFromArgs_validAndBoundaryLists_setsExpectedDescriptionAndResult(ArrayList<String> args, boolean expectedResult, String expectedDescription, String caseDescription) {
        boolean result = manager.addDescriptionFromArgs(args);
        assertEquals(expectedResult, result, "Unexpected return value from addDescriptionFromArgs for: " + caseDescription);
        assertEquals(expectedDescription, manager.getDescription(), "Unexpected manager description for: " + caseDescription);
    }

    // Provides argument lists covering single item, multiple items, and empty list cases.
    private static Stream<Arguments> descriptionArgsCases() {
        return Stream.of(
                Arguments.of(new ArrayList<>(List.of("This is the description.")), true, "This is the description.", "single argument"),
                Arguments.of(new ArrayList<>(List.of("This is the first argument.", "This is the second argument.")), true, "This is the first argument.", "multiple arguments using first element"),
                Arguments.of(new ArrayList<>(), false, "", "empty argument list")
        );
    }

    // Verifies addDescriptionFromArgs(null) throws NullPointerException.
    @ParameterizedTest
    @MethodSource("nullDescriptionArgsCases")
    void addDescriptionFromArgs_nullList_throwsNullPointerException(ArrayList<String> args) {
        assertThrows(NullPointerException.class, () -> manager.addDescriptionFromArgs(args), "Expected NullPointerException when args list is null");
    }

    // Provides null list input for exception testing.
    private static Stream<Arguments> nullDescriptionArgsCases() {
        return Stream.of(Arguments.of((ArrayList<String>) null));
    }

    // Verifies addMessage(Message) for a visible message and a hidden message (added to messages list, hidden excluded from visible list model).
    @ParameterizedTest
    @MethodSource("messageObjectCases")
    void addMessage_validAndHiddenMessageObjects_updatesMessagesAndListModel(Message msg, int expectedMessagesSize, int expectedModelSize, boolean checkSameInModel, String caseDescription) {
        manager.addMessage(msg);
        assertEquals(expectedMessagesSize, manager.getMessages().size(), "Unexpected messages list size for: " + caseDescription);
        assertSame(msg, manager.getMessages().get(0), "Expected added Message instance at index 0 for: " + caseDescription);
        assertEquals(expectedModelSize, manager.getMessagesListModel().getSize(), "Unexpected visible list model size for: " + caseDescription);
        if (checkSameInModel) {
            assertSame(msg, manager.getMessagesListModel().getElementAt(0), "Expected visible list model element to match added Message for: " + caseDescription);
        }
    }

    // Provides a visible Message and a HIDDEN Message to verify visibility filtering in the list model.
    private static Stream<Arguments> messageObjectCases() {
        Message visibleMsg = new Message("This is the content.", "user");
        Message hiddenMsg = new Message("This is the hidden message.", "user");
        hiddenMsg.setStatus(MessageStatus.HIDDEN);
        return Stream.of(
                Arguments.of(visibleMsg, 1, 1, true, "valid visible message"),
                Arguments.of(hiddenMsg, 1, 0, false, "hidden message")
        );
    }

    // Verifies addMessage((Message) null) throws NullPointerException during list model refresh.
    @ParameterizedTest
    @MethodSource("nullMessageCases")
    void addMessage_nullMessageObject_addsNullToMessagesAndThrowsInListModelRefresh(Message msg) {
        assertThrows(NullPointerException.class, () -> manager.addMessage(msg), "Expected NullPointerException when adding null Message");
    }

    // Provides null Message input for exception testing.
    private static Stream<Arguments> nullMessageCases() {
        return Stream.of(Arguments.of((Message) null));
    }

    // Verifies addMessage(String content) across standard text, empty string, and null content without throwing.
    @ParameterizedTest
    @MethodSource("contentOnlyCases")
    void addMessage_contentOnly_createsMessageWithExpectedContentAndDefaultAuthor(String content, String expectedContent, int expectedModelSize, String caseDescription) {
        assertDoesNotThrow(() -> manager.addMessage(content), "addMessage(String) should not throw for: " + caseDescription);
        assertEquals(1, manager.getMessages().size(), "Expected exactly one message for: " + caseDescription);
        assertEquals(expectedContent, manager.getMessages().get(0).getContent(), "Unexpected message content for: " + caseDescription);
        assertEquals("unknown_user", manager.getMessages().get(0).getAuthor(), "Expected default author unknown_user for: " + caseDescription);
        assertEquals(expectedModelSize, manager.getMessagesListModel().getSize(), "Unexpected list model size for: " + caseDescription);
    }

    // Provides content values covering regular text, empty string, and null.
    private static Stream<Arguments> contentOnlyCases() {
        return Stream.of(
                Arguments.of("Hello world!", "Hello world!", 1, "standard content"),
                Arguments.of("", "", 1, "empty content"),
                Arguments.of(null, null, 1, "null content")
        );
    }

    // Verifies addMessage(String content, String author) across regular values, empty strings, and null values.
    @ParameterizedTest
    @MethodSource("contentAndAuthorCases")
    void addMessage_contentAndAuthor_createsMessageWithExpectedValues(String content, String author, String expectedContent, String expectedAuthor, int expectedModelSize, String caseDescription) {
        assertDoesNotThrow(() -> manager.addMessage(content, author), "addMessage(String, String) should not throw for: " + caseDescription);
        assertEquals(1, manager.getMessages().size(), "Expected exactly one message for: " + caseDescription);
        assertEquals(expectedContent, manager.getMessages().get(0).getContent(), "Unexpected content for: " + caseDescription);
        assertEquals(expectedAuthor, manager.getMessages().get(0).getAuthor(), "Unexpected author for: " + caseDescription);
        assertEquals(expectedModelSize, manager.getMessagesListModel().getSize(), "Unexpected list model size for: " + caseDescription);
    }

    // Provides content and author pairs covering normal values, empty strings, and nulls.
    private static Stream<Arguments> contentAndAuthorCases() {
        return Stream.of(
                Arguments.of("This is the message.", "user", "This is the message.", "user", 1, "valid content and author"),
                Arguments.of("", "", "", "", 1, "empty content and empty author"),
                Arguments.of(null, null, null, null, 1, "null content and null author")
        );
    }

    // Verifies removeMessage(Message) when removing an existing message vs. a non-existent or null message.
    @ParameterizedTest
    @MethodSource("removeMessageCases")
    void removeMessage_existingAndNonExistentOrNull_updatesCollectionsAsExpected(boolean removeExisting, boolean useNull, boolean expectedRemoved, int expectedSize, boolean expectSecondRemaining, String caseDescription) {
        Message m1 = new Message("This is the first message.", "user1");
        Message m2 = new Message("This is the second message.", "user2");
        Message notAdded = new Message("This is the message that will not be added.", "user2");
        manager.addMessage(m1);
        manager.addMessage(m2);

        Message target = removeExisting ? m1 : (useNull ? null : notAdded);
        Message expectedRemaining = expectSecondRemaining ? m2 : m1;
        boolean removed = manager.removeMessage(target);

        assertEquals(expectedRemoved, removed, "Unexpected removeMessage result for: " + caseDescription);
        assertEquals(expectedSize, manager.getMessages().size(), "Unexpected messages list size for: " + caseDescription);
        assertEquals(expectedSize, manager.getMessagesListModel().getSize(), "Unexpected list model size for: " + caseDescription);
        assertSame(expectedRemaining, manager.getMessages().get(0), "Unexpected remaining message at index 0 for: " + caseDescription);
        assertSame(expectedRemaining, manager.getMessagesListModel().getElementAt(0), "Unexpected remaining model element at index 0 for: " + caseDescription);
    }

    // Provides cases for removing an existing message, a non-existent message, and null.
    private static Stream<Arguments> removeMessageCases() {
        return Stream.of(
                Arguments.of(true, false, true, 1, true, "existing message"),
                Arguments.of(false, false, false, 2, false, "non-existent message"),
                Arguments.of(false, true, false, 2, false, "null message")
        );
    }

    // Verifies case-sensitive substring filtering by author and status updates across matching and non-matching messages.
    @ParameterizedTest
    @MethodSource("filterQueryCases")
    void filterMessagesByAuthor_caseSensitiveSubstring_showsOnlyMatchingMessages(String query, int expectedVisibleCount, String expectedFirstContent, String expectedSecondContent, MessageStatus expectedSecondStatus) {
        manager.addMessage("This is the first message.", "User");
        manager.addMessage("This is the second message.", "user");
        manager.addMessage("This is the third message.", "User123");
        manager.addMessage("This is the fourth message.", "test_name");

        manager.filterMessagesByAuthor(query);

        assertEquals(expectedVisibleCount, manager.getMessagesListModel().getSize(), "Unexpected visible message count for query: " + query);
        assertEquals(expectedFirstContent, manager.getMessagesListModel().getElementAt(0).getContent(), "Unexpected first matching message content");
        assertEquals(expectedSecondContent, manager.getMessagesListModel().getElementAt(1).getContent(), "Unexpected second matching message content");
        assertEquals(MessageStatus.VISIBLE, manager.getMessages().get(0).getStatus(), "First matching message should remain VISIBLE");
        assertEquals(expectedSecondStatus, manager.getMessages().get(1).getStatus(), "Non-matching message should be HIDDEN");
        assertEquals(4, manager.getMessages().size(), "Total stored messages count should remain unchanged");
    }

    // Provides author filter query for case-sensitive matching.
    private static Stream<Arguments> filterQueryCases() {
        return Stream.of(Arguments.of("Use", 2, "This is the first message.", "This is the third message.", MessageStatus.HIDDEN));
    }

    // Verifies null, empty, and blank filter queries on both an empty and a populated manager without throwing.
    @ParameterizedTest
    @MethodSource("boundaryFilterQueries")
    void filterMessagesByAuthor_nullEmptyOrBlankOnEmptyAndPopulatedList_handlesBoundaryCases(String query) {
        assertDoesNotThrow(() -> manager.filterMessagesByAuthor(query), "Filtering on empty list should not throw for query: '" + query + "'");
        assertEquals(0, manager.getMessagesListModel().getSize(), "Visible model on empty list should stay empty for query: '" + query + "'");

        manager.addMessage("This is the first message.", "user1");
        manager.addMessage("This is the second message.", "user2");

        assertDoesNotThrow(() -> manager.filterMessagesByAuthor(query), "Filtering on populated list should not throw for query: '" + query + "'");
        assertEquals(2, manager.getMessagesListModel().getSize(), "All messages should stay visible for query: '" + query + "'");
    }

    // Provides null, empty string, and whitespace-only filter queries.
    private static Stream<Arguments> boundaryFilterQueries() {
        return Stream.of(Arguments.of((String) null), Arguments.of(""), Arguments.of("   "));
    }

    // Verifies stopFilteringMessages() on a populated filtered manager and on an empty manager.
    @ParameterizedTest
    @MethodSource("stopFilteringCases")
    void stopFilteringMessages_filteredAndEmptyStates_restoresVisibilityAsExpected(boolean populateAndFilter, int expectedSize) {
        if (populateAndFilter) {
            manager.addMessage("This is the first message.", "user1");
            manager.addMessage("This is the second message.", "user2");
            manager.filterMessagesByAuthor("user1");
            assertEquals(1, manager.getMessagesListModel().getSize(), "Expected 1 visible message before stopping filter");
        }

        assertDoesNotThrow(() -> manager.stopFilteringMessages(), "stopFilteringMessages() should not throw");
        assertEquals(expectedSize, manager.getMessages().size(), "Unexpected messages list size after stopFilteringMessages()");
        assertEquals(expectedSize, manager.getMessagesListModel().getSize(), "Unexpected list model size after stopFilteringMessages()");
        assertTrue(manager.getMessages().stream().allMatch(m -> m.getStatus() == MessageStatus.VISIBLE), "All messages should have VISIBLE status after stopFilteringMessages()");
    }

    // Provides two states: filtered populated manager and empty manager.
    private static Stream<Arguments> stopFilteringCases() {
        return Stream.of(Arguments.of(true, 2), Arguments.of(false, 0));
    }
}
