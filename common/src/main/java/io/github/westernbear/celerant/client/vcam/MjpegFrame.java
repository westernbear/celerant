package io.github.westernbear.celerant.client.vcam;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

/**
 * JPEG frame encoding for the HTTP MJPEG virtual camera.
 */
public final class MjpegFrame {
	private MjpegFrame() {
	}

	public static byte[] encodeJpeg(int width, int height, int[] argb) throws IOException {
		if (width <= 0 || height <= 0 || argb == null || argb.length < width * height) {
			throw new IOException("invalid frame dimensions");
		}
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		image.setRGB(0, 0, width, height, argb, 0, width);
		ByteArrayOutputStream out = new ByteArrayOutputStream(64 * 1024);
		ImageIO.write(image, "jpg", out);
		return out.toByteArray();
	}

	public static byte[] multipart(byte[] jpeg, String boundary) throws IOException {
		String header = "--" + boundary + "\r\nContent-Type: image/jpeg\r\nContent-Length: "
			+ jpeg.length + "\r\n\r\n";
		byte[] headerBytes = header.getBytes(StandardCharsets.ISO_8859_1);
		ByteArrayOutputStream out = new ByteArrayOutputStream(headerBytes.length + jpeg.length + 4);
		out.write(headerBytes);
		out.write(jpeg);
		out.write("\r\n".getBytes(StandardCharsets.ISO_8859_1));
		return out.toByteArray();
	}

	public static int[] abgrToArgb(int[] abgr) {
		int[] argb = new int[abgr.length];
		for (int i = 0; i < abgr.length; i++) {
			int value = abgr[i];
			int a = (value >>> 24) & 0xFF;
			int b = (value >>> 16) & 0xFF;
			int g = (value >>> 8) & 0xFF;
			int r = value & 0xFF;
			argb[i] = (a << 24) | (r << 16) | (g << 8) | b;
		}
		return argb;
	}
}
