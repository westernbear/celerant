package io.github.westernbear.celerant.client.vcam;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class MjpegFrameTest {

	@Test
	void encodesJpegAndMultipartFrame() throws Exception {
		int[] argb = new int[16 * 16];
		java.util.Arrays.fill(argb, 0xFF3366CC);
		byte[] jpeg = MjpegFrame.encodeJpeg(16, 16, argb);
		assertTrue(jpeg.length > 2);
		assertEqualsByte(jpeg[0], 0xFF);
		assertEqualsByte(jpeg[1], 0xD8);
		byte[] part = MjpegFrame.multipart(jpeg, "frame");
		String header = new String(part, 0, Math.min(part.length, 100), StandardCharsets.ISO_8859_1);
		assertTrue(header.startsWith("--frame\r\nContent-Type: image/jpeg\r\n"));
		assertTrue(header.contains("Content-Length: " + jpeg.length));
	}

	@Test
	void convertsAbgrToArgb() {
		int abgr = (0xFF << 24) | (0x33 << 16) | (0x22 << 8) | 0x11;
		int[] argb = MjpegFrame.abgrToArgb(new int[] {abgr});
		assertArrayEquals(new int[] {(0xFF << 24) | (0x11 << 16) | (0x22 << 8) | 0x33}, argb);
	}

	private static void assertEqualsByte(byte actual, int expected) {
		org.junit.jupiter.api.Assertions.assertEquals((byte) expected, actual);
	}
}
