package com.gmail.rawlxxxviii.visual_keybinder.util;

import com.gmail.rawlxxxviii.visual_keybinder.VisualKeybinderMod;
import net.neoforged.fml.ModList;
import net.neoforged.fml.jarcontents.JarContents;

import java.io.IOException;

/**
 * Reads resources bundled in this mod's jar without going through the module class loader.
 *
 * <p>NeoForge 26.3 builds a {@code jar:} URI for class-loader resource lookups without escaping
 * the jar path. On Windows a path containing non-ASCII characters (for example a Chinese game
 * directory) then makes {@code Class.getResourceAsStream} throw an
 * {@code IllegalArgumentException}. Reading through the mod file's {@link JarContents} uses
 * {@link java.util.jar.JarFile} directly and works with any path.</p>
 */
public final class ModResources {
    private ModResources() {}

    public static byte[] readBundled(String path) throws IOException {
        var modList = ModList.get();
        var modFile = modList == null ? null : modList.getModFileById(VisualKeybinderMod.MODID);
        if (modFile == null) throw new IOException("Mod file is not available: " + VisualKeybinderMod.MODID);
        return read(modFile.getFile().getContents(), path);
    }

    static byte[] read(JarContents contents, String path) throws IOException {
        if (!contents.containsFile(path)) throw new IOException("Missing bundled resource " + path);
        byte[] bytes = contents.readFile(path);
        if (bytes == null) throw new IOException("Missing bundled resource " + path);
        return bytes;
    }
}
