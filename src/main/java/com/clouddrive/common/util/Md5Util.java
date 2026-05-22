package com.clouddrive.common.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class Md5Util {

	private Md5Util() {
	}

	public static String md5(Path path) {
		try (InputStream inputStream = Files.newInputStream(path)) {
			return md5(inputStream);
		} catch (IOException e) {
			throw new IllegalStateException("Failed to calculate MD5", e);
		}
	}

	public static String md5(InputStream inputStream) {
		try {
			MessageDigest digest = MessageDigest.getInstance("MD5");
			try (DigestInputStream dis = new DigestInputStream(inputStream, digest)) {
				byte[] buffer = new byte[8192];
				while (dis.read(buffer) != -1) {
					// read stream to update digest
				}
			}
			return toHex(digest.digest());
		} catch (IOException | NoSuchAlgorithmException e) {
			throw new IllegalStateException("Failed to calculate MD5", e);
		}
	}

	private static String toHex(byte[] bytes) {
		StringBuilder sb = new StringBuilder(bytes.length * 2);
		for (byte b : bytes) {
			sb.append(String.format("%02x", b));
		}
		return sb.toString();
	}
}
