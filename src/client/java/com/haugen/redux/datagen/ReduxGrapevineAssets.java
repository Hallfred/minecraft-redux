package com.haugen.redux.datagen;

import com.google.common.hash.Hashing;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Pixel textures generated in the same style and resolution as the vanilla assets. */
final class ReduxGrapevineAssets {
	static void generate(FabricDataOutput output, CachedOutput cache) throws IOException {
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
