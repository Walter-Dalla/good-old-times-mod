#!/usr/bin/env python3
"""Cuts the turret's search for a target out of .reference/ into a throwaway folder, with stubs of the game classes it
names, so that Compare.java can run it beside TurretRule. The middle of a portal and the distances of an entity are the
original's too. Nothing of it is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from oracle import block, put

named = Path(sys.argv[1])
out = Path(sys.argv[2])
mod = named / "portalgun"
game = named / "minecraft-1.2.5-forge/net/minecraft"

turret = (mod / "Portal_EntityTurret.java").read_text()
portal = (mod / "Portal_TileEntityPortal.java").read_text()
entity = (game / "entity/Entity.java").read_text()
maths = (game / "util/math/MathHelper.java").read_text()

put(out, "Original.java", """import java.util.*;
/** The original's own search, on a scene that says what is there and which sights are clear. */
class Original {
  /** The number of the portal looked through, -1 for none, and of the creature taken, -1 for none. */
  static int[] pick(Scene scene) {
    mod_PortalGun.portalsList.clear();
    for (Scene.Portal portal : scene.portals()) mod_PortalGun.portalsList.add(new Portal_TileEntityPortal(portal));
    World world = new World(scene);
    Portal_EntityTurret turret = new Portal_EntityTurret(world);
    turret.x = scene.x(); turret.y = scene.y(); turret.z = scene.z();
    for (Scene.Creature creature : scene.creatures()) world.entities.add(new MobEntity(world, creature));
    MobEntity found = turret.getNearestEntityLivingInRange(turret.x, turret.y, turret.z, mod_PortalGun.getSettings("turretRange"));
    return new int[] {mod_PortalGun.portalsList.indexOf(turret.lookAt), world.entities.indexOf(found)}; }
}
class mod_PortalGun { static final List portalsList = new ArrayList();
  static int getSettings(String name) { return switch (name) { case "turretSeesThroughPortals" -> 1; case "turretSeesThroughGlass" -> 0; case "turretRange" -> 20;
    default -> throw new IllegalArgumentException(name); }; } }
class World { final Scene scene; final List entities = new ArrayList(); World(Scene scene) { this.scene = scene; }
  List getEntities(Entity but, Box box) { List found = new ArrayList();
    for (Object o : entities) { Entity e = (Entity) o; if (e != but && e.shape.meets(box)) found.add(e); } return found; } }
class Box { double minX, minY, minZ, maxX, maxY, maxZ;
  static Box fromPool(double a, double b, double c, double d, double e, double f) { Box box = new Box(); box.minX = a; box.minY = b; box.minZ = c; box.maxX = d; box.maxY = e; box.maxZ = f; return box; }
  Box grown(double x, double y, double z) { return fromPool(minX - x, minY - y, minZ - z, maxX + x, maxY + y, maxZ + z); }
  boolean meets(Box o) { return o.maxX > minX && o.minX < maxX && o.maxY > minY && o.minY < maxY && o.maxZ > minZ && o.minZ < maxZ; } }
class Vec3d { double x, y, z; static Vec3d fromPool(double x, double y, double z) { Vec3d v = new Vec3d(); v.x = x; v.y = y; v.z = z; return v; } }
class HitResult { }
class MathHelper {
""" + block(maths, "public static final float sqrt(float ") + block(maths, "public static final float sqrt(double ") + """
}
class Entity { double x, y, z; Box shape; World world; float getEyeHeight() { return 0; } boolean isAlive() { return true; }
""" + block(entity, "public float distanceTo(Entity ") + block(entity, "public double squaredDistanceTo(double ")
    + block(entity, "public double distanceTo(double ") + """
}
class MobEntity extends Entity { Scene.Creature is;
  MobEntity(World world, Scene.Creature is) { this.world = world; this.is = is;
    if (is != null) { x = is.x(); y = is.y(); z = is.z(); double half = Scene.WIDTH / 2; shape = Box.fromPool(x - half, y, z - half, x + half, y + is.height(), z + half); } }
  float getEyeHeight() { return is.eye(); } }
class Portal_EntityAPG extends MobEntity { Portal_EntityAPG() { super(null, null); } }
class Portal_EntityRadio extends MobEntity { Portal_EntityRadio() { super(null, null); } }
class Portal_TileEntityPortal { final int x, y, z, type, set; final Portal_TileEntityPortal tepLink; final boolean seen;
  Portal_TileEntityPortal(Scene.Portal is) { x = is.x(); y = is.y(); z = is.z(); type = is.type(); set = is.set(); seen = is.seen();
    tepLink = is.link() == null ? null : new Portal_TileEntityPortal(is.link()); }
""" + "".join(block(portal, "public double get%sCenter()" % axis) for axis in "XYZ") + """
}
class Portal_EntityTurret extends MobEntity { Portal_TileEntityPortal lookAt; boolean entityBehindGlass; Portal_EntityTurret(World world) { super(world, null); }
  boolean canAttack(Entity e) { return true; }
  boolean canSee(MobEntity e) { return e.is.seen(); }
  boolean canSee(double px, double py, double pz, double cone) {
    for (Object o : mod_PortalGun.portalsList) { Portal_TileEntityPortal p = (Portal_TileEntityPortal) o;
      if (p.x + p.getXCenter() == px && p.y + p.getYCenter() == py && p.z + p.getZCenter() == pz) return p.seen; }
    throw new IllegalStateException("no such portal"); }
  HitResult rayTrace(Vec3d from, Vec3d to, boolean a, boolean b, boolean c) {
    return world.scene.clear((int) Math.floor(from.x), (int) Math.floor(from.y), (int) Math.floor(from.z), to.x, to.y, to.z) ? null : new HitResult(); }
""" + block(turret, "public float getEyeHeight()") + block(turret, "public MobEntity getNearestEntityLivingInRange(double ") + """
}
""")
