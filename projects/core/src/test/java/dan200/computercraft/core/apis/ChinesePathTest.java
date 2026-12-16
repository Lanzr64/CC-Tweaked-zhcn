// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.core.apis;

import dan200.computercraft.core.apis.handles.ArrayByteChannel;
import dan200.computercraft.core.apis.handles.WriteHandle;
import dan200.computercraft.core.apis.transfer.TransferredFile;
import dan200.computercraft.core.filesystem.FileSystem;
import dan200.computercraft.core.filesystem.WritableFileMount;
import dan200.computercraft.core.util.StringUtil;
import dan200.computercraft.test.core.apis.BasicApiEnvironment;
import dan200.computercraft.test.core.computer.BasicEnvironment;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChinesePathTest {
    @Test
    void transferAndList(@TempDir Path root) throws Exception {
        var mount = new WritableFileMount(root.toFile(), 100000);
        var fileSystem = new FileSystem("hdd", mount);
        var fs = new FSAPI(new BasicApiEnvironment(new BasicEnvironment(mount)) {
            @Override
            public FileSystem getFileSystem() {
                return fileSystem;
            }

            @Override
            public void queueEvent(String event, @Nullable Object... args) {
            }
        });
        fs.startup();

        var name = "文件名.txt";
        var transfer = new TransferredFile(name, new ArrayByteChannel(new byte[0]));
        var luaName = transfer.getName();
        assertArrayEquals(name.getBytes(StandardCharsets.UTF_8), luaName.getBytes(StandardCharsets.ISO_8859_1));
        var handle = assertInstanceOf(WriteHandle.class, fs.open(luaName, "wb")[0]);
        handle.close();
        assertTrue(Files.exists(root.resolve(name)));
        assertFalse(Files.exists(root.resolve(".txt")));
        assertEquals(List.of(luaName), fs.list(""));
        assertTrue(fs.exists(luaName));

        var dir = StringUtil.toLuaPath("目录");
        fs.makeDir(dir);
        fs.move(luaName, dir + "/" + luaName);
        assertTrue(Files.exists(root.resolve("目录/文件名.txt")));
        assertEquals(List.of(luaName), fs.list(dir));
        fs.copy(dir + "/" + luaName, luaName);
        assertTrue(fs.exists(luaName));
        fs.delete(luaName);

        Files.writeString(root.resolve(luaName), "old");
        assertFalse(fs.exists(luaName));
        assertNull(fs.open(luaName, "rb")[0]);
        assertFalse(fs.list("").contains(luaName));

        assertInstanceOf(WriteHandle.class, fs.open(luaName, "wb")[0]).close();
        assertTrue(Files.exists(root.resolve(name)));
        assertEquals(1, fs.list("").stream().filter(luaName::equals).count());
        assertEquals("old", Files.readString(root.resolve(luaName)));
        fs.delete(luaName);
        assertFalse(fs.exists(luaName));
        assertEquals("old", Files.readString(root.resolve(luaName)));
    }
}
