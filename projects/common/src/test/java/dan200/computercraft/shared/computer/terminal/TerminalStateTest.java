// SPDX-FileCopyrightText: 2020 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.shared.computer.terminal;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.core.apis.TermMethods;
import dan200.computercraft.core.terminal.Terminal;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests {@link TerminalState} round tripping works as expected.
 */
public class TerminalStateTest {
    @Test
    public void chineseInputSurvivesTerminalSync() throws LuaException {
        var terminal = new NetworkedTerminal(8, 1, true);
        var methods = new TermMethods() {
            @Override
            public Terminal getTerminal() {
                return terminal;
            }
        };
        methods.blit(
            StandardCharsets.UTF_8.encode("A中文B"),
            StandardCharsets.US_ASCII.encode("01234567"), StandardCharsets.US_ASCII.encode("ffffffff")
        );
        assertEquals(6, terminal.getCursorX());
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        TerminalState.create(terminal).write(buffer);
        var copy = read(buffer);
        checkEqual(terminal, copy);
        assertEquals('中', copy.getLine(0).cjkAt(1));
        assertEquals('文', copy.getLine(0).cjkAt(3));
        assertEquals("012457", copy.getTextColourLine(0).toString().substring(0, 6));
    }

    @RepeatedTest(5)
    public void testRoundTrip() {
        var terminal = randomTerminal();

        var buffer = new FriendlyByteBuf(Unpooled.directBuffer());
        TerminalState.create(terminal).write(buffer);

        checkEqual(terminal, read(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    private static NetworkedTerminal randomTerminal() {
        var random = new Random();
        var terminal = new NetworkedTerminal(10, 5, true);
        for (var y = 0; y < terminal.getHeight(); y++) {
            var buffer = terminal.getLine(y);
            for (var x = 0; x < buffer.length(); x++) buffer.setChar(x, (char) (random.nextInt(26) + 65));
        }

        terminal.setTextColour(random.nextInt(16));
        terminal.setBackgroundColour(random.nextInt(16));
        terminal.setCursorPos(random.nextInt(terminal.getWidth()), random.nextInt(terminal.getHeight()));

        return terminal;
    }

    private static void checkEqual(Terminal expected, Terminal actual) {
        assertNotNull(expected, "Expected cannot be null");
        assertNotNull(actual, "Actual cannot be null");
        assertEquals(expected.isColour(), actual.isColour(), "isColour must match");
        assertEquals(expected.getHeight(), actual.getHeight(), "Heights must match");
        assertEquals(expected.getWidth(), actual.getWidth(), "Widths must match");
        assertEquals(expected.getTextColour(), actual.getTextColour(), "Text colours must match");
        assertEquals(expected.getBackgroundColour(), actual.getBackgroundColour(), "Background colours must match");
        assertEquals(expected.getCursorX(), actual.getCursorX(), "Cursor x must match");
        assertEquals(expected.getCursorY(), actual.getCursorY(), "Cursor y must match");

        for (var y = 0; y < expected.getHeight(); y++) {
            assertEquals(expected.getLine(y).toString(), actual.getLine(y).toString());
        }
    }

    private static NetworkedTerminal read(FriendlyByteBuf buffer) {
        return new TerminalState(buffer).create();
    }
}
