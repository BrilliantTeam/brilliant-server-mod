package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UpdateHelperTest {
	@Test
	void replacesJarAndRemovesBackup(@TempDir Path dir) throws Exception {
		Path oldJar = Files.writeString(dir.resolve("mod-1.jar"), "old");
		Path newJar = Files.writeString(dir.resolve("staged.jar"), "new");
		Path target = dir.resolve("mod-2.jar");
		assertTrue(UpdateHelper.install(oldJar, newJar, target));
		assertEquals("new", Files.readString(target));
		assertFalse(Files.exists(oldJar));
		assertFalse(Files.exists(dir.resolve("mod-1.jar.bak")));
	}

	@Test
	void restoresOldJarWhenCopyFails(@TempDir Path dir) throws Exception {
		Path oldJar = Files.writeString(dir.resolve("mod-1.jar"), "old");
		Path target = dir.resolve("mod-2.jar");
		assertThrows(IOException.class, () -> UpdateHelper.install(oldJar, dir.resolve("missing.jar"), target));
		assertEquals("old", Files.readString(oldJar));
		assertFalse(Files.exists(target));
		assertFalse(Files.exists(dir.resolve("mod-1.jar.bak")));
	}
}
