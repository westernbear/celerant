package io.github.westernbear.celerant.client.vmc;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal OSC 1.0 decoder/encoder for VMC Protocol and local Celerant commands.
 */
public final class OscCodec {
	private static final int MAX_DEPTH = 8;
	private static final int MAX_MESSAGES = 512;

	private OscCodec() {
	}

	public static List<OscMessage> decode(byte[] data) {
		List<OscMessage> out = new ArrayList<>();
		if (data != null && data.length >= 4) {
			try {
				decodePacket(ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN), out, 0);
			} catch (RuntimeException ignored) {
				// Malformed UDP packets are dropped; the receiver stays alive.
			}
		}
		return out;
	}

	private static void decodePacket(ByteBuffer buffer, List<OscMessage> out, int depth) {
		if (depth > MAX_DEPTH || !buffer.hasRemaining() || out.size() >= MAX_MESSAGES) {
			return;
		}
		String address = readString(buffer);
		if (address == null || address.isEmpty()) {
			return;
		}
		if ("#bundle".equals(address)) {
			if (buffer.remaining() < 8) {
				return;
			}
			buffer.getLong(); // timetag
			while (buffer.remaining() >= 4 && out.size() < MAX_MESSAGES) {
				int size = buffer.getInt();
				if (size <= 0 || size > buffer.remaining()) {
					return;
				}
				int end = buffer.position() + size;
				ByteBuffer element = buffer.slice(buffer.position(), size).order(ByteOrder.BIG_ENDIAN);
				decodePacket(element, out, depth + 1);
				buffer.position(end);
			}
			return;
		}
		if (!address.startsWith("/")) {
			return;
		}
		String typeTags = "";
		if (buffer.hasRemaining()) {
			int saved = buffer.position();
			String maybeTags = readString(buffer);
			if (maybeTags != null && maybeTags.startsWith(",")) {
				typeTags = maybeTags.substring(1);
			} else {
				buffer.position(saved);
			}
		}
		List<Object> args = new ArrayList<>();
		for (int i = 0; i < typeTags.length(); i++) {
			char tag = typeTags.charAt(i);
			switch (tag) {
				case 's' -> {
					String value = readString(buffer);
					if (value == null) {
						return;
					}
					args.add(value);
				}
				case 'f' -> {
					if (buffer.remaining() < 4) {
						return;
					}
					args.add(buffer.getFloat());
				}
				case 'i' -> {
					if (buffer.remaining() < 4) {
						return;
					}
					args.add(buffer.getInt());
				}
				case 'h' -> {
					if (buffer.remaining() < 8) {
						return;
					}
					args.add(buffer.getLong());
				}
				case 'd' -> {
					if (buffer.remaining() < 8) {
						return;
					}
					args.add(buffer.getDouble());
				}
				case 'b' -> {
					if (buffer.remaining() < 4) {
						return;
					}
					int length = buffer.getInt();
					if (length < 0 || length > buffer.remaining()) {
						return;
					}
					byte[] blob = new byte[length];
					buffer.get(blob);
					skipPadding(buffer, length);
					args.add(blob);
				}
				case 'T' -> args.add(Boolean.TRUE);
				case 'F' -> args.add(Boolean.FALSE);
				case 'N', 'I' -> args.add(null);
				default -> {
					return;
				}
			}
		}
		out.add(new OscMessage(address, List.copyOf(args)));
	}

	public static byte[] encode(OscMessage message) {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		writeString(out, message.address() == null ? "" : message.address());
		StringBuilder tags = new StringBuilder(",");
		List<Object> args = message.args() == null ? List.of() : message.args();
		for (Object arg : args) {
			if (arg instanceof String) {
				tags.append('s');
			} else if (arg instanceof Float) {
				tags.append('f');
			} else if (arg instanceof Double) {
				tags.append('d');
			} else if (arg instanceof Integer) {
				tags.append('i');
			} else if (arg instanceof Long) {
				tags.append('h');
			} else if (arg instanceof byte[]) {
				tags.append('b');
			} else if (arg instanceof Boolean bool) {
				tags.append(bool ? 'T' : 'F');
			} else {
				tags.append('N');
			}
		}
		writeString(out, tags.toString());
		for (Object arg : args) {
			if (arg instanceof String text) {
				writeString(out, text);
			} else if (arg instanceof Float number) {
				writeInt(out, Float.floatToIntBits(number));
			} else if (arg instanceof Double number) {
				writeLong(out, Double.doubleToLongBits(number));
			} else if (arg instanceof Integer number) {
				writeInt(out, number);
			} else if (arg instanceof Long number) {
				writeLong(out, number);
			} else if (arg instanceof byte[] blob) {
				writeInt(out, blob.length);
				out.writeBytes(blob);
				writePadding(out, blob.length);
			}
		}
		return out.toByteArray();
	}

	private static String readString(ByteBuffer buffer) {
		int start = buffer.position();
		int end = start;
		while (end < buffer.limit() && buffer.get(end) != 0) {
			end++;
		}
		if (end >= buffer.limit()) {
			return null;
		}
		String value = new String(buffer.array(), buffer.arrayOffset() + start, end - start, StandardCharsets.UTF_8);
		int consumed = end - start + 1;
		int padded = (consumed + 3) & ~3;
		if (start + padded > buffer.limit()) {
			return null;
		}
		buffer.position(start + padded);
		return value;
	}

	private static void skipPadding(ByteBuffer buffer, int length) {
		int padding = (4 - (length & 3)) & 3;
		if (buffer.remaining() < padding) {
			return;
		}
		buffer.position(buffer.position() + padding);
	}

	private static void writeString(ByteArrayOutputStream out, String value) {
		byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
		out.writeBytes(bytes);
		out.write(0);
		writePadding(out, bytes.length + 1);
	}

	private static void writePadding(ByteArrayOutputStream out, int length) {
		int padding = (4 - (length & 3)) & 3;
		for (int i = 0; i < padding; i++) {
			out.write(0);
		}
	}

	private static void writeInt(ByteArrayOutputStream out, int value) {
		out.write((value >>> 24) & 0xFF);
		out.write((value >>> 16) & 0xFF);
		out.write((value >>> 8) & 0xFF);
		out.write(value & 0xFF);
	}

	private static void writeLong(ByteArrayOutputStream out, long value) {
		for (int shift = 56; shift >= 0; shift -= 8) {
			out.write((int) ((value >>> shift) & 0xFF));
		}
	}
}
