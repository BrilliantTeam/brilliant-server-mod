package net.brilliantw.richpresence;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModUpdateTest {
	@Test
	void installsOnlyNewerBuildForThisMinecraftVersion() {
		assertTrue(ModUpdate.signedTarget("brilliant-server-mod-1.1.30+26.3.jar", 30, 28, "26.3"));
		assertFalse(ModUpdate.signedTarget("brilliant-server-mod-1.1.20+26.3.jar", 30, 28, "26.3"));
		assertFalse(ModUpdate.signedTarget("brilliant-server-mod-1.1.20+26.3.jar", 20, 28, "26.3"));
		assertFalse(ModUpdate.signedTarget("brilliant-server-mod-1.1.30+26.2.jar", 30, 28, "26.3"));
		assertFalse(ModUpdate.signedTarget("brilliant-server-mod-1.1.30+26.3.jar", 30, 30, "26.3"));
		assertFalse(ModUpdate.signedTarget("../brilliant-server-mod-1.1.30+26.3.jar", 30, 28, "26.3"));
		assertFalse(ModUpdate.signedTarget(null, 30, 28, "26.3"));
	}
}
