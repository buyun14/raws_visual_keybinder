package com.gmail.rawlxxxviii.visual_keybinder.util;

import net.neoforged.fml.jarcontents.JarContents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;

import static org.junit.jupiter.api.Assertions.*;

class ModResourcesTest {
    @TempDir Path dir;

    @Test
    void readsBundledResourceFromJarWithNonAsciiPath() throws IOException {
        Path nested = Files.createDirectories(dir.resolve("MC存档相关").resolve("测试目录"));
        Path jarPath = nested.resolve("visual_keybinder-测试.jar");
        String content = "key.keyboard.a;0;0;\n";
        try (var out = new JarOutputStream(Files.newOutputStream(jarPath))) {
            out.putNextEntry(new ZipEntry("defaults/1.Test.layout.txt"));
            out.write(content.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }

        try (var contents = JarContents.ofPath(jarPath)) {
            assertEquals(content,
                    new String(ModResources.read(contents, "defaults/1.Test.layout.txt"), StandardCharsets.UTF_8));
            assertThrows(IOException.class, () -> ModResources.read(contents, "defaults/missing.txt"));
        }
    }
}
