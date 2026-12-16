// Copyright Daniel Ratcliffe, 2011-2022. Do not distribute without permission.
//
// SPDX-License-Identifier: LicenseRef-CCPL

package dan200.computercraft.core.terminal;

import dan200.computercraft.core.util.StringUtil;

import java.nio.ByteBuffer;

public class TextBuffer {
    private final char[] text;

    public TextBuffer(char c, int length) {
        text = new char[length];
        fill(c);
    }

    public TextBuffer(String text) {
        this.text = text.toCharArray();
    }

    public int length() {
        return text.length;
    }

    // A wide glyph is stored as its BMP character followed by a reserved continuation cell.
    public static final char CONTINUATION = '\uffff';

    public int cjkAt(int x) {
        return x >= 0 && x < text.length - 1 && text[x + 1] == CONTINUATION && StringUtil.isCjk(text[x]) ? text[x] : -1;
    }

    /** Decode only supported UTF-8 sequences, retaining all other CraftOS bytes verbatim. */
    public static String decode(String bytes) {
        StringBuilder cells = null;
        var start = 0;
        for (var i = 0; i + 2 < bytes.length(); i++) {
            int a = bytes.charAt(i);
            if (a < 0xE3 || a > 0xEF) continue;
            int b = bytes.charAt(i + 1), c = bytes.charAt(i + 2);
            if (b < 0x80 || b > 0xBF || c < 0x80 || c > 0xBF) continue;
            var cp = ((a & 15) << 12) | ((b & 63) << 6) | (c & 63);
            if (!StringUtil.isCjk(cp)) continue;

            if (cells == null) cells = new StringBuilder(bytes.length());
            cells.append(bytes, start, i).append((char) cp).append(CONTINUATION);
            i += 2;
            start = i + 1;
        }
        return cells == null ? bytes : cells.append(bytes, start, bytes.length()).toString();
    }

    /** Clear the other half when overwriting or clipping a wide glyph. */
    void repairBoundary(int x) {
        if (x > 0 && x <= text.length && StringUtil.isCjk(text[x - 1])) text[x - 1] = ' ';
        if (x >= 0 && x < text.length && text[x] == CONTINUATION) text[x] = ' ';
    }

    public void write(String text) {
        write(text, 0);
    }

    public void write(String text, int start) {
        var pos = start;
        start = Math.max(start, 0);
        var end = Math.min(start + text.length(), pos + text.length());
        end = Math.min(end, this.text.length);
        for (var i = start; i < end; i++) {
            this.text[i] = text.charAt(i - pos);
        }
    }

    public void write(ByteBuffer text, int start) {
        var pos = start;
        var bufferPos = text.position();

        start = Math.max(start, 0);
        var length = text.remaining();
        var end = Math.min(start + length, pos + length);
        end = Math.min(end, this.text.length);
        for (var i = start; i < end; i++) {
            this.text[i] = (char) (text.get(bufferPos + i - pos) & 0xFF);
        }
    }

    public void write(TextBuffer text) {
        var end = Math.min(text.length(), this.text.length);
        for (var i = 0; i < end; i++) {
            this.text[i] = text.charAt(i);
        }
    }

    public void fill(char c) {
        fill(c, 0, text.length);
    }

    public void fill(char c, int start, int end) {
        start = Math.max(start, 0);
        end = Math.min(end, text.length);
        for (var i = start; i < end; i++) {
            text[i] = c;
        }
    }

    public char charAt(int i) {
        return text[i];
    }

    public void setChar(int i, char c) {
        if (i >= 0 && i < text.length) {
            text[i] = c;
        }
    }

    @Override
    public String toString() {
        return new String(text);
    }
}
