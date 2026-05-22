package com.clouddrive.common.util;

import java.text.Normalizer;

public final class SafeFileNameUtil {

	private SafeFileNameUtil() {
	}

	public static String sanitize(String name) {
		if (name == null) {
			return "";
		}
		String normalized = Normalizer.normalize(name, Normalizer.Form.NFKC);
		return normalized.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
	}
}
