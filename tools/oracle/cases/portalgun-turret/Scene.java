import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** A turret at a place, with the portals and the creatures around it, each list in the order it is walked. */
record Scene(double x, double y, double z, List<Portal> portals, List<Creature> creatures, int sights) {
	/** Width of every creature. */
	static final double WIDTH = 0.9;

	/**
	 * One cell of a portal.
	 *
	 * @param set  2 on a wall
	 * @param link the cell it leads to, or null
	 * @param seen whether the turret sees its middle within its cone
	 */
	record Portal(int x, int y, int z, int type, int set, Portal link, boolean seen) {
	}

	/** @param seen whether the turret sees it with no portal between */
	record Creature(double x, double y, double z, float height, float eye, boolean seen) {
	}

	/** Whether nothing stands between a cell and an eye: three times in four, always the same for the same two places. */
	boolean clear(int cellX, int cellY, int cellZ, double eyeX, double eyeY, double eyeZ) {
		return (Objects.hash(sights, cellX, cellY, cellZ, eyeX, eyeY, eyeZ) * 0x9E3779B9 >>> 30) != 0;
	}

	/**
	 * Up to five portals within some 25 blocks of the turret, most linked wall to wall, and up to ten creatures
	 * each near the exit of one of them, some in the very place of another so that two ways are equally long.
	 */
	static Scene random(Random random) {
		double x = random.nextDouble();
		double y = random.nextDouble();
		double z = random.nextDouble();
		List<Portal> portals = new ArrayList<>();
		int reach = 3 + random.nextInt(12);
		for (int count = random.nextInt(6); portals.size() < count;) {
			Portal link = random.nextInt(10) == 0 ? null : cell(random, 14, null);
			Portal portal = cell(random, reach, link);
			if (portals.stream().noneMatch(other -> other.x() == portal.x() && other.y() == portal.y() && other.z() == portal.z())) {
				portals.add(portal);
			}
		}
		List<Creature> creatures = new ArrayList<>();
		for (int count = random.nextInt(11); creatures.size() < count;) {
			if (!creatures.isEmpty() && random.nextInt(8) == 0) {
				creatures.add(creatures.get(random.nextInt(creatures.size())));
				continue;
			}
			Portal exit = portals.isEmpty() ? null : portals.get(random.nextInt(portals.size())).link();
			double aroundX = exit == null ? x : exit.x() + 0.5;
			double aroundY = exit == null ? y : exit.y();
			double aroundZ = exit == null ? z : exit.z() + 0.5;
			creatures.add(new Creature(aroundX + 12.0 * random.nextDouble() - 6.0, aroundY + 4.0 * random.nextDouble() - 2.0,
					aroundZ + 12.0 * random.nextDouble() - 6.0, 0.5F + 2.0F * random.nextFloat(), 0.3F + random.nextFloat(), random.nextInt(4) == 0));
		}
		return new Scene(x, y, z, portals, creatures, random.nextInt());
	}

	private static Portal cell(Random random, int reach, Portal link) {
		return new Portal(random.nextInt(2 * reach + 1) - reach, random.nextInt(5) - 2, random.nextInt(2 * reach + 1) - reach,
				1 + random.nextInt(4), random.nextInt(12) == 0 ? random.nextInt(2) : 2, link, random.nextInt(5) != 0);
	}
}
