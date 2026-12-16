-- SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
--
-- SPDX-License-Identifier: MPL-2.0

-- Positions are byte offsets (zero before the first character), as used by read().
-- Only group the three-byte sequences recognised by StringUtil.isCjk.
local function is_cjk(s, pos)
    if pos < 0 then return false end
    local a, b, c = s:byte(pos + 1, pos + 3)
    if not c or a < 0xe2 or a > 0xef or b < 0x80 or b > 0xbf or c < 0x80 or c > 0xbf then return false end
    local cp = (a - 0xe0) * 4096 + (b - 0x80) * 64 + c - 0x80
    return cp == 0x2014 or cp == 0x2018 or cp == 0x2019 or cp == 0x201c or cp == 0x201d or cp == 0x2026
        or (cp >= 0x3000 and cp <= 0x303f) or (cp >= 0x3400 and cp <= 0x4dbf)
        or (cp >= 0x4e00 and cp <= 0x9fff) or (cp >= 0xf900 and cp <= 0xfaff)
        or (cp >= 0xff01 and cp <= 0xff60) or cp == 0xffe5
end

local function floor(s, pos)
    if is_cjk(s, pos - 1) then return pos - 1 end
    if is_cjk(s, pos - 2) then return pos - 2 end
    return pos
end

local function next_pos(s, pos)
    return pos + (is_cjk(s, pos) and 3 or 1)
end

-- Lua string positions are byte offsets. Screen positions count two columns per Chinese character.
local function width(s, limit)
    limit = limit or #s
    local columns, pos = limit, 0
    while pos < limit do
        local first = s:find("[\226-\239]", pos + 1)
        if not first or first + 2 > limit then break end
        pos = first
        if is_cjk(s, first - 1) then
            columns, pos = columns - 1, first + 2
        end
    end
    return columns
end

-- Map a column boundary to a byte offset. Round down unless clipping the left edge.
local function offset(s, columns, round_up)
    if columns <= 0 then return 0 end
    local pos = 0
    while pos < columns do
        local first = s:find("[\226-\239]", pos + 1)
        if not first or first > columns then break end
        pos = first
        if is_cjk(s, first - 1) then
            if columns == first then return round_up and first + 2 or first - 1 end
            columns, pos = columns + 1, first + 2
        end
    end
    return math.min(#s, columns)
end

-- Windows store UTF-8 text and one colour per column. A clipped half is a blank cell.
local function slice(s, first, last)
    if last < first then return "" end
    local a, b = offset(s, first - 1, true), offset(s, last)
    local left = width(s, a) >= first and " " or ""
    local right = b < #s and width(s, b) < last and " " or ""
    return left .. s:sub(a + 1, b) .. right
end

local function colours(s, bytes)
    local out, start, pos = {}, 1, 0
    while pos < #s do
        if is_cjk(s, pos) then
            out[#out + 1] = bytes:sub(start, pos + 2)
            start, pos = pos + 4, pos + 3
        else
            pos = pos + 1
        end
    end
    out[#out + 1] = bytes:sub(start)
    return table.concat(out)
end

return { floor = floor, next = next_pos, width = width, offset = offset, slice = slice, colours = colours }
