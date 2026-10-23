package com.haugen.redux.client;

import com.google.common.hash.Hashing;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;

/** Pixel textures generated in the same style and resolution as the vanilla assets. */
final class ReduxGrapevineAssets {
	static void generate(FabricDataOutput output, CachedOutput cache) throws IOException {
		var lavender = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		var random = new Random(4751);
		int[] greens = {0x637647, 0x798552, 0x88945C, 0x55663C};
		// A broad woody base, narrow leaves, and several upright purple flower spikes.
		for (int y = 10; y < 16; y++) {
			for (int x = 1; x < 15; x++) {
				if (Math.abs(x - 7.5) + (15 - y) * 0.5 < 7 && random.nextInt(5) != 0) {
					lavender.setRGB(x, y, 0xFF000000 | greens[random.nextInt(greens.length)]);
				}
			}
		}
		int[] stalks = {2, 4, 6, 9, 11, 13};
		int[] tops = {5, 2, 0, 1, 3, 6};
		int[] flowers = {0x8761AD, 0xA180C5, 0xB59AD8, 0x704A94};
		for (int i = 0; i < stalks.length; i++) {
			int x = stalks[i], top = tops[i];
			for (int y = top + 2; y < 15; y++) lavender.setRGB(x, y, 0xFF637647);
			for (int y = top; y < top + 5; y++) {
				lavender.setRGB(x, y, 0xFF000000 | flowers[random.nextInt(flowers.length)]);
				if (y > top && y < top + 4) {
					int side = y % 2 == 0 ? -1 : 1;
					lavender.setRGB(x + side, y, 0xFF000000 | flowers[random.nextInt(flowers.length)]);
				}
			}
		}
		write(output, cache, "textures/block/lavender_bush.png", lavender);

		try (var input = ReduxGrapevineAssets.class.getResourceAsStream("/assets/minecraft/textures/entity/goat/goat.png")) {
			if (input == null) throw new IOException("Missing vanilla goat texture");
			var source = ImageIO.read(input);
			var warm = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
			for (int x = 0; x < source.getWidth(); x++) {
				for (int y = 0; y < source.getHeight(); y++) {
					int pixel = source.getRGB(x, y);
					int r = (pixel >> 16) & 255, g = (pixel >> 8) & 255, b = pixel & 255;
					int light = (r + g + b) / 3;
					// Preserve dark eyes, hooves, horn detail, and transparent UV regions.
					if (light > 100 && Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 45) {
						r = (int)(light * 0.82) + 18;
						g = (int)(light * 0.62) + 18;
						b = (int)(light * 0.40) + 18;
						pixel = (pixel & 0xFF000000) | (r << 16) | (g << 8) | b;
					}
					warm.setRGB(x, y, pixel);
				}
			}
			write(output, cache, "textures/entity/goat/warm_goat.png", warm);
		}
	}

	private static void write(FabricDataOutput output, CachedOutput cache, String path, BufferedImage texture) throws IOException {
		var bytes = new ByteArrayOutputStream();
		ImageIO.write(texture, "png", bytes);
		byte[] data = bytes.toByteArray();
		cache.writeIfNeeded(output.getOutputFolder().resolve("assets/minecraft-redux/" + path), data, Hashing.sha1().hashBytes(data));
	}
}
