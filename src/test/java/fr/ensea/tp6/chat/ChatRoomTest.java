package fr.ensea.tp6.chat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the main functions of the chat room.
 */
class ChatRoomTest {

    private ChatRoom room;

    /**
     * Creates an empty chat room before each test.
     */
    @BeforeEach
    void setUp() {
        room = new ChatRoom();
    }

    /**
     * Checks that a new room is empty.
     */
    @Test
    void testEmptyRoom() {

        assertEquals(0, room.getClientCount());
    }

    /**
     * Checks that clients can join the room.
     */
    @Test
    void testAddClient() {

        PrintWriter client =
                new PrintWriter(new StringWriter());

        room.addClient(client);

        assertEquals(1, room.getClientCount());
    }

    /**
     * Checks that clients can leave the room.
     */
    @Test
    void testRemoveClient() {

        PrintWriter client =
                new PrintWriter(new StringWriter());

        room.addClient(client);
        room.removeClient(client);

        assertEquals(0, room.getClientCount());
    }

    /**
     * Checks that messages are sent to the other clients.
     */
    @Test
    void testBroadcast() {

        StringWriter buffer1 = new StringWriter();
        StringWriter buffer2 = new StringWriter();
        StringWriter buffer3 = new StringWriter();

        PrintWriter client1 = new PrintWriter(buffer1, true);
        PrintWriter client2 = new PrintWriter(buffer2, true);
        PrintWriter client3 = new PrintWriter(buffer3, true);

        room.addClient(client1);
        room.addClient(client2);
        room.addClient(client3);

        room.broadcast("Hello everyone", client1);

        assertEquals("", buffer1.toString());

        assertEquals(
                "Hello everyone",
                buffer2.toString().strip());

        assertEquals(
                "Hello everyone",
                buffer3.toString().strip());
    }

    /**
     * Checks that disconnected clients do not receive messages.
     */
    @Test
    void testDisconnectedClient() {

        StringWriter buffer1 = new StringWriter();
        StringWriter buffer2 = new StringWriter();
        StringWriter buffer3 = new StringWriter();

        PrintWriter client1 = new PrintWriter(buffer1, true);
        PrintWriter client2 = new PrintWriter(buffer2, true);
        PrintWriter client3 = new PrintWriter(buffer3, true);

        room.addClient(client1);
        room.addClient(client2);
        room.addClient(client3);

        room.removeClient(client3);

        room.broadcast("Hello", client1);

        assertEquals("", buffer1.toString());
        assertEquals("Hello", buffer2.toString().strip());
        assertEquals("", buffer3.toString());

        assertEquals(2, room.getClientCount());
    }

    /**
     * Checks broadcasting in an empty room.
     */
    @Test
    void testBroadcastEmptyRoom() {

        PrintWriter sender =
                new PrintWriter(new StringWriter());

        assertDoesNotThrow(
                () -> room.broadcast("Hello", sender));
    }
}