// SPDX-FileCopyrightText: 2017 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.core.util;

import dan200.computercraft.core.input.ComputerInput;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public final class StringUtil {
    public static final int MAX_PASTE_LENGTH = 512;

    private StringUtil() {
    }

    /**
     * Convert a Unicode character to a terminal one.
     *
     * @param chr The Unicode character.
     * @return The terminal character. This is either in the range [0, 255] (if a valid character) or {@code -1} if
     * it cannot be mapped to CC's charset.
     */
    public static int unicodeToTerminal(int chr) {
        // ASCII and latin1 map to themselves
        if (chr == 0 || chr == '\t' || chr == '\n' || chr == '\r' || (chr >= ' ' && chr <= '~') || (chr >= 160 && chr <= 255)) {
            return chr;
        }

        // Teletext block mosaics are *fairly* contiguous.
        if (chr >= 0x1FB00 && chr <= 0x1FB13) return chr + (129 - 0x1fb00);
        if (chr >= 0x1FB14 && chr <= 0x1FB1D) return chr + (150 - 0x1fb14);

        // Everything else is just a manual lookup. For now, we just use a big switch statement, which we spin into a
        // separate function to hopefully avoid inlining it here.
        return unicodeToCraftOsFallback(chr);
    }

    private static int unicodeToCraftOsFallback(int c) {
        return switch (c) {
            case 0x263A -> 1;
            case 0x263B -> 2;
            case 0x2665 -> 3;
            case 0x2666 -> 4;
            case 0x2663 -> 5;
            case 0x2660 -> 6;
            case 0x2022 -> 7;
            case 0x25D8 -> 8;
            case 0x2642 -> 11;
            case 0x2640 -> 12;
            case 0x266A -> 14;
            case 0x266B -> 15;
            case 0x25BA -> 16;
            case 0x25C4 -> 17;
            case 0x2195 -> 18;
            case 0x203C -> 19;
            case 0x25AC -> 22;
            case 0x21A8 -> 23;
            case 0x2191 -> 24;
            case 0x2193 -> 25;
            case 0x2192 -> 26;
            case 0x2190 -> 27;
            case 0x221F -> 28;
            case 0x2194 -> 29;
            case 0x25B2 -> 30;
            case 0x25BC -> 31;
            case 0x1FB99 -> 127;
            case 0x258C -> 149;
            default -> -1;
        };
    }

    /**
     * Check if a character is capable of being input and passed to a {@linkplain ComputerInput#charTyped(byte) "char"
     * event}.
     *
     * @param chr The character to check.
     * @return Whether this character can be typed.
     */
    public static boolean isTypableChar(byte chr) {
        return isTypableChar(chr & 0xFF);
    }

    /**
     * Check if a character is capable of being input and passed to a {@linkplain ComputerInput#charTyped(byte) "char"
     * * event}.
     *
     * @param chr The character to check.
     * @return Whether this character can be typed.
     */
    public static boolean isTypableChar(int chr) {
        return chr >= 0 && chr <= 255 && chr != 0 && chr != '\r' && chr != '\n';
    }

    // Supported characters use three UTF-8 bytes and two screen columns. Keep in sync with cc.internal.cjk.
    public static boolean isCjk(int c) {
        return c == 0x2014 || c == 0x2018 || c == 0x2019 || c == 0x201C || c == 0x201D || c == 0x2026
            || (c >= 0x3000 && c <= 0x303F) || (c >= 0x3400 && c <= 0x4DBF)
            || (c >= 0x4E00 && c <= 0x9FFF) || (c >= 0xF900 && c <= 0xFAFF)
            || (c >= 0xFF01 && c <= 0xFF60) || c == 0xFFE5;
    }

    public static byte[] encodeCjk(int codepoint) {
        return Character.toString(codepoint).getBytes(StandardCharsets.UTF_8);
    }

    /** Encode paths without letting literal Latin-1 characters masquerade as a UTF-8 sequence. */
    public static String toLuaPath(String path) {
        StringBuilder result = null;
        var start = 0;
        for (var i = 0; i < path.length(); i++) {
            var ch = path.charAt(i);
            if (ch <= 255) {
                if (ch < 0xc2 || ch > 0xf4 || i + 1 == path.length()) continue;
                var next = path.charAt(i + 1);
                if (next < 0x80 || next > 0xbf) continue;
            }
            if (result == null) result = new StringBuilder(path.length());
            result.append(path, start, i);
            var cp = path.codePointAt(i);
            result.append(new String(Character.toString(cp).getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1));
            i += Character.charCount(cp) - 1;
            start = i + 1;
        }
        return result == null ? path : result.append(path, start, path.length()).toString();
    }

    /** Decode complete, canonical UTF-8 sequences without replacing arbitrary CraftOS bytes. */
    public static String fromLuaPath(String path) {
        StringBuilder result = null;
        var start = 0;
        for (var i = 0; i + 1 < path.length(); i++) {
            var lead = path.charAt(i);
            if (lead < 0xc2 || lead > 0xf4) continue;
            var end = i + (lead < 0xe0 ? 2 : lead < 0xf0 ? 3 : 4);
            if (end > path.length()) continue;
            var bytes = path.substring(i, end).getBytes(StandardCharsets.ISO_8859_1);
            var decoded = new String(bytes, StandardCharsets.UTF_8);
            if (decoded.codePointCount(0, decoded.length()) != 1 || decoded.charAt(0) == '\ufffd') continue;
            if (result == null) result = new StringBuilder(path.length());
            result.append(path, start, i).append(decoded);
            start = end;
            i = end - 1;
        }
        return result == null ? path : result.append(path, start, path.length()).toString();
    }

    private static boolean isAllowedInLabel(char c) {
        // Limit to ASCII and latin1, excluding '§' (Minecraft's formatting character).
        return (c >= ' ' && c <= '~') || (c >= 161 && c <= 255 && c != 167);
    }

    public static String normaliseLabel(String text) {
        var length = Math.min(32, text.length());
        var builder = new StringBuilder(length);
        for (var i = 0; i < length; i++) {
            var c = text.charAt(i);
            builder.append(isAllowedInLabel(c) ? c : '?');
        }
        return builder.toString();
    }

    /**
     * Convert a Java string to a Lua one (using the terminal charset), suitable for pasting into a computer.
     * <p>
     * This removes special characters and strips to the first line of text.
     *
     * @param clipboard The text from the clipboard.
     * @return The encoded clipboard text.
     */
    public static ByteBuffer getClipboardString(String clipboard) {
        var output = new byte[MAX_PASTE_LENGTH];
        var idx = 0;

        var iterator = clipboard.codePoints().iterator();
        while (iterator.hasNext() && idx < output.length) {
            var codepoint = iterator.next();
            if (isCjk(codepoint)) {
                if (idx + 3 > output.length) break;
                System.arraycopy(encodeCjk(codepoint), 0, output, idx, 3);
                idx += 3;
                continue;
            }
            var chr = unicodeToTerminal(codepoint);
            if (chr < 0) continue; // Strip out unconvertible characters
            if (!isTypableChar(chr)) break; // Stop at untypable ones.
            output[idx++] = (byte) chr;
        }

        return ByteBuffer.wrap(output, 0, idx).asReadOnlyBuffer();
    }
}
