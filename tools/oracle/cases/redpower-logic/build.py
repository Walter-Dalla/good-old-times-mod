"""Cuts the original wires and gates out of .reference at run time and adds hand-written stubs of the game.
Usage: build.py <decompiled-named> <empty source folder>. Nothing of .reference is kept in this folder."""
import sys,re
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parents[2]))
from oracle import put
R=Path(sys.argv[1]); O=Path(sys.argv[2])
C=R/"RedPowerCore-2.0pr5b2/eloraam/core"; W=R/"RedPowerWiring-2.0pr5b2/eloraam/wiring"; L=R/"RedPowerLogic-2.0pr5b2/eloraam/logic"
def fix(s):
    s=re.sub(r"\(Integer\[\]\)(.*?)\.toArray\(\)",r"(Integer[])\1.toArray(new Integer[0])",s)
    return s.replace("@Override","")
for n in "IConnectable IRedPowerConnectable IWiring IRedPowerWiring IMultipart ICoverable IRotatable IFrameSupport IHandlePackets RedPowerLib TileMultipart TileCoverable TileCovered WorldCoord".split():
    put(O,f"eloraam/core/{n}.java",fix((C/f"{n}.java").read_text()))
t=fix((C/"TileExtended.java").read_text()); t=t.rstrip()[:-1]+" public void n_(){tick();}\n}\n"
put(O,"eloraam/core/TileExtended.java",t)
f=O/"eloraam/core/TileMultipart.java"; t=f.read_text()  # raw list: the cast the decompiler lost
for x,y in (("ItemStack it : this","Object it : this"),("this.z, it)","this.z, (ItemStack)it)")):
    assert t.count(x)==1; t=t.replace(x,y)
f.write_text(t)
for n in "TileWiring TileRedwire TileInsulatedWire TileCable".split():
    s=fix((W/f"{n}.java").read_text()).replace("package eloraam.wiring;","package eloraam.wiring; import eloraam.*;"); put(O,f"eloraam/wiring/{n}.java",s)
for n in "TileLogic TileLogicSimple TileLogicPointer TileLogicStorage TileLogicArray TileLogicAdv IIntervalSet IPointerTile".split():
    s=fix((L/f"{n}.java").read_text()); s=re.sub(r"package eloraam.logic;","package eloraam.logic; import eloraam.*;",s); put(O,f"eloraam/logic/{n}.java",s)
P=lambda p,b:put(O,p.replace(".","/")+".java","package %s; %s"%(p.rsplit(".",1)[0],b))
P("eloraam.RedPowerBase","public class RedPowerBase{public static net.minecraft.block.Block blockMicro=eloraam.core.CoverLib.blockCoverPlate;}")
P("eloraam.RedPowerLogic","public class RedPowerLogic{public static net.minecraft.block.Block blockLogic=new net.minecraft.block.Block(901);public static boolean EnableSounds=false;}")
P("eloraam.mod_RedPowerLogic","public class mod_RedPowerLogic{public static Object instance;}")
P("eloraam.core.CoreProxy","public class CoreProxy{public static boolean isClient(Object w){return false;} public static boolean isServer(){return true;}}")
P("eloraam.core.CoreLib","""import net.minecraft.world.*;import net.minecraft.item.*;import net.minecraft.block.entity.*;
public class CoreLib{public static Object getTileEntity(WorldView w,int i,int j,int k,Class c){Object o=w.getBlockEntity(i,j,k);return c.isInstance(o)?o:null;}
public static void markBlockDirty(World w,int i,int j,int k){} public static void dropItem(World w,int i,int j,int k,ItemStack s){w.drops++;}}""")
P("eloraam.core.CoverLib","""import net.minecraft.block.Block;import net.minecraft.item.ItemStack;import net.minecraft.world.World;
public class CoverLib{public static Block blockCoverPlate=new Block(900);public static boolean isTransparent(int n){return n==7;}
public static ItemStack convertCoverPlate(int a,int b){return null;}public static ItemStack getItemStack(int n){return new ItemStack(Block.BY_ID[1],1,0);}
public static float getThickness(int a,int b){return 0;}public static void replaceWithCovers(World w,int i,int j,int k,int s,short[] c){throw new RuntimeException();}
public static boolean checkPlacement(int a,short[] b,int c,boolean d){return true;}}""")
P("eloraam.core.BlockMultipart","""import net.minecraft.world.World;public class BlockMultipart extends net.minecraft.block.Block{BlockMultipart(){super(999);}
public void a(float a,float b,float c,float d,float e,float f){}public void setShape(float a,float b,float c,float d,float e,float f){}
public static void removeMultipartWithNotify(World w,int i,int j,int k){w.setBlock(i,j,k,0);}}""")
P("eloraam.core.Packet211TileDesc","""public class Packet211TileDesc extends net.minecraft.network.packet.Packet{public int subId,xCoord,yCoord,zCoord;public java.io.ByteArrayOutputStream headout;
public Packet211TileDesc(){} public Packet211TileDesc(byte[] b){} public int getByte(){return 0;}public long getUVLC()throws java.io.IOException{return 0;}public long getVLC(){return 0;}
public void addByte(int b){}public void addUVLC(long b){}public void addVLC(long b){}public byte[] toByteArray(){return null;}public void encode(){}}""")
P("eloraam.core.Quat","public class Quat{}"); P("eloraam.core.Vector3","public class Vector3{public Vector3(double a,double b,double c){}}")
P("eloraam.core.MathLib","public class MathLib{public static Quat orientQuat(int a,int b){return null;}}")
P("eloraam.logic.LogicProxy","public class LogicProxy{public static void displayGuiTimer(Object a,Object b,Object c){}}")
P("net.minecraft.network.packet.Packet","public class Packet{}")
P("forge.IConnectRedstone","public interface IConnectRedstone{boolean canConnectRedstone(net.minecraft.world.WorldView w,int i,int j,int k,int d);}")
P("net.minecraft.nbt.NbtCompound","""public class NbtCompound{public byte getByte(String s){return 0;}public short getShort(String s){return 0;}public int getInt(String s){return 0;}public long getLong(String s){return 0;}public byte[] getByteArray(String s){return null;}
public void putByte(String s,byte b){}public void putShort(String s,short b){}public void putInt(String s,int b){}public void putLong(String s,long b){}public void putByteArray(String s,byte[] b){}}""")
P("net.minecraft.entity.Entity","public class Entity{}"); P("net.minecraft.entity.mob.MobEntity","public class MobEntity extends net.minecraft.entity.Entity{}")
P("net.minecraft.entity.mob.player.PlayerEntity","public class PlayerEntity extends net.minecraft.entity.mob.MobEntity{public float getCurrentPlayerStrVsBlock(Object b,int m){return 1;}public double squaredDistanceTo(double a,double b,double c){return 0;}public boolean isSneaking(){return false;}public void openGui(Object a,int b,Object c,int d,int e,int f){}}")
P("net.minecraft.util.math.Box","public class Box{}")
P("net.minecraft.item.ItemStack","public class ItemStack{public int id;public ItemStack(int i,int n,int m){id=i;}public ItemStack(net.minecraft.block.Block b,int n,int m){id=b.id;}public int getMetadata(){return 0;}}")
P("net.minecraft.block.entity.BlockEntity","""import net.minecraft.world.World;public class BlockEntity{public World world,i;public int x,y,z,j,k,l;
public void at(World w,int a,int b,int c){world=i=w;x=j=a;y=k=b;z=l=c;} public void a(net.minecraft.nbt.NbtCompound n){}public void b(net.minecraft.nbt.NbtCompound n){}
public void readNbt(net.minecraft.nbt.NbtCompound n){}public void writeNbt(net.minecraft.nbt.NbtCompound n){}public int getBlockMetadata(){return 0;}}""")
P("net.minecraft.block.entity.MovingBlockEntity","public class MovingBlockEntity extends BlockEntity{public int getMovedBlock(){return 0;}}")
P("net.minecraft.block.Block","""import net.minecraft.world.*;import eloraam.core.*;
public class Block{public static Block[] BY_ID=new Block[4096];public int id,bO;public Block(int i){id=bO=i;BY_ID[i]=this;}
static Block m(int i){return new Block(i);} public static Block STONE=m(1),REDSTONE_WIRE=m(55),PISTON=m(33),STICKY_PISTON=m(29),MOVING_BLOCK=m(36),DISPENSER=m(23),STONE_BUTTON=m(77),LEVER=m(69),REDSTONE_TORCH=m(76),UNLIT_REDSTONE_TORCH=m(75),REPEATER=m(93),POWERED_REPEATER=m(94),FLOWING_WATER=m(8),WATER=m(9);
TileExtended t(WorldView w,int x,int y,int z){Object o=w.getBlockEntity(x,y,z);return o instanceof TileExtended?(TileExtended)o:null;}
public void neighborChanged(World w,int x,int y,int z,int n){TileExtended t=t(w,x,y,z);if(t!=null)t.onBlockNeighborChange(n);}
public boolean hasSignal(WorldView w,int x,int y,int z,int d){if(id==69)return w.getBlockMetadata(x,y,z)>0;TileExtended t=t(w,x,y,z);return t!=null&&t.isBlockWeakPoweringTo(d);}
public boolean hasDirectSignal(World w,int x,int y,int z,int d){if(id==69)return w.getBlockMetadata(x,y,z)>0&&d==1;TileExtended t=t(w,x,y,z);return t!=null&&t.isBlockStrongPoweringTo(d);}
public boolean isSignalSource(){return id==69;}public float getMiningTime(){return .1f;}public float blockStrength(Object p,int m){return 1;}public float getBlastResistance(Object e){return 1;}}""")
P("net.minecraft.world.WorldView","public interface WorldView{int getBlock(int x,int y,int z);int getBlockMetadata(int x,int y,int z);boolean isSolidBlock(int x,int y,int z);net.minecraft.block.entity.BlockEntity getBlockEntity(int x,int y,int z);}")
P("net.minecraft.world.World","""import java.util.*;import net.minecraft.block.*;import net.minecraft.block.entity.*;
public class World implements WorldView{public int drops;public long time=1000;public Random random=new Random(1);public boolean suppressNeighborChangedUpdates=false,isMultiplayer=false;
Map<List<Integer>,int[]> b=new HashMap<>();public Map<List<Integer>,BlockEntity> te=new LinkedHashMap<>();
static List<Integer> k(int x,int y,int z){return Arrays.asList(x,y,z);}
public int getBlock(int x,int y,int z){if(y<=0)return 1;int[] v=b.get(k(x,y,z));return v==null?0:v[0];}
public int getBlockMetadata(int x,int y,int z){int[] v=b.get(k(x,y,z));return v==null?0:v[1];}
public boolean isSolidBlock(int x,int y,int z){return getBlock(x,y,z)==1;}public boolean isBlockSolidOnSide(int x,int y,int z,int s){return isSolidBlock(x,y,z);}
public BlockEntity getBlockEntity(int x,int y,int z){return te.get(k(x,y,z));}public boolean isChunkLoaded(int x,int y,int z){return true;}
public long getTime(){return time;}public void notifyBlockChanged(int x,int y,int z){}public void checkLight(int x,int y,int z){}public int getRawBrightness(int x,int y,int z){return 15;}
public void playSound(double a,double c,double d,String s,float e,float f){}
public void put(int x,int y,int z,int id,int md,BlockEntity t){b.put(k(x,y,z),new int[]{id,md});if(t!=null){t.at(this,x,y,z);te.put(k(x,y,z),t);}}
public void setBlock(int x,int y,int z,int id){b.remove(k(x,y,z));te.remove(k(x,y,z));}
public void around(int x,int y,int z,int id){int[][] d={{-1,0,0},{1,0,0},{0,-1,0},{0,1,0},{0,0,-1},{0,0,1}};for(int[] e:d)notify(x+e[0],y+e[1],z+e[2],id);}
public void notify(int x,int y,int z,int id){Block q=Block.BY_ID[getBlock(x,y,z)];if(q!=null)q.neighborChanged(this,x,y,z,id);}
public void lever(int x,int y,int z,boolean on){b.put(k(x,y,z),new int[]{69,on?1:0});around(x,y,z,69);around(x,y-1,z,69);}
public void tick(){time++;for(BlockEntity t:new ArrayList<>(te.values()))((eloraam.core.TileExtended)t).n_();}}""")
