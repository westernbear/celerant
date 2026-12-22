package io.github.westernbear.celerant.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.NativeImage;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.vcam.MjpegFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Virtual camera output: captures the client framebuffer and serves it as an HTTP MJPEG
 * stream (and single JPEG snapshots) for OBS/Streamlabs or any browser.
 */
public final class VirtualCameraBridge {
	public static final VirtualCameraBridge INSTANCE = new VirtualCameraBridge();
	public static final int DEFAULT_PORT = 8086;
	public static final int DEFAULT_FPS = 10;
	private static final String BOUNDARY = "celerantframe";

	private volatile boolean running;
	private volatile int port = DEFAULT_PORT;
	private volatile int fps = DEFAULT_FPS;
	private volatile byte[] latestJpeg;
	private volatile int frameWidth;
	private volatile int frameHeight;
	private long lastCaptureNs;
	private long framesServed;
	private HttpServer server;

	private VirtualCameraBridge() {
	}

	public synchronized boolean start(int newPort, int newFps) {
		if (newPort < 1024 || newPort > 65535 || newFps < 1 || newFps > 30) {
			return false;
		}
		stop();
		try {
			HttpServer started = HttpServer.create(new InetSocketAddress(newPort), 0);
			started.createContext("/", this::handleRoot);
			started.createContext("/snapshot", this::handleSnapshot);
			started.createContext("/mjpeg", this::handleMjpeg);
			started.setExecutor(null);
			started.start();
			server = started;
			port = newPort;
			fps = newFps;
			running = true;
			lastCaptureNs = 0;
			Celerant.LOGGER.info("Celerant virtual camera listening on http://127.0.0.1:{}/mjpeg", newPort);
			return true;
		} catch (IOException | RuntimeException exception) {
			Celerant.LOGGER.warn("Could not start virtual camera on port {}", newPort, exception);
			return false;
		}
	}

	public synchronized void stop() {
		running = false;
		HttpServer current = server;
		server = null;
		if (current != null) {
			current.stop(0);
		}
		latestJpeg = null;
	}

	public boolean isRunning() {
		return running;
	}

	public int port() {
		return port;
	}

	public int fps() {
		return fps;
	}

	public long framesServed() {
		return framesServed;
	}

	public String status() {
		if (!running) {
			return "Virtual camera: stopped";
		}
		return String.format(java.util.Locale.ROOT,
			"Virtual camera: http://127.0.0.1:%d/mjpeg (%d fps, %dx%d, %d frames)",
			port, fps, frameWidth, frameHeight, framesServed);
	}

	/** Called from the client tick; captures at the configured frame rate. */
	public void tick() {
		if (!running) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		long now = System.nanoTime();
		long intervalNs = 1_000_000_000L / fps;
		if (now - lastCaptureNs < intervalNs) {
			return;
		}
		lastCaptureNs = now;
		Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(), image -> capture(image));
	}

	private void capture(NativeImage image) {
		try (image) {
			int width = image.getWidth();
			int height = image.getHeight();
			int[] abgr = image.getPixelsABGR();
			if (width <= 0 || height <= 0 || abgr == null || abgr.length < width * height) {
				return;
			}
			int[] argb = MjpegFrame.abgrToArgb(abgr);
			CompletableFuture.runAsync(() -> {
				try {
					byte[] jpeg = MjpegFrame.encodeJpeg(width, height, argb);
					latestJpeg = jpeg;
					frameWidth = width;
					frameHeight = height;
					framesServed++;
				} catch (IOException exception) {
					Celerant.LOGGER.debug("Virtual camera frame encode failed", exception);
				}
			});
		}
	}

	private void handleRoot(HttpExchange exchange) throws IOException {
		byte[] body = ("<html><body style=\"background:#000\"><img src=\"/mjpeg\" style=\"width:100%\" alt=\"Celerant virtual camera\"></body></html>")
			.getBytes(StandardCharsets.UTF_8);
		respond(exchange, 200, "text/html; charset=utf-8", body);
	}

	private void handleSnapshot(HttpExchange exchange) throws IOException {
		byte[] jpeg = latestJpeg;
		if (jpeg == null) {
			respond(exchange, 503, "text/plain; charset=utf-8", "no frame yet".getBytes(StandardCharsets.UTF_8));
			return;
		}
		respond(exchange, 200, "image/jpeg", jpeg);
	}

	private void handleMjpeg(HttpExchange exchange) throws IOException {
		if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
			respond(exchange, 405, "text/plain; charset=utf-8",
				"method not allowed".getBytes(StandardCharsets.UTF_8));
			return;
		}
		exchange.getResponseHeaders().set("Content-Type", "multipart/x-mixed-replace;boundary=" + BOUNDARY);
		exchange.sendResponseHeaders(200, 0);
		try (OutputStream out = exchange.getResponseBody()) {
			while (running) {
				byte[] jpeg = latestJpeg;
				if (jpeg == null) {
					Thread.sleep(100L);
					continue;
				}
				byte[] part = MjpegFrame.multipart(jpeg, BOUNDARY);
				out.write(part);
				out.flush();
				Thread.sleep(1000L / fps);
			}
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		} catch (UncheckedIOException | IOException ignored) {
			// Client disconnected; the stream ends with the connection.
		} finally {
			exchange.close();
		}
	}

	private static void respond(HttpExchange exchange, int status, String contentType, byte[] body)
		throws IOException {
		exchange.getResponseHeaders().set("Content-Type", contentType);
		exchange.sendResponseHeaders(status, body.length);
		try (OutputStream out = exchange.getResponseBody()) {
			out.write(body);
		}
	}
}
