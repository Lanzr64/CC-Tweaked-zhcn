-- SPDX-FileCopyrightText: 2019 The CC: Tweaked Developers
--
-- SPDX-License-Identifier: MPL-2.0

describe("The term library", function()
    it("advances two columns per Chinese character on the native terminal", function()
        local t = term.native()
        local x, y = t.getCursorPos()
        t.setCursorPos(1, 1)
        t.write("A中文B")
        local after_write = t.getCursorPos()
        t.blit("中文", "0123", "ffff")
        local after_blit = t.getCursorPos()
        t.blit("中A", "0123", "ffff")
        local after_bytes = t.getCursorPos()
        t.setCursorPos(x, y)
        expect(after_write):eq(7)
        expect(after_blit):eq(11)
        expect(after_bytes):eq(14)
    end)

    describe("term.redirect", function()
        it("validates arguments", function()
            expect.error(term.redirect, nil):eq("bad argument #1 (table expected, got nil)")
        end)

        it("prevents redirecting to term", function()
            expect.error(term.redirect, term)
                  :eq("term is not a recommended redirect target, try term.current() instead")
        end)
    end)
end)
