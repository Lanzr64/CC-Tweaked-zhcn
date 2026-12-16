-- SPDX-FileCopyrightText: 2019 The CC: Tweaked Developers
--
-- SPDX-License-Identifier: MPL-2.0

local with_window = require "test_helpers".with_window

describe("The Lua base library", function()
    describe("sleep", function()
        it("validates arguments", function()
            sleep(0)
            sleep(nil)

            expect.error(sleep, false):eq("bad argument #1 (number expected, got boolean)")
        end)
    end)

    describe("write", function()
        it("validates arguments", function()
            write("")
            expect.error(write, nil):eq("bad argument #1 (string or number expected, got nil)")
        end)

        it("writes numbers", function()
            local w = with_window(5, 5, function() write(123) end)
            expect(w.getLine(1)):eq("123  ")
        end)

        it("writes strings", function()
            local w = with_window(5, 5, function() write("abc") end)
            expect(w.getLine(1)):eq("abc  ")
        end)

        it("wraps before a Chinese character instead of splitting it", function()
            local w = with_window(5, 5, function() write("abcd中文") end)
            expect(w.getLine(1)):eq("abcd ")
            expect(w.getLine(2)):eq("中文 ")
        end)
    end)

    describe("read", function()
        it("keeps the scroll offset on a character boundary after backspace", function()
            with_window(4, 3, function()
                local input = coroutine.wrap(function() return read() end)
                input()
                input("paste", "中AB")
                input("key", keys.backspace)
                expect(term.current().getLine(1)):eq("中A ")
                expect(term.getCursorPos()):eq(4)
                input("mouse_click", 1, 3, 1)
                input("char", "B")
                expect(input("key", keys.enter)):eq("中BA")
            end)
        end)

        it("scrolls by the mask width when deleting a narrow character", function()
            with_window(6, 3, function()
                local input = coroutine.wrap(function() return read("密") end)
                input()
                input("paste", "ABC")
                input("key", keys.backspace)
                expect(term.current().getLine(1)):eq("密密  ")
                expect(term.getCursorPos()):eq(5)
                expect(input("key", keys.enter)):eq("AB")
            end)
        end)

        it("edits Chinese punctuation as whole characters", function()
            with_window(20, 3, function()
                local input = coroutine.wrap(function() return read() end)
                input()
                input("paste", "“中”‘’…—￥")
                expect(term.getCursorPos()):eq(17)
                for i = 1, 6 do input("key", keys.backspace) end
                input("key", keys.home)
                input("key", keys.delete)
                expect(input("key", keys.enter)):eq("中")
            end)
        end)

        it("uses one complete mask per input character", function()
            with_window(8, 3, function()
                local input = coroutine.wrap(function() return read("密") end)
                input()
                input("paste", "A中B")
                expect(term.current().getLine(1)):eq("密密密  ")
                input("mouse_click", 1, 3, 1)
                input("key", keys.delete)
                expect(input("key", keys.enter)):eq("AB")
            end)
        end)

        it("moves and deletes whole Chinese characters", function()
            with_window(10, 5, function()
                local input = coroutine.wrap(function() return read() end)
                input()
                input("char", "中")
                input("paste", "文A")
                input("key", keys.left)
                input("key", keys.backspace)
                input("char", "国")
                input("key", keys.left)
                input("key", keys.delete)
                expect(input("key", keys.enter)):eq("中A")
            end)
        end)
    end)

    describe("loadfile", function()
        local function make_file()
            local tmp = fs.open("test-files/out.lua", "w")
            tmp.write("return _ENV")
            tmp.close()
        end

        it("validates arguments", function()
            loadfile("")
            loadfile("", "")
            loadfile("", "", {})

            expect.error(loadfile, nil):eq("bad argument #1 (string expected, got nil)")
            expect.error(loadfile, "", false):eq("bad argument #2 (string expected, got boolean)")
            expect.error(loadfile, "", "", false):eq("bad argument #3 (table expected, got boolean)")
        end)

        it("prefixes the filename with @", function()
            local info = debug.getinfo(loadfile("/rom/startup.lua"), "S")
            expect(info):matches { short_src = "/rom/startup.lua", source = "@/rom/startup.lua" }
        end)

        it("loads a file with the global environment", function()
            make_file()
            expect(loadfile("test-files/out.lua")()):eq(_G)
        end)

        it("loads a file with a specific environment", function()
            make_file()
            local env = {}
            expect(loadfile("test-files/out.lua", nil, env)()):eq(env)
        end)

        it("supports the old-style argument form", function()
            make_file()
            local env = {}
            expect(loadfile("test-files/out.lua", env)()):eq(env)
        end)
    end)

    describe("dofile", function()
        it("validates arguments", function()
            expect.error(dofile, ""):eq("File not found")
            expect.error(dofile, nil):eq("bad argument #1 (string expected, got nil)")
        end)
    end)

    describe("load", function()
        local function generator(parts)
            return coroutine.wrap(function()
                for i = 1, #parts do
                    coroutine.yield(parts[i])
                end
            end)
        end

        it("does not prefix the chunk name with '='", function()
            local info = debug.getinfo(load("return 1", "name"), "S")
            expect(info):matches { short_src = "[string \"name\"]", source = "name" }

            info = debug.getinfo(load(generator { "return 1" }, "name"), "S")
            expect(info):matches { short_src = "[string \"name\"]", source = "name" }
        end)
    end)
end)
