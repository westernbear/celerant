package io.github.westernbear.celerant.client.vmc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.util.List;

import org.junit.jupiter.api.Test;

class OscCodecTest {

	@Test
	void roundTripsMessageArguments() {
		byte[] encoded = OscCodec.encode(new OscMessage("/VMC/Ext/Blend/Val",
			List.of("Joy", 0.75F, 3, true, "text")));
		List<OscMessage> decoded = OscCodec.decode(encoded);
		assertEquals(1, decoded.size());
		OscMessage message = decoded.get(0);
		assertEquals("/VMC/Ext/Blend/Val", message.address());
		assertEquals("Joy", message.stringArg(0, ""));
		assertEquals(0.75F, message.floatArg(1, 0.0F), 1.0E-6F);
		assertEquals(3, message.args().get(2));
		assertEquals(Boolean.TRUE, message.args().get(3));
		assertEquals("text", message.args().get(4));
	}

	@Test
	void decodesBundleAndIgnoresMalformedPackets() {
		byte[] first = OscCodec.encode(new OscMessage("/celerant/emote", List.of("wave")));
		byte[] second = OscCodec.encode(new OscMessage("/VMC/Ext/Bone/Pos",
			List.of("Hips", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F)));
		ByteArrayOutputStream bundle = new ByteArrayOutputStream();
		bundle.writeBytes("#bundle".getBytes(java.nio.charset.StandardCharsets.UTF_8));
		bundle.write(0);
		bundle.writeBytes(new byte[] {0, 0, 0, 0, 0, 0, 0, 1}); // timetag
		writeElement(bundle, first);
		writeElement(bundle, second);
		List<OscMessage> decoded = OscCodec.decode(bundle.toByteArray());
		assertEquals(2, decoded.size());
		assertEquals("/celerant/emote", decoded.get(0).address());
		assertEquals("/VMC/Ext/Bone/Pos", decoded.get(1).address());
		assertTrue(OscCodec.decode(new byte[] {1, 2, 3}).isEmpty());
		assertTrue(OscCodec.decode(null).isEmpty());
	}

	@Test
	void vmcStateCalibratesRestAndComputesDeltas() {
		VmcState state = new VmcState();
		assertTrue(state.bone("Hips", 0, 0, 0, 0, 0, 0, 1));
		assertTrue(state.deltas().containsKey("hips"));
		assertEquals(0.0F, state.deltas().get("hips")[0], 1.0E-6F);
		assertEquals(1.0F, state.deltas().get("hips")[3], 1.0E-6F);

		// Rotate 90 degrees around Z relative to the calibrated rest.
		float half = (float) Math.sin(Math.PI / 4.0);
		assertTrue(state.bone("LeftUpperArm", 0, 0, 0, 0, 0, half, half));
		state.calibrate();
		assertTrue(state.bone("Hips", 0, 0, 0, 0, 0, half, half));
		float[] delta = state.deltas().get("hips");
		assertEquals(half, delta[2], 1.0E-5F);
		assertEquals(half, delta[3], 1.0E-5F);
		assertEquals("leftUpperArm", VmcState.canonicalBone("LeftUpperArm"));
		assertEquals(null, VmcState.canonicalBone("NotABone"));

		assertTrue(state.blend("Joy", 0.5F));
		assertEquals(0.5F, state.expressions().get("Joy"), 1.0E-6F);
		assertTrue(state.blend("Joy", 0.0F));
		assertTrue(state.expressions().isEmpty());
	}

	private static void writeElement(ByteArrayOutputStream out, byte[] data) {
		int length = data.length;
		out.write((length >>> 24) & 0xFF);
		out.write((length >>> 16) & 0xFF);
		out.write((length >>> 8) & 0xFF);
		out.write(length & 0xFF);
		out.writeBytes(data);
	}
}
