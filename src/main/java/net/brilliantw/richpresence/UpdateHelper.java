package net.brilliantw.richpresence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class UpdateHelper {
	private static final int ATTEMPTS = 120;
	private static final long RETRY_MS = 500;

	private UpdateHelper() {}

	public static void main(String[] args) throws Exception {
		long pid = Long.parseLong(args[0]);
		Path oldJar = Path.of(args[1]);
		Path newJar = Path.of(args[2]);
		Path target = Path.of(args[3]);
		ProcessHandle.of(pid).ifPresent(game -> game.onExit().join());
		System.out.println("game exited, replacing " + oldJar + " with " + target);
		if (!install(oldJar, newJar, target)) {
			System.out.println("old jar is still locked, update skipped");
			System.exit(1);
		}
		System.out.println("update installed");
	}

	static boolean install(Path oldJar, Path newJar, Path target) throws IOException, InterruptedException {
		Path backup = oldJar.resolveSibling(oldJar.getFileName() + ".bak");
		for (int i = 0; i < ATTEMPTS && Files.exists(oldJar); i++) {
			try {
				Files.move(oldJar, backup, StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException e) {
				Thread.sleep(RETRY_MS);
			}
		}
		if (Files.exists(oldJar)) {
			return false;
		}
		Path part = target.resolveSibling(target.getFileName() + ".part");
		try {
			Files.copy(newJar, part, StandardCopyOption.REPLACE_EXISTING);
			Files.move(part, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			Files.deleteIfExists(part);
			Files.move(backup, oldJar, StandardCopyOption.REPLACE_EXISTING);
			throw e;
		}
		Files.deleteIfExists(backup);
		return true;
	}
}
